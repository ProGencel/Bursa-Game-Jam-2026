package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.Entity;

public class PlayerComponent implements Component {
    public Entity interactTarget;
    public boolean interact;
}
