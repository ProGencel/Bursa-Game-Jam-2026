package com.kitswiki.overthink.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.kitswiki.overthink.Main;
import com.kitswiki.overthink.network.LanConnection;

import java.util.Locale;

public class MenuScreen extends ScreenAdapter {

    private final Main game;
    private final Skin skin;
    private final Stage stage = new Stage(new FitViewport(640, 480));
    private final Table panel;

    private LanConnection pending;
    private boolean hosting;
    private Label status;
    private TextButton connect;
    private TextField codeField;

    public MenuScreen(Main game, Skin skin) {
        this.game = game;
        this.skin = skin;
        panel = new Table(skin);
        panel.setBackground("panel");
        panel.pad(26);
        panel.defaults().width(330).padBottom(10);
        Table root = new Table();
        root.setFillParent(true);
        root.add(panel);
        stage.addActor(root);
        showMainMenu();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void hide() {
        if(Gdx.input.getInputProcessor() == stage) Gdx.input.setInputProcessor(null);
    }

    private void title(String heading) {
        panel.clearChildren();
        stage.unfocusAll();
        Label title = new Label(heading, skin);
        title.setFontScale(2f);
        panel.add(title).left().padBottom(18).row();
    }

    private void showMainMenu() {
        if(pending != null) pending.close();
        pending = null;
        title("OVERTHINK");
        panel.add(new Image(skin.getDrawable("kid"), Scaling.fit)).width(42).height(62).row();
        Label intro = new Label("Çocuğu uyanık tutan düşünceleri sil.\nDuygu işaretler, Mantık siler.", skin);
        intro.setAlignment(com.badlogic.gdx.utils.Align.center);
        panel.add(intro).padBottom(15).row();
        button("Oda Kur", this::showHost);
        button("Odaya Katıl", this::showJoin);
        //button("Tek Kişilik Test", game::startSingleplayer);
        button("Ayarlar", this::showSettings);
        button("Çıkış", Gdx.app::exit);
    }

    private void showHost() {
        hosting = true;
        title("Oda Kur");
        pending = LanConnection.host(LanConnection.PORT);
        panel.add(new Label("Oda kodu", skin)).left().row();
        Label code = new Label(pending.getRoomCode(), skin);
        code.setFontScale(1.7f);
        panel.add(code).left().row();
        addStatus("Aynı ağdaki oyuncu bekleniyor...");
        button("İptal", this::showMainMenu);
    }

    private void showJoin() {
        hosting = false;
        title("Odaya Katıl");
        panel.add(new Label("6 karakterli oda kodu", skin)).left().row();
        codeField = new TextField("", skin);
        codeField.setMaxLength(6);
        codeField.setTextFieldFilter((field, character) -> character >= 'A' && character <= 'Z'
            || character >= 'a' && character <= 'z' || character >= '2' && character <= '9');
        codeField.setTextFieldListener((field, character) -> {
            if(character == '\r' || character == '\n') join();
        });
        panel.add(codeField).height(36).row();
        connect = button("Bağlan", this::join);
        addStatus("");
        button("Geri", this::showMainMenu);
        stage.setKeyboardFocus(codeField);
    }

    private void join() {
        if(pending != null) return;

        String code = codeField.getText().toUpperCase(Locale.ROOT);
        if(!LanConnection.isRoomCode(code))
        {
            status.setText("Geçerli bir oda kodu gir.");
            return;
        }

        status.setText("Oda aranıyor...");
        connect.setDisabled(true);
        codeField.setDisabled(true);
        pending = LanConnection.join(code, LanConnection.PORT);
    }

    private void showSettings() {
        title("Ses Ayarları");
        var music = new Slider(0, 100, 1, false, skin);
        var effects = new Slider(0, 100, 1, false, skin);
        music.setValue(Math.round(game.getMusicVolume() * 100f));
        effects.setValue(Math.round(game.getEffectsVolume() * 100f));
        Label musicLabel = addVolumeSlider("Müzik", music);
        Label effectsLabel = addVolumeSlider("Ses efektleri", effects);
        ChangeListener adjust = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.setAudioVolumes(music.getValue() / 100f, effects.getValue() / 100f);
                musicLabel.setText(volumeText("Müzik", music));
                effectsLabel.setText(volumeText("Ses efektleri", effects));
            }
        };
        music.addListener(adjust);
        effects.addListener(adjust);
        button("Kaydet ve Dön", () -> {
            game.saveAudioSettings();
            showMainMenu();
        });
    }

    private Label addVolumeSlider(String name, Slider slider) {
        var label = new Label(volumeText(name, slider), skin);
        panel.add(label).left().row();
        panel.add(slider).height(24).row();
        return label;
    }

    private String volumeText(String name, Slider slider) {
        return name + "  %" + (int) slider.getValue();
    }

    private void addStatus(String message) {
        status = new Label(message, skin);
        status.setWrap(true);
        panel.add(status).left().minHeight(36).row();
    }

    private TextButton button(String caption, Runnable action) {
        TextButton button = new TextButton(caption, skin);
        panel.add(button).height(38).row();
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                game.menuClick();
                action.run();
            }
        });
        return button;
    }

    @Override
    public void render(float delta) {
        if(pending != null && pending.isConnected())
        {
            LanConnection connected = pending;
            pending = null;
            game.startMatch(connected, hosting);
            return;
        }

        if(pending != null && pending.isClosed())
        {
            String error = pending.getError();
            status.setText(error == null ? "Bağlantı kesildi." : error);
            pending = null;
            if(!hosting)
            {
                connect.setDisabled(false);
                codeField.setDisabled(false);
            }
        }

        ScreenUtils.clear(0.058f, 0.052f, 0.11f, 1f);
        stage.act(delta);
        stage.getViewport().apply();
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        if(pending != null) pending.close();
        stage.dispose();
    }
}
