package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.EntitySystem;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.factories.EntityFactory;

public class BubbleCreatorSystem extends EntitySystem {

    private final EntityFactory factory;
    private final GameSession gameSession;

    private float elapsed;

    public BubbleCreatorSystem(EntityFactory factory, GameSession gameSession) {
        this.factory = factory;
        this.gameSession = gameSession;
    }

    @Override
    public void update(float deltaTime) {
        elapsed += deltaTime;

        float interval = Math.max(0.3f, 2f - gameSession.getElapsedTime() * 0.015f);

        if(elapsed >= interval)
        {
            elapsed -= interval;
            factory.createBubble();
        }
    }
}
