package com.kitswiki.overthink.network;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.network.packets.*;

public class PlayerNetworkSync {

    private final ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<TransformComponent> t = ComponentMapper.getFor(TransformComponent.class);

    private final LanConnection network;
    private final Json json = new Json(JsonWriter.OutputType.json);

    private final Entity logic;
    private final Entity sense;

    private final boolean host;

    private float sendTimer;

    private float lastX = Float.NaN;
    private float lastY = Float.NaN;

    public PlayerNetworkSync(LanConnection network, Entity logic, Entity sense, boolean host) {
        this.network = network;
        this.logic = logic;
        this.sense = sense;
        this.host = host;
    }

    public void beforeUpdate()
    {
        if(host)
        {
            receiveInputs();
        }
        else
        {
            if(network.isConnected()) receivePlayerState();
        }
    }

    public void afterUpdate(float deltaTime)
    {
        if(!network.isConnected()) return;

        if(host)
        {
            sendTimer += deltaTime;

            if(sendTimer >= 1/60f)
            {
                sendTimer = 0;
                sendPlayerState();
            }
        }
        else
        {
            sendInputs();
        }
    }

    private void sendInputs()
    {
        InputComponent input = i.get(logic);

        if(input.dir.x == lastX && input.dir.y == lastY && !input.interact) return;

        InputPacket packet = new InputPacket();

        packet.dirX = input.dir.x;
        packet.dirY = input.dir.y;
        packet.interact = input.interact;

        network.send(json.toJson(packet));

        lastX = input.dir.x;
        lastY = input.dir.y;
    }

    private void receiveInputs()
    {
        InputComponent input = i.get(logic);

        input.interact = false;

        if(!network.isConnected())
        {
            input.dir.setZero();
            return;
        }

        String message;

        while((message = network.receive()) != null)
        {
            InputPacket packet = json.fromJson(InputPacket.class, message);

            input.dir.set(packet.dirX, packet.dirY).nor();
            input.interact |= packet.interact;
        }
    }

    private void sendPlayerState()
    {
        PlayerStatePacket packet = new PlayerStatePacket();

        packet.logicX = t.get(logic).position.x;
        packet.logicY = t.get(logic).position.y;

        packet.senseX = t.get(sense).position.x;
        packet.senseY = t.get(sense).position.y;

        network.send(json.toJson(packet));
    }

    private void receivePlayerState()
    {
        String message;

        while((message = network.receive()) != null)
        {
            PlayerStatePacket packet = json.fromJson(PlayerStatePacket.class, message);

            t.get(logic).position.set(packet.logicX, packet.logicY);
            t.get(sense).position.set(packet.senseX, packet.senseY);
        }
    }
}
