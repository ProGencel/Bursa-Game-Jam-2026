package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;

public class BulletComponent implements Component, Pool.Poolable {

    public final Vector2 dir = new Vector2();
    public float speed = 7.5f;
    public float lifeTime = 3f;

    @Override
    public void reset() {
        dir.setZero();
        lifeTime = 3f;
    }
}
