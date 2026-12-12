package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.kitswiki.overthink.enums.PlayerType;

public class PlayerComponent implements Component {

    public int playerId;
    public PlayerType playerType;
    public boolean facingLeft;

}
