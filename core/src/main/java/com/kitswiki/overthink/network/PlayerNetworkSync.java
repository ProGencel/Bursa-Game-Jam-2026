package com.kitswiki.overthink.network;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.factories.EntityFactory;
import com.kitswiki.overthink.network.packets.*;

public class PlayerNetworkSync {

    private static final float SNAPSHOT_INTERVAL = 1f / 30f;

    private final ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<TransformComponent> t = ComponentMapper.getFor(TransformComponent.class);
    private final ComponentMapper<BubbleComponent> b = ComponentMapper.getFor(BubbleComponent.class);
    private final ComponentMapper<NetworkComponent> n = ComponentMapper.getFor(NetworkComponent.class);
    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);
    private final ComponentMapper<AnimationComponent> a = ComponentMapper.getFor(AnimationComponent.class);

    private final LanConnection network;
    private final Json json = new Json(JsonWriter.OutputType.json);
    private final Engine engine;
    private final EntityFactory factory;
    private final GameSession session;
    private final ImmutableArray<Entity> networkEntities;
    private final IntMap<Replica> replicas = new IntMap<>();
    private final Replica logicReplica;
    private final Replica senseReplica;

    private final Entity logic;
    private final Entity sense;
    private final boolean host;

    private float sendTimer = SNAPSHOT_INTERVAL;
    private boolean receivedSnapshot;
    private boolean sentGameOver;
    private int snapshotNumber;
    private long interactCount;
    private long appliedInteracts;
    private float inputAge;

    public PlayerNetworkSync(LanConnection network, Engine engine, EntityFactory factory, GameSession session,
                             Entity logic, Entity sense, boolean host) {
        this.network = network;
        this.engine = engine;
        this.factory = factory;
        this.session = session;
        this.logic = logic;
        this.sense = sense;
        this.host = host;
        networkEntities = engine.getEntitiesFor(Family.all(NetworkComponent.class, TransformComponent.class).get());
        logicReplica = new Replica(logic);
        senseReplica = new Replica(sense);
    }

    public void beforeUpdate(float deltaTime) {
        String message = network.receive();
        try {
            if(host)
            {
                receiveInputs(message, deltaTime);
            }
            else if(message != null)
            {
                receiveState(json.fromJson(PlayerStatePacket.class, message));
            }
        } catch(RuntimeException e) {
            network.close();
        }

        if(!host && receivedSnapshot)
        {
            float alpha = 1f - (float) Math.exp(-deltaTime / SNAPSHOT_INTERVAL);
            smooth(logicReplica, alpha);
            smooth(senseReplica, alpha);
            for(Replica replica : replicas.values()) smooth(replica, alpha);
        }
    }

    public void afterUpdate(float deltaTime) {
        if(!network.isConnected()) return;

        InputComponent input = i.get(logic);
        if(!host && !session.gameOver && input.interact) interactCount++;

        sendTimer += deltaTime;
        if(sendTimer < SNAPSHOT_INTERVAL && !(host && session.gameOver && !sentGameOver)) return;
        sendTimer %= SNAPSHOT_INTERVAL;

        if(host)
        {
            sendState();
            sentGameOver = session.gameOver;
        }
        else
        {
            InputPacket packet = new InputPacket();
            packet.dirX = input.dir.x;
            packet.dirY = input.dir.y;
            packet.interactCount = interactCount;
            network.send(json.toJson(packet));
        }
    }

    public boolean hasReceivedSnapshot() {
        return receivedSnapshot;
    }

    private void receiveInputs(String message, float deltaTime) {
        InputComponent input = i.get(logic);
        input.interact = false;

        inputAge += deltaTime;
        if(!network.isConnected() || inputAge >= 0.5f) input.dir.setZero();
        if(!network.isConnected()) return;

        if(message != null)
        {
            InputPacket packet = json.fromJson(InputPacket.class, message);
            if(!Float.isFinite(packet.dirX) || !Float.isFinite(packet.dirY)) throw new IllegalArgumentException();
            input.dir.set(packet.dirX, packet.dirY).limit(1f);
            inputAge = 0f;
            interactCount = Math.max(interactCount, packet.interactCount);
        }

        if(appliedInteracts < interactCount)
        {
            appliedInteracts++;
            input.interact = true;
        }
    }

    private void sendState() {
        PlayerStatePacket packet = new PlayerStatePacket();
        packet.logicX = t.get(logic).position.x;
        packet.logicY = t.get(logic).position.y;
        packet.logicFacingLeft = p.get(logic).facingLeft;
        packet.logicAnimationState = a.get(logic).getState();
        packet.logicAnimationDirection = a.get(logic).getDirection();
        packet.senseX = t.get(sense).position.x;
        packet.senseY = t.get(sense).position.y;
        packet.senseFacingLeft = p.get(sense).facingLeft;
        packet.senseAnimationState = a.get(sense).getState();
        packet.senseAnimationDirection = a.get(sense).getDirection();
        packet.elapsedTime = session.getElapsedTime();
        packet.destroyedBubbles = session.destroyedBubbles;
        packet.gameOver = session.gameOver;
        packet.entities = new EntityState[networkEntities.size()];

        for(int index = 0; index < packet.entities.length; index++)
        {
            Entity entity = networkEntities.get(index);
            EntityState state = new EntityState();
            state.id = n.get(entity).id;
            state.x = t.get(entity).position.x;
            state.y = t.get(entity).position.y;
            BubbleComponent bubble = b.get(entity);
            state.bullet = bubble == null;
            state.solved = bubble != null && bubble.isCanDestroyable;
            packet.entities[index] = state;
        }

        network.send(json.toJson(packet));
    }

    private void receiveState(PlayerStatePacket packet) {
        logicReplica.target.set(packet.logicX, packet.logicY);
        senseReplica.target.set(packet.senseX, packet.senseY);
        if(!receivedSnapshot)
        {
            t.get(logic).position.set(logicReplica.target);
            t.get(sense).position.set(senseReplica.target);
        }
        p.get(logic).facingLeft = packet.logicFacingLeft;
        p.get(sense).facingLeft = packet.senseFacingLeft;
        if(packet.logicAnimationState != null && packet.logicAnimationDirection != null)
            a.get(logic).setPose(packet.logicAnimationState, packet.logicAnimationDirection);
        if(packet.senseAnimationState != null && packet.senseAnimationDirection != null)
            a.get(sense).setPose(packet.senseAnimationState, packet.senseAnimationDirection);
        session.applySnapshot(packet.elapsedTime, packet.destroyedBubbles, packet.gameOver);

        snapshotNumber++;
        for(EntityState state : packet.entities)
        {
            Replica replica = replicas.get(state.id);
            if(replica == null)
            {
                replica = new Replica(factory.createNetworkReplica(state.id, state.bullet, state.x, state.y));
                replicas.put(state.id, replica);
            }
            replica.target.set(state.x, state.y);
            replica.lastSeen = snapshotNumber;
            if(!state.bullet) b.get(replica.entity).isCanDestroyable = state.solved;
        }

        var entries = replicas.entries();
        while(entries.hasNext())
        {
            Replica replica = entries.next().value;
            if(replica.lastSeen == snapshotNumber) continue;
            engine.removeEntity(replica.entity);
            entries.remove();
        }

        receivedSnapshot = true;
    }

    private void smooth(Replica replica, float alpha) {
        t.get(replica.entity).position.lerp(replica.target, alpha);
    }

    private static class Replica {

        final Entity entity;
        final Vector2 target = new Vector2();
        int lastSeen;

        Replica(Entity entity) {
            this.entity = entity;
        }
    }
}
