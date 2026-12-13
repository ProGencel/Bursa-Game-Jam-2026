package com.kitswiki.overthink;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.kitswiki.overthink.network.LanConnection;
import com.kitswiki.overthink.screens.GameScreen;
import com.kitswiki.overthink.screens.MenuScreen;

public class Main extends Game {

    private AssetManager assetManager;
    private Skin skin;

    @Override
    public void create() {
        assetManager = new AssetManager();
        assetManager.setLoader(TiledMap.class, new TmxMapLoader(new InternalFileHandleResolver()));
        assetManager.load("tiled/world.tmx", TiledMap.class);
        assetManager.load("atlas/cooked/Bursa Game Jam 2026.atlas", TextureAtlas.class);
        assetManager.finishLoading();

        skin = createSkin();
        showMenu();
    }

    public void showMenu() {
        changeScreen(new MenuScreen(this, skin));
    }

    public void startSingleplayer() {
        changeScreen(new GameScreen(this, new GameSession(assetManager, false), skin, null, false));
    }

    public void startMatch(LanConnection network, boolean host) {
        changeScreen(new GameScreen(this, new GameSession(assetManager, host), skin, network, host));
    }

    private void changeScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if(previous != null) previous.dispose();
    }

    private Skin createSkin() {
        Skin result = new Skin();
        BitmapFont font = new BitmapFont();
        result.add("font", font);
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        Texture texture = new Texture(pixel);
        pixel.dispose();
        result.add("pixel", texture);
        TextureRegionDrawable white = new TextureRegionDrawable(new TextureRegion(texture));

        result.add("panel", white.tint(Color.valueOf("171c2aee")), Drawable.class);
        result.add("default", new Label.LabelStyle(font, Color.valueOf("eef2ff")));
        result.add("default", new TextButton.TextButtonStyle(white.tint(Color.valueOf("27344e")),
            white.tint(Color.valueOf("315477")), null, font));
        result.get(TextButton.TextButtonStyle.class).over = white.tint(Color.valueOf("35496a"));
        result.get(TextButton.TextButtonStyle.class).disabled = white.tint(Color.valueOf("202637"));

        var cursor = white.tint(Color.WHITE);
        cursor.setMinWidth(2f);
        var fieldBackground = white.tint(Color.valueOf("111622"));
        fieldBackground.setLeftWidth(8f);
        fieldBackground.setRightWidth(8f);
        result.add("default", new TextField.TextFieldStyle(font, Color.WHITE, cursor,
            white.tint(Color.valueOf("315477")), fieldBackground));

        return result;
    }

    @Override
    public void dispose() {
        Screen active = getScreen();
        setScreen(null);
        if(active != null) active.dispose();
        skin.dispose();
        assetManager.dispose();
    }
}
