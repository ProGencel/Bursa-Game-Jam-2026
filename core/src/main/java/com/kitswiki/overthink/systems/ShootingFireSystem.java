package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.math.Vector2;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
import com.kitswiki.overthink.components.AnimationComponent;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.SenseComponent;
import com.kitswiki.overthink.components.TransformComponent;
import com.kitswiki.overthink.factories.EntityFactory;

public class ShootingFireSystem extends IteratingSystem {

    static final float HAND_Y = -0.12f;

    private final EntityFactory factory;
    private final GameSession session;
    private final Vector2 direction = new Vector2();
    private final Vector2 hand = new Vector2();
    private float shotCooldown;

    public ShootingFireSystem(EntityFactory factory, GameSession session) {
        super(Family.all(SenseComponent.class, InputComponent.class).get());
        this.factory = factory;
        this.session = session;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        InputComponent input = entity.getComponent(InputComponent.class);
        Vector2 origin = entity.getComponent(TransformComponent.class).position;
        shotCooldown -= deltaTime;
        if(input.fire && shotCooldown <= 0f)
        {
            float rate = (1f + Upgrade.RAPID_DREAMS.amount * session.count(Upgrade.RAPID_DREAMS))
                * (float) Math.pow(Upgrade.HEAVY_FIRE_RATE_MULTIPLIER, session.count(Upgrade.HEAVY_THOUGHTS));
            shotCooldown = GameSession.SHOT_INTERVAL / rate;
            direction.set(1f, 0f).setAngleDeg(input.aimAngle);
            if(input.dir.isZero())
            {
                var facing = Math.abs(direction.x) >= Math.abs(direction.y)
                    ? (direction.x < 0f ? AnimationComponent.Direction.LEFT : AnimationComponent.Direction.RIGHT)
                    : (direction.y < 0f ? AnimationComponent.Direction.DOWN : AnimationComponent.Direction.UP);
                entity.getComponent(AnimationComponent.class).setPose(AnimationComponent.State.IDLE, facing);
            }
            hand.set(origin).add(0f, HAND_Y).mulAdd(direction, 0.42f);
            session.emit(GameSession.EventType.SHOT, hand.x, hand.y, input.aimAngle);
            int pellets = 1 + (int) Upgrade.TWIN_SHOT.amount * session.count(Upgrade.TWIN_SHOT);
            for(int index = 0; index < pellets; index++)
            {
                direction.set(1f, 0f).setAngleDeg(input.aimAngle + (index - (pellets - 1) / 2f) * 10f);
                factory.createBullet(hand, direction);
            }
        }
    }
}
