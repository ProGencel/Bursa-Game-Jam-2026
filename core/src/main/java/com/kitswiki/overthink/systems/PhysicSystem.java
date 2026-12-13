package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.World;
import com.kitswiki.overthink.components.BodyComponent;
import com.kitswiki.overthink.components.ContactComponent;
import com.kitswiki.overthink.listeners.GameContactListener;

public class PhysicSystem extends EntitySystem implements EntityListener {

    private final ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);

    private final World world;
    private float accumulator = 0f;

    public PhysicSystem() {

        world = new World(new Vector2(0,0),true);
        world.setContactListener(new GameContactListener());
    }

    @Override
    public void update(float deltaTime) {
        doPhysicsStep(deltaTime);
    }

    private void doPhysicsStep(float deltaTime) {
        // fixed time step
        // max frame time to avoid spiral of death (on slow devices)
        float frameTime = Math.min(deltaTime, 0.25f);
        accumulator += frameTime;
        while (accumulator >= 1/60f) {
            world.step(1/60f,6,2);
            accumulator -= 1/60f;
        }
    }

    @Override
    public void entityAdded(Entity entity) {

    }

    @Override
    public void entityRemoved(Entity entity) {
        BodyComponent b = this.b.get(entity);
        if(b.body != null)
        {
            for(Entity other : getEngine().getEntitiesFor(Family.all(ContactComponent.class).get()))
            {
                var touching = other.getComponent(ContactComponent.class).touching;
                for(int index = touching.size - 1; index >= 0; index--)
                    if(touching.get(index) == entity) touching.removeIndex(index);
            }
            world.destroyBody(b.body);
            b.body = null;
        }
    }

    @Override
    public void addedToEngine(Engine engine) {
        engine.addEntityListener(Family.all(BodyComponent.class).get(), this);
    }

    @Override
    public void removedFromEngine(Engine engine) {
        engine.removeEntityListener(this);
    }

    public World getWorld() {
        return world;
    }
}
