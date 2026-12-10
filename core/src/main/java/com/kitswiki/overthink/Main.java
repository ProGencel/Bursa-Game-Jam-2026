package com.kitswiki.overthink;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.kitswiki.overthink.screens.GameScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game {


    private AssetManager assetManager;

    @Override
    public void create() {
        GameSession gameSession = new GameSession();
        assetManager = gameSession.getAssetManager();
        loadAssets();

        setScreen(new GameScreen(gameSession));
    }

    private void loadAssets()
    {
        assetManager.setLoader(TiledMap.class, new TmxMapLoader(new InternalFileHandleResolver()));
        assetManager.load("tiled/world.tmx", TiledMap.class);
        assetManager.load("atlas/cooked/Bursa Game Jam 2026.atlas", TextureAtlas.class);
        assetManager.finishLoading();
    }
}
