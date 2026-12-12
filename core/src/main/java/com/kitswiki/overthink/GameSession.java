package com.kitswiki.overthink;

import com.badlogic.gdx.assets.AssetManager;

public class GameSession {

    private final AssetManager assetManager;
    private float elapsedTime;
    private float gameOverTimer;
    public boolean gameOver = false;
    public int destroyedBubbles = 0;
    public int localPlayerId = 0;

    public float getElapsedTime() {
        return elapsedTime;
    }

    public void updateTime(float deltaTime) {
        if(!gameOver)
        {
            elapsedTime += deltaTime;
        }
    }

    public void changePlayer()
    {
        localPlayerId = localPlayerId == 0 ? 1 : 0;
    }

    public void updateTimer(float delta)
    {
        gameOverTimer += delta;
    }

    public float getGameOverTimer() {
        return gameOverTimer;
    }

    public GameSession() {
        this.assetManager = new AssetManager();
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }
}
