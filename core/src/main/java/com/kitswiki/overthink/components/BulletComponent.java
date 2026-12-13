package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.utils.Pool;

public class BulletComponent implements Component, Pool.Poolable {

    public float angle;
    public float scale = 1f;
    public int remainingHits = 1;
    public float lifeTime = 3f;

    @Override
    public void reset() {
        angle = 0f;
        scale = 1f;
        remainingHits = 1;
        lifeTime = 3f;
    }
}
