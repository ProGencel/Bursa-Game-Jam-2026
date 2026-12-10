package com.kitswiki.overthink.systems;


import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.Gdx;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;

public class InteractSystem extends EntitySystem {

    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);
    private final ComponentMapper<ContactComponent> c = ComponentMapper.getFor(ContactComponent.class);
    private final ComponentMapper<InteractableComponent> i = ComponentMapper.getFor(InteractableComponent.class);
    private final ComponentMapper<SleepyComponent> s = ComponentMapper.getFor(SleepyComponent.class);

    private final Entity player;
    private final Entity sleepy;
    private final GameSession gameSession;

    public InteractSystem(Entity player, Entity sleepy, GameSession gameSession) {
        this.player = player;
        this.sleepy = sleepy;
        this.gameSession = gameSession;
    }

    @Override
    public void update(float deltaTime) {
        PlayerComponent p = this.p.get(player);
        SleepyComponent s = this.s.get(sleepy);

        if(gameSession.gameOver)
        {
            gameSession.updateTimer(deltaTime);
        }

        p.interactTarget = null;
        s.interactTarget = null;

        for(Entity e : c.get(player).touching)
        {
            if(i.has(e))
            {
                p.interactTarget = e;
                break;
            }
        }

        for(Entity e : c.get(sleepy).touching)
        {
            if(i.has(e))
            {
                s.interactTarget = e;
                break;
            }
        }

        if(p.interactTarget != null && p.interact)
        {
            interactWPlayer(p.interactTarget);
        }

        if(s.interactTarget != null)
        {
            interactWSleepy(s.interactTarget);
        }

    }

    public void interactWPlayer(Entity target)
    {
        InteractableComponent i = this.i.get(target);
        switch (i.interactType)
        {
            case DESTROY -> interactDestroy(target);
        }
    }

    public void interactWSleepy(Entity target)
    {
        InteractableComponent i = this.i.get(target);
        switch (i.interactType)
        {
            case DESTROY -> endGame();//bu mimari hic moduler degil jam oldugu icin bu sekilde yaptik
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
        if(gameSession.getGameOverTimer() > 3f)
        {
            Gdx.app.exit();
        }
    }
}
