package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.ai.steer.SteeringAcceleration;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
import com.kitswiki.overthink.ai.BodySteerable;
import com.kitswiki.overthink.components.BodyComponent;
import com.kitswiki.overthink.components.BubbleComponent;

public class BubbleFollowSystem extends IteratingSystem {

    private final ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<BubbleComponent> bubb = ComponentMapper.getFor(BubbleComponent.class);

    private final BodySteerable target;
    private final BodySteerable owner;

    private final Seek<Vector2> seek;
    private final SteeringAcceleration<Vector2> steeringAcceleration;

    private final GameSession gameSession;

    public BubbleFollowSystem(Entity targetEntity, GameSession gameSession) {
        super(Family.all(BubbleComponent.class, BodyComponent.class).get());

        this.gameSession = gameSession;
        this.target = new BodySteerable(b.get(targetEntity).body);
        this.owner = new BodySteerable();
        this.seek = new Seek<>(owner, target);
        this.steeringAcceleration = new SteeringAcceleration<>(new Vector2());
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        BodyComponent b = this.b.get(entity);
        BubbleComponent bubb = this.bubb.get(entity);


        owner.setBody(b.body);
        seek.calculateSteering(steeringAcceleration);

        bubb.dir.set(steeringAcceleration.linear).nor();
        if(gameSession.gameOver)
        {
            b.body.setLinearVelocity(0,0);
            return;
        }

        bubb.age += deltaTime;
        float speed = MathUtils.lerp(GameSession.START_BUBBLE_SPEED, GameSession.MAX_BUBBLE_SPEED, gameSession.difficulty());
        speed *= (float) Math.pow(Upgrade.QUIET_MIND.amount, gameSession.count(Upgrade.QUIET_MIND));
        float wave = switch(bubb.movementType) {
            case 1 -> 24f * MathUtils.sin(bubb.age * 4f);
            case 2 -> 34f * MathUtils.sin(bubb.age * 2.2f);
            case 3 -> 20f * MathUtils.sin(bubb.age * 3f) + 12f * MathUtils.sin(bubb.age * 7f);
            default -> 0f;
        };
        bubb.dir.rotateDeg(wave);

        b.body.setLinearVelocity(bubb.dir.x * speed, bubb.dir.y * speed);
    }
}
