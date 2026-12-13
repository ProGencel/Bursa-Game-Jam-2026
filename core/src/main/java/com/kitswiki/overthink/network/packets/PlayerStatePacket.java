package com.kitswiki.overthink.network.packets;

import com.kitswiki.overthink.components.AnimationComponent.Direction;
import com.kitswiki.overthink.components.AnimationComponent.State;

public class PlayerStatePacket {

    public float logicX;
    public float logicY;
    public boolean logicFacingLeft;
    public State logicAnimationState;
    public Direction logicAnimationDirection;

    public float senseX;
    public float senseY;
    public boolean senseFacingLeft;
    public State senseAnimationState;
    public Direction senseAnimationDirection;

    public float elapsedTime;
    public int destroyedBubbles;
    public boolean gameOver;

    public EntityState[] entities = new EntityState[0];
}
