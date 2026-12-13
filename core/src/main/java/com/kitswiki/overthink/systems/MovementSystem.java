package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.kitswiki.overthink.components.BodyComponent;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.PlayerComponent;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

public class MovementSystem extends IteratingSystem {

    ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);
    ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);

    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);

    private final GameSession session;

    public MovementSystem(GameSession session) {
        super(Family.all(InputComponent.class, BodyComponent.class, PlayerComponent.class).get());
        this.session = session;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {

        BodyComponent b = this.b.get(entity);
        InputComponent i = this.i.get(entity);

        PlayerComponent player = p.get(entity);
        if(i.dir.x != 0f) player.facingLeft = i.dir.x < 0f;
        Vector2 position = b.body.getPosition();
        float speed = GameSession.LOGIC_SPEED;
        if(player.playerId == 0) speed *= 1f + Upgrade.QUICK_THINKING.amount * session.count(Upgrade.QUICK_THINKING);
        float vx = i.dir.x * speed;
        float vy = i.dir.y * speed;
        if(deltaTime > 0f)
        {
            vx = MathUtils.clamp(vx, (0.4f - position.x) / deltaTime, (35.6f - position.x) / deltaTime);
            vy = MathUtils.clamp(vy, (1.1f - position.y) / deltaTime, (19.5f - position.y) / deltaTime);
        }
        b.body.setLinearVelocity(vx, vy);

    }
}
