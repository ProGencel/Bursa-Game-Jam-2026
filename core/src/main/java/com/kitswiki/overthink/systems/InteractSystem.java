package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.BubbleComponent;
import com.kitswiki.overthink.components.ContactComponent;
import com.kitswiki.overthink.components.InputComponent;

public class InteractSystem extends EntitySystem {

    private final ComponentMapper<ContactComponent> c = ComponentMapper.getFor(ContactComponent.class);
    private final ComponentMapper<InputComponent> in = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<BubbleComponent> b = ComponentMapper.getFor(BubbleComponent.class);

    private final Entity logic;
    private final Entity kid;
    private final GameSession gameSession;

    public InteractSystem(Entity logic, Entity kid, GameSession gameSession) {
        this.logic = logic;
        this.kid = kid;
        this.gameSession = gameSession;
    }

    @Override
    public void update(float deltaTime) {
        for(Entity target : c.get(kid).touching)
        {
            if(b.has(target) && !target.isScheduledForRemoval())
            {
                gameSession.gameOver = true;
                return;
            }
        }

        if(!in.get(logic).interact) return;

        for(Entity target : c.get(logic).touching)
        {
            if(!b.has(target) || target.isScheduledForRemoval()) continue;

            BubbleComponent bubble = b.get(target);
            if(bubble.isCanDestroyable) continue;

            bubble.isCanDestroyable = true;
            return;
        }
    }
}
