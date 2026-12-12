package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.Gdx;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;

public class InteractSystem extends EntitySystem {

    private final ComponentMapper<LogicComponent> l = ComponentMapper.getFor(LogicComponent.class);
    private final ComponentMapper<SenseComponent> s = ComponentMapper.getFor(SenseComponent.class);
    private final ComponentMapper<ContactComponent> c = ComponentMapper.getFor(ContactComponent.class);
    private final ComponentMapper<InteractableComponent> i = ComponentMapper.getFor(InteractableComponent.class);
    private final ComponentMapper<InputComponent> in = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<KidComponent> k = ComponentMapper.getFor(KidComponent.class);
    private final ComponentMapper<BubbleComponent> b = ComponentMapper.getFor(BubbleComponent.class);

    private final Entity logic;
    private final Entity sense;
    private final Entity kid;
    private final GameSession gameSession;

    public InteractSystem(Entity logic, Entity sense, Entity kid, GameSession gameSession) {
        this.logic = logic;
        this.sense = sense;
        this.kid = kid;
        this.gameSession = gameSession;
    }

    @Override
    public void update(float deltaTime) {
        if(gameSession.gameOver)
        {
            gameSession.updateTimer(deltaTime);

            if(gameSession.getGameOverTimer() >= 3f)
            {
                Gdx.app.exit();
            }

            return;
        }

        LogicComponent logicComp = l.get(logic);
        SenseComponent senseComp = s.get(sense);
        KidComponent kidComp = k.get(kid);

        Entity destroyedTarget = null;

        kidComp.interactTarget = findInteractTarget(kid,null);

        if(kidComp.interactTarget != null)
        {
            interactWKid(kidComp.interactTarget);
        }


        logicComp.interactTarget = findInteractTarget(logic, null);

        if(logicComp.interactTarget != null && in.get(logic).interact)
        {
            if(interactWLogic(logicComp.interactTarget))
            {
                destroyedTarget = logicComp.interactTarget;
                logicComp.interactTarget = null;
            }
        }

        senseComp.interactTarget = findInteractTarget(sense, destroyedTarget);

        if(senseComp.interactTarget != null)
        {
            interactWSense(senseComp.interactTarget);
        }
    }

    private Entity findInteractTarget(Entity entity, Entity ignored)
    {
        for(Entity e : c.get(entity).touching)
        {
            if(e != ignored && i.has(e))
            {
                return e;
            }
        }

        return null;
    }

    private void interactWKid(Entity target)
    {
        InteractableComponent interactable = i.get(target);

        switch(interactable.interactType)
        {
            case DESTROY -> {
                endGame();
            }
        }
    }

    private boolean interactWLogic(Entity target)
    {
        InteractableComponent interactable = i.get(target);

        switch(interactable.interactType)
        {
            case DESTROY -> {
                interactDestroy(target);
                return true;
            }
        }

        return false;
    }

    private void interactWSense(Entity target)
    {
        InteractableComponent interactable = i.get(target);
        BubbleComponent bubb = this.b.get(target);

        switch(interactable.interactType)
        {
            case DESTROY -> {
                if(!bubb.isCanDestroyable)
                {
                    bubb.isCanDestroyable = true;
                }
            }
        }
    }

    private void interactDestroy(Entity entity)
    {
        gameSession.destroyedBubbles++;
        getEngine().removeEntity(entity);
    }

    private void endGame()
    {
        gameSession.gameOver = true;
    }
}
