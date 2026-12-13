package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.math.MathUtils;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.factories.EntityFactory;

public class BubbleCreatorSystem extends EntitySystem {

    private final EntityFactory factory;
    private final GameSession gameSession;

    private float elapsed = GameSession.START_SPAWN_INTERVAL - 2f;

    public BubbleCreatorSystem(EntityFactory factory, GameSession gameSession) {
        this.factory = factory;
        this.gameSession = gameSession;
    }

    @Override
    public void update(float deltaTime) {
        elapsed += deltaTime;

        float interval = MathUtils.lerp(GameSession.START_SPAWN_INTERVAL, GameSession.MIN_SPAWN_INTERVAL, gameSession.difficulty());

        if(elapsed >= interval)
        {
            elapsed -= interval;
            factory.createBubble();
        }
    }
}
