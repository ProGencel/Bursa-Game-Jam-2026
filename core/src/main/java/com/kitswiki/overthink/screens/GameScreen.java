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
    private boolean testSent;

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

        Entity sense = entityFactory.createSense();
        Entity logic = entityFactory.createLogic();
        Entity kid = objectCreator.createKid();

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
        testNetwork();
        if(Gdx.input.isKeyJustPressed(Input.Keys.K))
        {
            gameSession.changePlayer();
        }

        gameSession.updateTime(delta);
        engine.update(delta);

        renderSystem.getViewport().apply();
        debugRenderer.render(physicSystem.getWorld(),renderSystem.getCamera().combined);
    }

    private void testNetwork()
    {
        if(network == null)
        {
            if(Gdx.input.isKeyJustPressed(Input.Keys.F5))
            {
                network = LanConnection.host(54555);
                Gdx.graphics.setTitle("Host: Waiting for client...");
            }
            else if(Gdx.input.isKeyJustPressed(Input.Keys.F6))
            {
                network = LanConnection.join("192.168.56.1", 54555);
                Gdx.graphics.setTitle("Client: larping...");
            }

            return;
        }

        if(network.getError() != null)
        {
            Gdx.graphics.setTitle(network.getError());
            return;
        }

        if(network.isConnected() && !testSent)
        {
            network.send("NABER");
            testSent = true;

            Gdx.graphics.setTitle("Connected!");
        }

        String message;

        while((message = network.receive()) != null)
        {
            Gdx.app.log("NETWORK", message);
            Gdx.graphics.setTitle("Received: "+ message);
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
