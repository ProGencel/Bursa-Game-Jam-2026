package com.kitswiki.overthink.network.packets;

import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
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
    public boolean won;
    public int melatonin;
    public int dreamDust;
    public boolean[] reachedThresholds;
    public Upgrade[] offers;
    public float choiceSeconds;
    public int[] upgrades;
    public GameSession.DreamEvent[] events;

    public EntityState[] entities = new EntityState[0];
}
