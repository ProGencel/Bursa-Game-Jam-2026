package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.SenseComponent;
import com.kitswiki.overthink.components.TransformComponent;
import com.kitswiki.overthink.factories.EntityFactory;

public class ShootingFireSystem extends IteratingSystem {

    private final ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<TransformComponent> t = ComponentMapper.getFor(TransformComponent.class);

    private final EntityFactory factory;

    public ShootingFireSystem(EntityFactory factory) {
        super(Family.all(SenseComponent.class, InputComponent.class).get());

        this.factory = factory;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        InputComponent i = this.i.get(entity);
        TransformComponent t = this.t.get(entity);

        if(i.interact && !i.dir.isZero())
        {
            factory.createBullet(t.position,i.dir);
        }
    }
}
