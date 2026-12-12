package com.kitswiki.overthink.screens;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.PooledEngine;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.physics.box2d.Box2DDebugRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.factories.EntityFactory;
import com.kitswiki.overthink.map.ObjectCreator;
import com.kitswiki.overthink.map.TiledMapReader;
import com.kitswiki.overthink.network.LanConnection;
import com.kitswiki.overthink.network.PlayerNetworkSync;
import com.kitswiki.overthink.systems.*;

public class GameScreen implements Screen {

    private final PooledEngine engine;
    private final GameSession gameSession;

    private final RenderSystem renderSystem;
    private final PhysicSystem physicSystem;

    private final TiledMapReader mapReader;

    private final EntityFactory entityFactory;
    private final ObjectCreator objectCreator;

    private final Box2DDebugRenderer debugRenderer;

    private LanConnection network;
    private PlayerNetworkSync networkSync;
    private boolean testSent;

    private Entity sense;
    private Entity logic;
    private Entity kid;

    public GameScreen(GameSession gameSession) {
        this.engine = new PooledEngine();
        this.gameSession = gameSession;
        this.mapReader = new TiledMapReader(gameSession.getAssetManager().get("tiled/world.tmx"));

        this.renderSystem = new RenderSystem(gameSession,mapReader);
        this.physicSystem = new PhysicSystem();

        this.entityFactory = new EntityFactory(engine,gameSession,mapReader,physicSystem.getWorld());
        this.objectCreator = new ObjectCreator(mapReader,entityFactory);
        this.debugRenderer = new Box2DDebugRenderer();
    }

    @Override
    public void show() {

        sense = entityFactory.createSense();
        logic = entityFactory.createLogic();
        kid = objectCreator.createKid();

        engine.addSystem(new PlayerInputSystem(gameSession));
        engine.addSystem(new BubbleCreatorSystem(entityFactory,gameSession));
        engine.addSystem(new MovementSystem(gameSession));
        engine.addSystem(new BubbleFollowSystem(kid,gameSession));
        engine.addSystem(physicSystem);
        engine.addSystem(new PhysicSyncSystem());
        engine.addSystem(renderSystem);
        engine.addSystem(new InteractSystem(logic,sense,kid,gameSession));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0,0,0,1);

        handleNetwork();

        if(networkSync != null) networkSync.beforeUpdate();

        gameSession.updateTime(delta);
        engine.update(delta);

        renderSystem.getViewport().apply();
        debugRenderer.render(physicSystem.getWorld(),renderSystem.getCamera().combined);

        if(networkSync != null) networkSync.afterUpdate(delta);
    }

    private void handleNetwork()
    {
        if(network != null) return;

        if(Gdx.input.isKeyJustPressed(Input.Keys.F5))
        {
            startMultiplayer(true);
        }
        else if(Gdx.input.isKeyJustPressed(Input.Keys.F6))
        {
            startMultiplayer(false);
        }
    }

    private void startMultiplayer(boolean host)
    {
        Gdx.graphics.setTitle(host ? "Overthink - HOST" : "Overthink - CLIENT");
        if(host)
        {
            gameSession.localPlayerId = 1;
            network = LanConnection.host(54555);
        }
        else
        {
            gameSession.localPlayerId = 0;
            network = LanConnection.join("10.0.0.35", 54555);
        }

        networkSync = new PlayerNetworkSync(network, logic, sense, host);

        engine.getSystem(BubbleCreatorSystem.class).setProcessing(false);
        engine.getSystem(BubbleFollowSystem.class).setProcessing(false);
        engine.getSystem(InteractSystem.class).setProcessing(false);

        if(!host)
        {
            engine.getSystem(MovementSystem.class).setProcessing(false);
            engine.getSystem(PhysicSystem.class).setProcessing(false);
            engine.getSystem(PhysicSyncSystem.class).setProcessing(false);
        }
    }

    @Override
    public void resize(int width, int height) {
        renderSystem.resize(width,height);
    }

    @Override
    public void pause() {

    }

    @Override
    public void resume() {

    }

    @Override
    public void hide() {

    }

    @Override
    public void dispose() {
        renderSystem.dispose();
        if(network != null)
        {
            network.close();
        }
    }
}
