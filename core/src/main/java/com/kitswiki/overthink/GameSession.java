package com.kitswiki.overthink;

import com.badlogic.gdx.assets.AssetManager;

public class GameSession {

    private final AssetManager assetManager;
    private float elapsedTime;

    public boolean gameOver;
    public int destroyedBubbles;
    public final int localPlayerId;

    public GameSession(AssetManager assetManager, boolean host) {
        this.assetManager = assetManager;
        localPlayerId = host ? 1 : 0;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public void updateTime(float deltaTime) {
        elapsedTime += deltaTime;
    }

    public void applySnapshot(float elapsedTime, int destroyedBubbles, boolean gameOver) {
        this.elapsedTime = elapsedTime;
        this.destroyedBubbles = destroyedBubbles;
        this.gameOver = gameOver;
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }
}
