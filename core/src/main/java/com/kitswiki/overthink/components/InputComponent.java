package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;

public class InputComponent implements Component {

    public final Vector2 dir = new Vector2();

    public boolean interact;
    public boolean fire;
    public float aimAngle;

    public void clearActions() {
        interact = false;
        fire = false;
    }
}
