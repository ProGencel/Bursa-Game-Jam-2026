package com.kitswiki.overthink;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.kitswiki.overthink.network.LanConnection;
import com.kitswiki.overthink.screens.GameScreen;
import com.kitswiki.overthink.screens.MenuScreen;
import com.kitswiki.overthink.utils.PcmWavFile;
import com.kitswiki.overthink.utils.TurkishFont;

public class Main extends Game {

    private AssetManager assetManager;
    private Skin skin;
    private Music menuMusic;
    private Music gameMusic;
    private Music activeMusic;
    private Sound winSound;
    private Preferences audioSettings;
    private float musicVolume;
    private float effectsVolume;

    @Override
    public void create() {
        assetManager = new AssetManager();
        assetManager.setLoader(TiledMap.class, new TmxMapLoader(new InternalFileHandleResolver()));
        assetManager.load("tiled/world.tmx", TiledMap.class);
        assetManager.load("atlas/cooked/Bursa Game Jam 2026.atlas", TextureAtlas.class);
        assetManager.load("dream/moon.png", Texture.class);
        assetManager.load("dream/thought.png", Texture.class);
        assetManager.load("dream/thought_solved.png", Texture.class);
        for(GameSession.EventType event : GameSession.EventType.values())
            if(event != GameSession.EventType.WIN) assetManager.load(soundPath(event), Sound.class);
        assetManager.load("audio/bip.wav", Sound.class);
        assetManager.finishLoading();

        audioSettings = Gdx.app.getPreferences("Overthink");
        setAudioVolumes(audioSettings.getFloat("music", 0.55f), audioSettings.getFloat("effects", 0.75f));
        menuMusic = loadMusic("audio/overthinkfade(menu).wav");
        gameMusic = loadMusic("audio/larpmaster(in-game).wav");
        winSound = Gdx.audio.newSound(new PcmWavFile(Gdx.files.internal("audio/yawn.wav")));

        skin = createSkin();
        showMenu();
    }

    private static String soundPath(GameSession.EventType event) {
        return switch(event) {
            case SHOT -> "audio/fire.wav";
            case SOLVE -> "dream/audio/solve.wav";
            case POP -> "audio/enemy death.wav";
            case HIT -> "dream/audio/hit.wav";
            case UPGRADE -> "audio/upgrade.wav";
            case WIN -> "audio/yawn.wav";
            case LOSS -> "dream/audio/loss.wav";
        };
    }

    private Music loadMusic(String path) {
        Music music = Gdx.audio.newMusic(new PcmWavFile(Gdx.files.internal(path)));
        music.setLooping(true);
        return music;
    }

    private void playMusic(Music music) {
        if(music == activeMusic) return;
        if(activeMusic != null) activeMusic.stop();
        activeMusic = music;
        music.setVolume(musicVolume);
        music.play();
    }

    public float getMusicVolume() { return musicVolume; }

    public float getEffectsVolume() { return effectsVolume; }

    public void setAudioVolumes(float music, float effects) {
        musicVolume = MathUtils.clamp(music, 0f, 1f);
        effectsVolume = MathUtils.clamp(effects, 0f, 1f);
        if(activeMusic != null) activeMusic.setVolume(musicVolume);
    }

    public void saveAudioSettings() {
        audioSettings.putFloat("music", musicVolume).putFloat("effects", effectsVolume).flush();
    }

    public void menuClick() {
        if(effectsVolume > 0f) assetManager.get("audio/bip.wav", Sound.class).play(0.5f * effectsVolume);
    }

    public void playEvent(GameSession.EventType type) {
        if(effectsVolume <= 0f) return;
        Sound sound = type == GameSession.EventType.WIN ? winSound : assetManager.get(soundPath(type), Sound.class);
        sound.play((type == GameSession.EventType.SHOT ? 0.35f : 0.65f) * effectsVolume);
    }

    public void showMenu() {
        changeScreen(new MenuScreen(this, skin));
        playMusic(menuMusic);
    }

    public void startSingleplayer() {
        changeScreen(new GameScreen(this, new GameSession(assetManager, false), skin, null, false));
        playMusic(gameMusic);
    }

    public void startMatch(LanConnection network, boolean host) {
        changeScreen(new GameScreen(this, new GameSession(assetManager, host), skin, network, host));
        playMusic(gameMusic);
    }

    private void changeScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if(previous != null) previous.dispose();
    }

    private Skin createSkin() {
        Skin result = new Skin();
        BitmapFont font = TurkishFont.create();
        result.add("font", font);
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        Texture texture = new Texture(pixel);
        pixel.dispose();
        result.add("pixel", texture);
        TextureRegionDrawable white = new TextureRegionDrawable(new TextureRegion(texture));

        result.add("panel", white.tint(Color.valueOf("201d39f5")), Drawable.class);
        result.add("moon", new TextureRegionDrawable(new TextureRegion(assetManager.get("dream/moon.png", Texture.class))), Drawable.class);
        result.add("kid", new TextureRegionDrawable(assetManager.get("atlas/cooked/Bursa Game Jam 2026.atlas", TextureAtlas.class).findRegion("kid")), Drawable.class);
        result.add("sleep-track", white.tint(Color.valueOf("343253")), Drawable.class);
        result.add("sleep-fill", white.tint(Color.valueOf("8ee0cb")), Drawable.class);
        result.add("sleep-tick", white.tint(Color.valueOf("f1cf8a")), Drawable.class);
        result.add("default", new Label.LabelStyle(font, Color.valueOf("eef2ff")));
        result.add("default", new TextButton.TextButtonStyle(white.tint(Color.valueOf("34305c")),
            white.tint(Color.valueOf("5a487a")), null, font));
        result.get(TextButton.TextButtonStyle.class).over = white.tint(Color.valueOf("49406d"));
        result.get(TextButton.TextButtonStyle.class).disabled = white.tint(Color.valueOf("202637"));

        var sliderTrack = white.tint(Color.valueOf("343253"));
        sliderTrack.setMinHeight(5);
        var sliderKnob = white.tint(Color.valueOf("8ee0cb"));
        sliderKnob.setMinWidth(16);
        sliderKnob.setMinHeight(22);
        result.add("default-horizontal", new Slider.SliderStyle(sliderTrack, sliderKnob));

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
        saveAudioSettings();
        winSound.dispose();
        menuMusic.dispose();
        gameMusic.dispose();
        skin.dispose();
        assetManager.dispose();
    }
}
