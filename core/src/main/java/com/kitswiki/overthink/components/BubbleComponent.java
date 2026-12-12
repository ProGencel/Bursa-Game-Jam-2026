package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;

public class BubbleComponent implements Component, Pool.Poolable {

    public final Vector2 dir = new Vector2();
    public boolean isCanDestroyable;

    @Override
    public void reset() {
        dir.setZero();
        isCanDestroyable = false;
    }

}
