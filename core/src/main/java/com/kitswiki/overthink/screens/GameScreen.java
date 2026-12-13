package com.kitswiki.overthink.screens;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.PooledEngine;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.physics.box2d.Box2D;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Main;
import com.kitswiki.overthink.Upgrade;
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
    private final AnimationSystem animations;
    private final PlayerInputSystem playerInput;
    private final Table upgradePanel;
    private final Label choiceTimer;
    private final Label dreaming;
    private int visibleChoiceRound;
    private int lastEventId;
    private float uiTime;
    private final TextButton[] upgradeButtons = new TextButton[3];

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

        boolean simulateLocally = host || network == null;
        if(simulateLocally) Box2D.init();
        physicSystem = simulateLocally ? new PhysicSystem() : null;
        var factory = new EntityFactory(engine, gameSession, mapReader, simulateLocally ? physicSystem.getWorld() : null);

        factory.createMapCollisions();
        sense = factory.createSense();
        logic = factory.createLogic();
        var kid = new ObjectCreator(mapReader, factory).createKid();
        renderSystem = new RenderSystem(gameSession, skin.get("pixel", Texture.class), kid);
        networkSync = network == null ? null : new PlayerNetworkSync(network, engine, factory, gameSession, logic, sense, host);

        playerInput = new PlayerInputSystem(gameSession, renderSystem);
        engine.addSystem(playerInput);
        if(simulateLocally)
        {
            engine.addSystem(new MovementSystem(gameSession));
            engine.addSystem(new ShootingFireSystem(factory, gameSession));
            engine.addSystem(new BubbleCreatorSystem(factory, gameSession));
            engine.addSystem(new BubbleFollowSystem(kid, gameSession));
            engine.addSystem(physicSystem);
            engine.addSystem(new PhysicSyncSystem());
            engine.addSystem(new BulletSystem(gameSession));
            engine.addSystem(new InteractSystem(logic, kid, gameSession));
        }

        animations = new AnimationSystem(gameSession.getAssetManager().get("atlas/cooked/Bursa Game Jam 2026.atlas"));
        engine.addSystem(animations);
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
        hud.add(stats).growX();
        hud.add(connection).padRight(0).row();
        controls = new Label("", skin);
        controls.setWrap(true);
        hud.add(controls).colspan(2).growX().minHeight(22).padBottom(6).row();
        hud.add(new SleepMeter(skin)).colspan(2).growX().height(16).padRight(0);
        updateControls();
        root.add(hud).growX();

        Table center = new Table();
        center.setFillParent(true);
        stage.addActor(center);
        overlay = new Table(skin);
        overlay.setBackground("panel");
        overlay.pad(28);
        center.add(overlay).width(420);
        result = new Label("", skin);
        result.setFontScale(1.55f);
        finalStats = new Label("", skin);
        TextButton back = new TextButton("Ana Menü", skin);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.menuClick();
                game.showMenu();
            }
        });
        overlay.add(new Image(skin.getDrawable("kid"), Scaling.fit)).size(48, 72).padBottom(6).row();
        overlay.add(result).center().padBottom(16).row();
        overlay.add(finalStats).left().padBottom(18).row();
        if(network == null)
        {
            TextButton retry = new TextButton("Tekrar Dene", skin);
            retry.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    game.menuClick();
                    game.startSingleplayer();
                }
            });
            overlay.add(retry).width(240).height(38).padBottom(8).row();
        }
        overlay.add(back).width(240).height(38).row();
        overlay.setVisible(false);

        Table upgradeCenter = new Table();
        upgradeCenter.setFillParent(true);
        stage.addActor(upgradeCenter);
        upgradePanel = new Table(skin);
        upgradePanel.setBackground("panel");
        upgradePanel.pad(18);
        upgradeCenter.add(upgradePanel);
        choiceTimer = new Label("", skin);
        dreaming = new Label("", skin);
        upgradePanel.add(dreaming).colspan(3).padBottom(4).row();
        upgradePanel.add(choiceTimer).colspan(3).padBottom(14).row();
        for(int index = 0; index < upgradeButtons.length; index++)
        {
            final int option = index;
            TextButton button = new TextButton("", skin);
            button.clearChildren();
            button.add(new Image(skin.getDrawable("moon"))).size(20).padTop(7).row();
            button.getLabel().setWrap(true);
            button.add(button.getLabel()).growX().pad(4, 6, 4, 6);
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if(button.isDisabled() || !gameSession.choosingUpgrade()) return;
                    if(network != null && !network.isConnected()) return;
                    if(visibleChoiceRound != gameSession.choiceRound()) return;
                    if(gameSession.offers[option].cost > gameSession.dreamDust) return;
                    playerInput.blockFireUntilReleased();
                    if(physicSystem != null) gameSession.choose(gameSession.offers[option]);
                    else if(!networkSync.hasPendingUpgrade()) networkSync.submitUpgrade(option);
                }
            });
            upgradeButtons[index] = button;
            upgradePanel.add(button).width(178).height(158).pad(4);
        }
        upgradePanel.setVisible(false);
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
        if(!gameSession.gameOver && (network == null || network.isConnected() && (host || networkSync.hasReceivedSnapshot())))
        {
            if(network == null && Gdx.input.isKeyJustPressed(Input.Keys.K)) switchPlayer();
            if(gameSession.choosingUpgrade())
            {
                logic.getComponent(InputComponent.class).clearActions();
                sense.getComponent(InputComponent.class).clearActions();
                playerInput.blockFireUntilReleased();
                if(physicSystem != null) gameSession.tickChoice(delta);
                animations.update(delta);
            }
            else
            {
                if(physicSystem != null) gameSession.updateTime(delta);
                engine.update(delta);
                if(physicSystem != null) gameSession.checkMilestones();
            }
        }
        else animations.update(delta);
        if(networkSync != null) networkSync.afterUpdate(delta);

        for(GameSession.DreamEvent event : gameSession.events())
        {
            if(event.id <= lastEventId) continue;
            renderSystem.onEvent(event);
            game.playEvent(event.type);
            lastEventId = event.id;
        }

        ScreenUtils.clear(0.058f, 0.052f, 0.11f, 1f);
        renderSystem.update(delta);
        drawHud(delta);
    }

    private void switchPlayer() {
        InputComponent previous = (gameSession.localPlayerId == 0 ? logic : sense).getComponent(InputComponent.class);
        previous.dir.setZero();
        previous.clearActions();
        gameSession.localPlayerId = 1 - gameSession.localPlayerId;
        updateControls();
    }

    private void updateControls() {
        boolean isLogic = gameSession.localPlayerId == 0;
        String roleControls = isLogic ? "Mantık  |  WASD Hareket  |  E İşaretliyi sil"
                                     : "Duygu  |  WASD Hareket  |  Fareyle nişan al, tıkla";
        controls.setText(roleControls + (network == null ? "  |  K Rol değiştir" : ""));
    }

    private void drawHud(float delta) {
        updateControls();
        int seconds = (int) gameSession.getElapsedTime();
        String time = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        stats.setText("Melatonin %" + gameSession.melatonin + "  |  Rüya Tozu " + gameSession.dreamDust
            + "  |  " + time + "  |  Silinen " + gameSession.destroyedBubbles);
        connection.setText(network == null ? "Test Modu" : network.isConnected() ? (host || networkSync.hasReceivedSnapshot() ? "Bağlandı" : "Eşitleniyor...")
                                                 : "Bağlantı kesildi");

        if(gameSession.gameOver || (network != null && !network.isConnected()))
        {
            overlay.setVisible(true);
            result.setText(gameSession.gameOver ? (gameSession.won ? "Sonunda Uyudu" : "Yine Uykusuz Bir Gece") : "Bağlantı Kesildi");
            finalStats.setText("Süre: " + time + "\nSilinen düşünce: " + gameSession.destroyedBubbles);
        }

        boolean choosing = gameSession.choosingUpgrade() && !overlay.isVisible();
        upgradePanel.setVisible(choosing);
        if(choosing)
        {
            visibleChoiceRound = gameSession.choiceRound();
            uiTime += delta;
            dreaming.setText(switch((int) (uiTime * 3f) % 3) {
                case 0 -> "z";
                case 1 -> "z z";
                default -> "z z Z";
            });
            boolean pendingUpgrade = physicSystem == null && networkSync.hasPendingUpgrade();
            choiceTimer.setText("Rüya Güçlendirmesi   |   " + (int) Math.ceil(gameSession.choiceSeconds) + " sn   |   "
                + (pendingUpgrade ? "Seçim onaylanıyor..." : "Güçlendirme seç"));
            for(int index = 0; index < upgradeButtons.length; index++)
            {
                Upgrade option = gameSession.offers[index];
                TextButton button = upgradeButtons[index];
                button.setText(option.title + "\n\n" + option.effect + "\n\n"
                    + (option.cost == 0 ? "Ücretsiz" : option.cost + " Rüya Tozu"));
                button.setDisabled(pendingUpgrade || option.cost > gameSession.dreamDust);
            }
        }

        stage.act(delta);
        stage.getViewport().apply();
        stage.draw();
    }

    private class SleepMeter extends Actor {
        private final Drawable track;
        private final Drawable fill;
        private final Drawable tick;

        SleepMeter(Skin skin) {
            track = skin.getDrawable("sleep-track");
            fill = skin.getDrawable("sleep-fill");
            tick = skin.getDrawable("sleep-tick");
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float x = getX();
            float y = getY();
            track.draw(batch, x, y, getWidth(), getHeight());
            fill.draw(batch, x, y, getWidth() * gameSession.melatonin / GameSession.MAX_SLEEP, getHeight());
            for(int threshold : GameSession.UPGRADE_THRESHOLDS)
                tick.draw(batch, x + getWidth() * threshold / GameSession.MAX_SLEEP - 1, y + 2, 2, getHeight() - 4);
        }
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
