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

            BubbleComponent bubble = bubb.get(target);
            if(!bubble.marked)
            {
                bubble.marked = true;
                var position = target.getComponent(TransformComponent.class).position;
                gameSession.emit(GameSession.EventType.SOLVE, position.x, position.y, 0f);
            }

            if(--bull.remainingHits == 0)
            {
                getEngine().removeEntity(entity);
                return;
            }
        }
        c.get(entity).touching.clear();
    }
}
