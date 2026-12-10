package com.kitswiki.overthink.systems;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapRenderer;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.TextureComponent;
import com.kitswiki.overthink.components.TransformComponent;
import com.kitswiki.overthink.map.TiledMapReader;

import static com.kitswiki.overthink.utils.Constants.UNIT_SCALE;

public class RenderSystem extends IteratingSystem {

    private final ComponentMapper<TextureComponent> tex = ComponentMapper.getFor(TextureComponent.class);
    private final ComponentMapper<TransformComponent> t = ComponentMapper.getFor(TransformComponent.class);

    private final GameSession gameSession;
    private final OrthographicCamera camera;
    private final SpriteBatch batch;
    private final TiledMap map;
    private final Viewport viewport;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final ScreenViewport hudViewport;
    private final BitmapFont font;
    private final BitmapFont fontDestroy;

    public RenderSystem(GameSession gameSession, TiledMapReader mapReader) {
        super(Family.all(TextureComponent.class, TransformComponent.class).get());
        this.gameSession = gameSession;
        this.camera = new OrthographicCamera();
        this.batch = new SpriteBatch();
        this.map = gameSession.getAssetManager().get("tiled/world.tmx");
        this.viewport = new FitViewport(480f * UNIT_SCALE, 270 * UNIT_SCALE, camera);
        this.mapRenderer = new OrthogonalTiledMapRenderer(map,UNIT_SCALE,batch);
        this.hudViewport = new ScreenViewport();
        this.hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        this.font = new BitmapFont();
        this.fontDestroy = new BitmapFont();
        this.font.getData().setScale(2.5f);
        this.fontDestroy.getData().setScale(1.7f);

        camera.position.set(mapReader.findPointByName("Points","camera_center"),0);
        camera.zoom = 1.5f;
//        camera.zoom = 5f;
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

        renderTimer();
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        TextureComponent tex = this.tex.get(entity);
        TransformComponent t = this.t.get(entity);

//        float w = tex.region.getRegionWidth() * UNIT_SCALE;
//        float h = tex.region.getRegionHeight() * UNIT_SCALE;
        float w = 1;
        float h = 2;
        float x = t.position.x - w/2;
        float y = t.position.y - h/2f;

        batch.draw(tex.region,x,y,w,h);//TODO prototipten sonra burayi duzelt

    }

    public void resize(int width, int height)
    {
        viewport.update(width,height);
        hudViewport.update(width,height,true);
    }

    public void dispose()
    {
        font.dispose();
        fontDestroy.dispose();
        batch.dispose();
        mapRenderer.dispose();
    }

    private void renderTimer()
    {
        int seconds = (int) gameSession.getElapsedTime();
        String time = String.format("%02d:%02d", seconds / 60, seconds % 60);
        String destroyed = String.format("Katledilen risk üyesi sayisi: "+ gameSession.destroyedBubbles);

        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);

        float x = 20f;
        float y = hudViewport.getWorldHeight() - 20f;

        if(gameSession.gameOver)
        {
            x = hudViewport.getWorldWidth()/2;
            y = hudViewport.getWorldHeight()/2;
        }

        batch.begin();

        font.setColor(Color.BLACK);
        font.draw(batch, time, x + 2f, y - 2f);

        font.setColor(Color.WHITE);
        font.draw(batch, time, x, y);

        fontDestroy.setColor(Color.BLACK);
        fontDestroy.draw(batch, destroyed, x + 102f, y - 2f);

        fontDestroy.setColor(Color.WHITE);
        fontDestroy.draw(batch, destroyed, x + 100f, y);

        batch.end();
    }


    public Viewport getViewport() {
        return viewport;
    }

    public OrthographicCamera getCamera() {
        return camera;
    }
}
