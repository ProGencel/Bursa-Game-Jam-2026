package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.PlayerComponent;

public class PlayerInputSystem extends IteratingSystem {

    private final ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);

    public PlayerInputSystem() {
        super(Family.all(PlayerComponent.class,InputComponent.class).get());
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        InputComponent i = this.i.get(entity);
        PlayerComponent p = this.p.get(entity);

        p.interact = Gdx.input.isKeyJustPressed(Input.Keys.L);

        i.dir.set(0, 0);
        if (Gdx.input.isKeyPressed(Input.Keys.W)) i.dir.y += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) i.dir.y -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) i.dir.x -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) i.dir.x += 1;


        i.dir.nor();
    }
}
