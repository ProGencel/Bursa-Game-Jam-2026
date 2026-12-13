package com.kitswiki.overthink.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.kitswiki.overthink.Main;
import com.kitswiki.overthink.network.LanConnection;

import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;

public class MenuScreen extends ScreenAdapter {

    private final Main game;
    private final Skin skin;
    private final Stage stage = new Stage(new FitViewport(640, 480));
    private final Table panel;

    private LanConnection pending;
    private boolean hosting;
    private Label status;
    private TextButton connect;
    private TextField address;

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
        title("Overthink");
        button("Singleplayer / Test Mode", game::startSingleplayer);
        button("Host Game", this::showHost);
        button("Join Game", this::showJoin);
        button("Exit", Gdx.app::exit);
    }

    private void showHost() {
        hosting = true;
        title("Host Game");
        Label addresses = new Label("Local IPv4: " + localAddresses(), skin);
        addresses.setWrap(true);
        panel.add(addresses).left().row();
        panel.add(new Label("Port: " + LanConnection.PORT, skin)).left().row();
        addStatus("Waiting for the other player...");
        button("Cancel", this::showMainMenu);
        pending = LanConnection.host(LanConnection.PORT);
    }

    private void showJoin() {
        hosting = false;
        title("Join Game");
        panel.add(new Label("Host IPv4 address", skin)).left().row();
        address = new TextField("", skin);
        address.setMessageText("192.168.1.10");
        address.setMaxLength(15);
        address.setTextFieldFilter((field, character) -> character == '.' || character >= '0' && character <= '9');
        panel.add(address).height(36).row();
        connect = button("Connect", this::join);
        addStatus("");
        button("Back", this::showMainMenu);
        stage.setKeyboardFocus(address);
    }

    private void join() {
        if(pending != null) return;

        String ip = address.getText().trim();
        if(!isIpv4(ip))
        {
            status.setText("Enter the host's IPv4 address.");
            return;
        }

        status.setText("Connecting to " + ip + "...");
        connect.setDisabled(true);
        address.setDisabled(true);
        pending = LanConnection.join(ip, LanConnection.PORT);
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
            status.setText(error == null ? "The other player disconnected." : "Connection failed. " + error);
            pending = null;
            if(!hosting)
            {
                connect.setDisabled(false);
                address.setDisabled(false);
            }
        }

        ScreenUtils.clear(0.043f, 0.059f, 0.098f, 1f);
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

    private static boolean isIpv4(String ip) {
        String[] parts = ip.split("\\.", -1);
        if(parts.length != 4) return false;
        for(String part : parts)
        {
            if(!part.matches("[0-9]{1,3}") || Integer.parseInt(part) > 255) return false;
        }
        return true;
    }

    private static String localAddresses() {
        var addresses = new ArrayList<String>();
        try {
            for(var adapter : Collections.list(NetworkInterface.getNetworkInterfaces()))
            {
                if(!adapter.isUp() || adapter.isLoopback()) continue;
                for(var ip : Collections.list(adapter.getInetAddresses()))
                {
                    if(ip instanceof Inet4Address && !ip.isLinkLocalAddress()) addresses.add(ip.getHostAddress());
                }
            }
        } catch(SocketException e) {
            return "Unavailable";
        }
        return addresses.isEmpty() ? "No active LAN address" : String.join("\n", addresses);
    }
}
