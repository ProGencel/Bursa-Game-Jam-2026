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

        float time = gameSession.getElapsedTime();
        float speed = b.speed;

        bubb.dir.set(steeringAcceleration.linear).nor();

        switch(bubb.type)
        {
            case 1 -> {
                // Dalgalanan bubble
                bubb.dir.rotateDeg(MathUtils.sin(time * 5f) * 45f);
                speed += 0.7f;
            }
            case 2 -> {
                // Keskin zigzag
                bubb.dir.rotateDeg(Math.signum(MathUtils.sin(time * 4f)) * 45f);
                speed += 0.8f;
            }
            case 3 -> {
                // Sarhoş bubble
                float angle = MathUtils.sin(time * 3f) * 40f + MathUtils.sin(time * 7f) * 30f;
                bubb.dir.rotateDeg(angle);
                speed += 0.5f;
            }
            case 4 -> {
                // Spiral bubble
                bubb.dir.rotateDeg(60f);
                speed += 1f;
            }
            case 5 -> {
                // Durup aniden saldıran bubble
                speed *= time % 1.5f < 0.7f ? 0f : 1.8f;
            }
            case 6 -> {
                // Sürekli hızlanıp yavaşlayan bubble
                speed *= 1f + MathUtils.sin(time * 4f) * 0.5f;
            }
            case 7 -> {
                // İleri geri hareket eden bubble
                speed *= 0.75f + MathUtils.sin(time * 4f) * 0.95f;
            }
            case 8 -> {
                // Sleepy'ye yaklaşınca çıldıran bubble
                float distance = b.body.getPosition().dst(target.getPosition());

                if(distance < 3f)
                {
                    bubb.dir.rotateDeg(MathUtils.sin(time * 12f) * 55f);
                    speed *= 1.6f;
                }
            }
            case 9 -> {
                // Dalgalanan spiral bubble
                bubb.dir.rotateDeg(52f + MathUtils.sin(time * 5f) * 35f);
                speed *= 1.2f + MathUtils.sin(time * 4f) * 0.4f;
            }
        }

        b.body.setLinearVelocity(bubb.dir.x * speed, bubb.dir.y * speed);
    }
}
