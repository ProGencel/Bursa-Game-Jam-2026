package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.kitswiki.overthink.components.BodyComponent;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.PlayerComponent;

public class MovementSystem extends IteratingSystem {

    ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);
    ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);

    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);

    public MovementSystem() {
        super(Family.all(InputComponent.class, BodyComponent.class, PlayerComponent.class).get());
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {

        BodyComponent b = this.b.get(entity);
        InputComponent i = this.i.get(entity);

        if(i.dir.x != 0f) p.get(entity).facingLeft = i.dir.x < 0f;
        b.body.setLinearVelocity(i.dir.x * b.speed, i.dir.y * b.speed);

    }
}
