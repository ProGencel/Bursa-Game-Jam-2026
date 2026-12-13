package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.kitswiki.overthink.components.AnimationComponent;
import com.kitswiki.overthink.components.AnimationComponent.Direction;
import com.kitswiki.overthink.components.AnimationComponent.State;
import com.kitswiki.overthink.components.BodyComponent;

import java.util.Locale;

public class AnimationSystem extends IteratingSystem {

    private static final float IDLE_FRAME_DURATION = 0.20f;
    private static final float WALK_FRAME_DURATION = 0.10f;
    private static final float MIN_WALK_SPEED = 0.01f;
    private static final float DIRECTION_BIAS = 1.1f;

    private final ComponentMapper<AnimationComponent> a = ComponentMapper.getFor(AnimationComponent.class);
    private final ComponentMapper<BodyComponent> b = ComponentMapper.getFor(BodyComponent.class);
    private final TextureAtlas atlas;
    private final ObjectMap<String, Animation<TextureRegion>> clips = new ObjectMap<>();

    public AnimationSystem(TextureAtlas atlas) {
        super(Family.all(AnimationComponent.class).get());
        this.atlas = atlas;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        AnimationComponent animation = a.get(entity);
        BodyComponent body = b.get(entity);
        if(body != null && body.body != null) updatePose(animation, body.body.getLinearVelocity());

        if(animation.poseChanged)
        {
            State state = animation.getState();
            Direction direction = animation.getDirection() == Direction.LEFT ? Direction.RIGHT : animation.getDirection();
            animation.clip = findClip(animation.character, state, direction);
            if(animation.clip == null) animation.clip = findClip(animation.character, state == State.IDLE ? State.WALK : State.IDLE, direction);
            animation.poseChanged = false;
        }
        else if(animation.clip != null)
        {
            animation.time = (animation.time + deltaTime) % animation.clip.getAnimationDuration();
        }
    }

    private void updatePose(AnimationComponent animation, Vector2 velocity) {
        Direction direction = animation.getDirection();
        if(velocity.len2() < MIN_WALK_SPEED * MIN_WALK_SPEED)
        {
            animation.setPose(State.IDLE, direction);
            return;
        }

        float x = Math.abs(velocity.x);
        float y = Math.abs(velocity.y);
        // Keep the previous axis near a diagonal so small physics changes cannot flip it repeatedly.
        boolean wasHorizontal = direction == Direction.LEFT || direction == Direction.RIGHT;
        boolean horizontal = wasHorizontal ? x * DIRECTION_BIAS >= y : x > y * DIRECTION_BIAS;
        direction = horizontal ? (velocity.x < 0f ? Direction.LEFT : Direction.RIGHT)
                               : (velocity.y < 0f ? Direction.DOWN : Direction.UP);
        animation.setPose(State.WALK, direction);
    }

    private Animation<TextureRegion> findClip(String character, State state, Direction direction) {
        String name = character + "_" + state.name().toLowerCase(Locale.ROOT) + "_" + direction.name().toLowerCase(Locale.ROOT);
        if(!clips.containsKey(name))
        {
            Array<TextureAtlas.AtlasRegion> frames = atlas.findRegions(name);
            float duration = state == State.IDLE ? IDLE_FRAME_DURATION : WALK_FRAME_DURATION;
            clips.put(name, frames.isEmpty() ? null : new Animation<>(duration, frames, Animation.PlayMode.LOOP));
        }
        return clips.get(name);
    }
}
