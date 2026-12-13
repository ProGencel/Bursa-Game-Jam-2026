package com.kitswiki.overthink.screens;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.PooledEngine;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.physics.box2d.Box2D;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Main;
import com.kitswiki.overthink.components.InputComponent;
import com.kitswiki.overthink.factories.EntityFactory;
import com.kitswiki.overthink.map.ObjectCreator;
import com.kitswiki.overthink.map.TiledMapReader;
import com.kitswiki.overthink.network.LanConnection;
import com.kitswiki.overthink.network.PlayerNetworkSync;
import com.kitswiki.overthink.systems.*;

import java.util.Locale;

public class GameScreen extends ScreenAdapter {

    private final Main game;
    private final PooledEngine engine = new PooledEngine();
    private final GameSession gameSession;
    private final RenderSystem renderSystem;
    private final PhysicSystem physicSystem;
    private final LanConnection network;
    private final PlayerNetworkSync networkSync;
    private final boolean host;
    private final Entity logic;
    private final Entity sense;

    private final Stage stage = new Stage(new FitViewport(640, 480));
    private final Label stats;
    private final Label connection;
    private final Label controls;
    private final Label result;
    private final Label finalStats;
    private final Table overlay;

    public GameScreen(Main game, GameSession gameSession, Skin skin, LanConnection network, boolean host) {
        this.game = game;
        this.gameSession = gameSession;
        this.network = network;
        this.host = host;

        var mapReader = new TiledMapReader(gameSession.getAssetManager().get("tiled/world.tmx"));
        renderSystem = new RenderSystem(gameSession, mapReader);

        boolean simulateLocally = host || network == null;
        if(simulateLocally) Box2D.init();
        physicSystem = simulateLocally ? new PhysicSystem() : null;
        var factory = new EntityFactory(engine, gameSession, mapReader, simulateLocally ? physicSystem.getWorld() : null);

        sense = factory.createSense();
        logic = factory.createLogic();
        var kid = new ObjectCreator(mapReader, factory).createKid();
        networkSync = network == null ? null : new PlayerNetworkSync(network, engine, factory, gameSession, logic, sense, host);

        engine.addSystem(new PlayerInputSystem(gameSession));
        if(simulateLocally)
        {
            engine.addSystem(new MovementSystem());
            engine.addSystem(new ShootingFireSystem(factory));
            engine.addSystem(new BubbleCreatorSystem(factory, gameSession));
            engine.addSystem(new BubbleFollowSystem(kid, gameSession));
            engine.addSystem(physicSystem);
            engine.addSystem(new PhysicSyncSystem());
            engine.addSystem(new InteractSystem(logic, kid, gameSession));
            engine.addSystem(new BulletSystem(gameSession));
        }

        engine.addSystem(new AnimationSystem(gameSession.getAssetManager().get("atlas/cooked/Bursa Game Jam 2026.atlas")));
        engine.addSystem(renderSystem);
        renderSystem.setProcessing(false);

        Table root = new Table();
        root.setFillParent(true);
        root.top().pad(12);
        stage.addActor(root);

        Table hud = new Table(skin);
        hud.setBackground("panel");
        hud.pad(10);
        hud.defaults().left().padRight(14);
        stats = new Label("", skin);
        connection = new Label("", skin);
        hud.add(stats);
        hud.add(connection).padRight(0).row();
        controls = new Label("", skin);
        hud.add(controls).colspan(2);
        updateControls();
        root.add(hud).growX();

        Table center = new Table();
        center.setFillParent(true);
        stage.addActor(center);
        overlay = new Table(skin);
        overlay.setBackground("panel");
        overlay.pad(28);
        center.add(overlay).width(330);
        result = new Label("", skin);
        result.setFontScale(2f);
        finalStats = new Label("", skin);
        TextButton back = new TextButton("Main Menu", skin);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.showMenu();
            }
        });
        overlay.add(result).left().padBottom(16).row();
        overlay.add(finalStats).left().padBottom(18).row();
        overlay.add(back).width(240).height(38).row();
        overlay.setVisible(false);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void hide() {
        if(Gdx.input.getInputProcessor() == stage) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))
        {
            game.showMenu();
            return;
        }

        if(networkSync != null) networkSync.beforeUpdate(delta);
        if(!gameSession.gameOver && (network == null || network.isConnected()))
        {
            if(network == null && Gdx.input.isKeyJustPressed(Input.Keys.K)) switchPlayer();
            if(physicSystem != null) gameSession.updateTime(delta);
            engine.update(delta);
        }
        if(networkSync != null) networkSync.afterUpdate(delta);

        ScreenUtils.clear(0, 0, 0, 1);
        renderSystem.update(delta);
        drawHud(delta);
    }

    private void switchPlayer() {
        InputComponent previous = (gameSession.localPlayerId == 0 ? logic : sense).getComponent(InputComponent.class);
        previous.dir.setZero();
        previous.interact = false;
        gameSession.localPlayerId = 1 - gameSession.localPlayerId;
        updateControls();
    }

    private void updateControls() {
        String roleControls = gameSession.localPlayerId == 0 ? "Logic  |  WASD Move  |  E Solve a nearby Bubble"
                                                             : "Sense  |  WASD Move  |  E Fire while moving";
        controls.setText(network == null ? roleControls + "  |  K Switch" : roleControls);
    }

    private void drawHud(float delta) {
        int seconds = (int) gameSession.getElapsedTime();
        String time = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        stats.setText(time + "  |  Bubbles defeated: " + gameSession.destroyedBubbles);
        connection.setText(network == null ? "Test Mode" : network.isConnected() ? (host || networkSync.hasReceivedSnapshot() ? "LAN connected" : "Syncing...")
                                                 : "LAN disconnected");

        if(gameSession.gameOver || (network != null && !network.isConnected()))
        {
            overlay.setVisible(true);
            result.setText(gameSession.gameOver ? "Game Over" : "Connection lost");
            finalStats.setText("Survived: " + time + "\nBubbles defeated: " + gameSession.destroyedBubbles);
        }

        stage.act(delta);
        stage.getViewport().apply();
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        renderSystem.resize(width, height);
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        if(network != null) network.close();
        engine.removeAllEntities();
        engine.removeAllSystems();
        if(physicSystem != null) physicSystem.getWorld().dispose();
        renderSystem.dispose();
        stage.dispose();
    }
}
