package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;

public class ContactComponent implements Component, Pool.Poolable {

    public final Array<Entity> touching = new Array<>();

    @Override
    public void reset() {
        touching.clear();
    }
}
