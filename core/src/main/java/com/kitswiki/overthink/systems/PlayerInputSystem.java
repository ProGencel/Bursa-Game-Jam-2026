package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.kitswiki.overthink.components.TransformComponent;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.components.PlayerComponent;

public class PlayerInputSystem extends IteratingSystem {

    private final ComponentMapper<InputComponent> i = ComponentMapper.getFor(InputComponent.class);
    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);

    private final GameSession gameSession;

    private final RenderSystem renderer;
    private final Vector2 mouse = new Vector2();
    private boolean blockFire;

    public PlayerInputSystem(GameSession gameSession, RenderSystem renderer) {
        super(Family.all(PlayerComponent.class, InputComponent.class).get());
        this.gameSession = gameSession;
        this.renderer = renderer;
    }

    public void blockFireUntilReleased() {
        blockFire = true;
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        InputComponent i = this.i.get(entity);
        PlayerComponent p = this.p.get(entity);

        if(p.playerId != gameSession.localPlayerId)
        {
            return;
        }

        i.clearActions();
        i.dir.setZero();
        if(p.playerId == 1)
        {
            renderer.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
            Vector2 origin = entity.getComponent(TransformComponent.class).position;
            if(mouse.sub(origin.x, origin.y + ShootingFireSystem.HAND_Y).len2() > 0.001f) i.aimAngle = MathUtils.atan2(mouse.y, mouse.x) * MathUtils.radiansToDegrees;
            if(!Gdx.input.isButtonPressed(Input.Buttons.LEFT) && !Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))
                blockFire = false;
            i.fire = !blockFire && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        }

        else i.interact = Gdx.input.isKeyJustPressed(Input.Keys.E);

        if(Gdx.input.isKeyPressed(Input.Keys.W)) i.dir.y += 1;
        if(Gdx.input.isKeyPressed(Input.Keys.S)) i.dir.y -= 1;
        if(Gdx.input.isKeyPressed(Input.Keys.A)) i.dir.x -= 1;
        if(Gdx.input.isKeyPressed(Input.Keys.D)) i.dir.x += 1;

        i.dir.nor();
    }
}
