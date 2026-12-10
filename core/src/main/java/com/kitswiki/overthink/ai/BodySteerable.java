package com.kitswiki.overthink.ai;

import com.badlogic.gdx.ai.steer.SteerableAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;

public class BodySteerable extends SteerableAdapter<Vector2> {

    private Body body;

    public BodySteerable(Body body) {
        this.body = body;
    }

    public BodySteerable(){}

    @Override
    public Vector2 getPosition() {
        return body.getPosition();
    }

    @Override
    public Vector2 getLinearVelocity() {
        return body.getLinearVelocity();
    }

    @Override
    public float getMaxLinearAcceleration() {
        return 1f;
    }

    public void setBody(Body body) {
        this.body = body;
    }
}
