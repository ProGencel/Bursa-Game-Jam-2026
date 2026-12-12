package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.Gdx;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.enums.InteractType;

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

        kidComp.interactTarget = findInteractTarget(kid);

        if(kidComp.interactTarget != null)
        {
            //interactWKid(kidComp.interactTarget);
            return;
        }

        logicComp.interactTarget = findInteractTarget(logic);

        if(logicComp.interactTarget != null && in.get(logic).interact)
        {
            interactWLogic(logicComp.interactTarget);
        }

        senseComp.interactTarget = findInteractTarget(sense);

        if(senseComp.interactTarget != null)
        {
            interactWSense(senseComp.interactTarget);
            senseComp.interactTarget = null;
        }
    }

    private Entity findInteractTarget(Entity entity)
    {
        for(Entity e : c.get(entity).touching)
        {
            if(!i.has(e) || !b.has(e) || e.isScheduledForRemoval()) continue;

            if(i.get(e).interactType != InteractType.DESTROY) continue;

            BubbleComponent bubble = b.get(e);

            if(entity == logic && bubble.isCanDestroyable) continue;

            if(entity == sense && !bubble.isCanDestroyable) continue;

            return e;
        }

        return null;
    }

    private void interactWKid(Entity target)
    {
        endGame();
    }

    private void interactWLogic(Entity target)
    {
        b.get(target).isCanDestroyable = true;
    }

    private void interactWSense(Entity target)
    {
        interactDestroy(target);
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
