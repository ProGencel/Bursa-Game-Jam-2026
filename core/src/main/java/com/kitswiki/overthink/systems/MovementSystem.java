package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.BodyComponent;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.LogicComponent;

public class MovementSystem extends IteratingSystem {

    ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);
    ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);

    private final GameSession gameSession;

    public MovementSystem(GameSession gameSession) {
        super(Family.all(InputComponent.class, BodyComponent.class, LogicComponent.class).get());
        this.gameSession = gameSession;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {

        BodyComponent b = this.b.get(entity);
        InputComponent i = this.i.get(entity);

        if(gameSession.gameOver)
        {
            return;
        }
        b.body.setLinearVelocity(i.dir.scl(b.speed));

    }
}
