package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.math.Vector2;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
import com.kitswiki.overthink.components.*;

public class InteractSystem extends EntitySystem {

    private final ComponentMapper<BubbleComponent> bubbles = ComponentMapper.getFor(BubbleComponent.class);
    private final ComponentMapper<TransformComponent> transforms = ComponentMapper.getFor(TransformComponent.class);
    private final Entity logic;
    private final Entity kid;
    private final GameSession session;
    private ImmutableArray<Entity> thoughts;

    public InteractSystem(Entity logic, Entity kid, GameSession session) {
        this.logic = logic;
        this.kid = kid;
        this.session = session;
    }

    @Override
    public void addedToEngine(Engine engine) {
        thoughts = engine.getEntitiesFor(Family.all(BubbleComponent.class, TransformComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
        for(Entity target : kid.getComponent(ContactComponent.class).touching)
        {
            if(!bubbles.has(target) || target.isScheduledForRemoval()) continue;
            getEngine().removeEntity(target);
            Vector2 position = transforms.get(target).position;
            session.thoughtReachedKid(position.x, position.y);
            if(session.gameOver) return;
        }

        InputComponent input = logic.getComponent(InputComponent.class);
        Vector2 position = transforms.get(logic).position;
        if(!input.interact) return;
        Entity nearest = null;
        float range = GameSession.SOLVE_RANGE + Upgrade.CLEAR_MIND.amount * session.count(Upgrade.CLEAR_MIND);
        float distance = range * range;
        for(Entity target : thoughts)
        {
            if(target.isScheduledForRemoval() || !bubbles.get(target).marked) continue;
            float candidate = position.dst2(transforms.get(target).position);
            if(candidate > distance) continue;
            nearest = target;
            distance = candidate;
        }
        if(nearest == null) return;
        Vector2 targetPosition = transforms.get(nearest).position;
        session.emit(GameSession.EventType.POP, targetPosition.x, targetPosition.y, 0f);
        session.defeatThought();
        getEngine().removeEntity(nearest);
    }
}
