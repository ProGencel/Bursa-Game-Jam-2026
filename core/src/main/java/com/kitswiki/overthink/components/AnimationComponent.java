package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class AnimationComponent implements Component {

    public enum State {
        IDLE, WALK
    }

    public enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    public final String character;
    public float time;
    public Animation<TextureRegion> clip;
    public boolean poseChanged = true;

    private State state = State.IDLE;
    private Direction direction = Direction.DOWN;

    public AnimationComponent(String character) {
        this.character = character;
    }

    public State getState() {
        return state;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setPose(State state, Direction direction) {
        if(this.state == state && this.direction == direction) return;
        this.state = state;
        this.direction = direction;
        time = 0f;
        poseChanged = true;
    }
}
