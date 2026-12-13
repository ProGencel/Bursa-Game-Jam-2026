package com.kitswiki.overthink.network.packets;

public class InputPacket {

    public float dirX;
    public float dirY;

    // Total E presses this match, so coalescing packets preserves each press.
    public long interactCount;
    public int choiceRound;
    public int upgradeOption = -1;
}
