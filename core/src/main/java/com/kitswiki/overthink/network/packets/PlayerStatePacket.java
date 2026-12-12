package com.kitswiki.overthink.network.packets;

public class PlayerStatePacket {

    public float logicX;
    public float logicY;
    public boolean logicFacingLeft;

    public float senseX;
    public float senseY;
    public boolean senseFacingLeft;

    public float elapsedTime;
    public int destroyedBubbles;
    public boolean gameOver;

    public EntityState[] entities = new EntityState[0];
}
