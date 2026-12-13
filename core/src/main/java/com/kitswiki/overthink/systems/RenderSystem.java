package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.AnimationComponent;
import com.kitswiki.overthink.components.BubbleComponent;
import com.kitswiki.overthink.components.PlayerComponent;
import com.kitswiki.overthink.components.TextureComponent;
import com.kitswiki.overthink.components.TransformComponent;
import com.kitswiki.overthink.map.TiledMapReader;

import static com.kitswiki.overthink.utils.Constants.UNIT_SCALE;

public class RenderSystem extends IteratingSystem {

    private static final Color SOLVED_TINT = Color.valueOf("85eeb0");

    private final ComponentMapper<TextureComponent> tex = ComponentMapper.getFor(TextureComponent.class);
    private final ComponentMapper<TransformComponent> t = ComponentMapper.getFor(TransformComponent.class);
    private final ComponentMapper<BubbleComponent> b = ComponentMapper.getFor(BubbleComponent.class);
    private final ComponentMapper<PlayerComponent> p = ComponentMapper.getFor(PlayerComponent.class);
    private final ComponentMapper<AnimationComponent> a = ComponentMapper.getFor(AnimationComponent.class);

    private final OrthographicCamera camera = new OrthographicCamera();
    private final SpriteBatch batch = new SpriteBatch();
    private final Viewport viewport = new FitViewport(480f * UNIT_SCALE, 270 * UNIT_SCALE, camera);
    private final OrthogonalTiledMapRenderer mapRenderer;

    public RenderSystem(GameSession gameSession, TiledMapReader mapReader) {
        super(Family.all(TextureComponent.class, TransformComponent.class).get());
        TiledMap map = gameSession.getAssetManager().get("tiled/world.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map, UNIT_SCALE, batch);

        camera.position.set(mapReader.findPointByName("Points","camera_center"),0);
        camera.zoom = 1.5f;
        camera.update();
    }

    @Override
    public void update(float deltaTime) {
        viewport.apply();
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.begin();
        super.update(deltaTime);
        batch.end();
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        TextureComponent tex = this.tex.get(entity);
        TransformComponent t = this.t.get(entity);
        BubbleComponent bubble = b.get(entity);
        PlayerComponent player = p.get(entity);
        AnimationComponent animation = a.get(entity);

        TextureRegion region = tex.region;
        boolean facingLeft = player != null && player.facingLeft;
        if(animation != null && animation.clip != null)
        {
            region = animation.clip.getKeyFrame(animation.time);
            facingLeft = animation.getDirection() == AnimationComponent.Direction.LEFT;
        }
        if(region == null) return;

        float w = region.getRegionWidth() * UNIT_SCALE;
        float h = region.getRegionHeight() * UNIT_SCALE;
        float x = t.position.x - w / 2f;
        float y = t.position.y - h / 2f;

        boolean solved = bubble != null && bubble.isCanDestroyable;
        if(solved) batch.setColor(SOLVED_TINT);
        if(facingLeft)
        {
            batch.draw(region, x + w, y, -w, h);
        }
        else
        {
            batch.draw(region, x, y, w, h);
        }
        if(solved) batch.setColor(Color.WHITE);
    }

    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    public void dispose() {
        mapRenderer.dispose();
        batch.dispose();
    }
}
