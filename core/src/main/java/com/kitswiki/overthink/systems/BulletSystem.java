package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;

public class BulletSystem extends IteratingSystem {

    private final ComponentMapper<BulletComponent> bull = ComponentMapper.getFor(BulletComponent.class);
    private final ComponentMapper<ContactComponent> c = ComponentMapper.getFor(ContactComponent.class);
    private final ComponentMapper<BubbleComponent> bubb = ComponentMapper.getFor(BubbleComponent.class);

    private final GameSession gameSession;

    public BulletSystem(GameSession gameSession) {
        super(Family.all(BulletComponent.class, BodyComponent.class, ContactComponent.class).get());
        this.gameSession = gameSession;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        if(gameSession.gameOver) return;

        BulletComponent bull = this.bull.get(entity);

        bull.lifeTime -= deltaTime;

        if(bull.lifeTime <= 0f)
        {
            getEngine().removeEntity(entity);
            return;
        }

        for(Entity target : c.get(entity).touching)
        {
            if(!bubb.has(target) || target.isScheduledForRemoval()) continue;

            if(bubb.get(target).isCanDestroyable)
            {
                gameSession.destroyedBubbles++;

                getEngine().removeEntity(target);
                getEngine().removeEntity(entity);

                return;
            }
        }
    }
}
