package com.kitswiki.overthink.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.enums.InteractType;
import com.kitswiki.overthink.map.TiledMapReader;

public class EntityFactory {

    private final Engine engine;
    private final TiledMapReader mapReader;
    private final TextureAtlas atlas;
    private final World world;


    public EntityFactory(Engine engine, GameSession gameSession, TiledMapReader mapReader, World world) {
        this.engine = engine;
        this.mapReader = mapReader;
        this.atlas = gameSession.getAssetManager().get("atlas/cooked/Bursa Game Jam 2026.atlas");
        this.world = world;
    }

    public Entity createPlayer()
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position = mapReader.findPointByName("Points","player_spawn_point");

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion("elif");

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,0.1f,0.8f,true);
        b.speed = 4.2f;
        b.body.setUserData(e);

        e.add(t);
        e.add(tex);
        e.add(new InputComponent());
        e.add(new PlayerComponent());
        e.add(new ContactComponent());
        e.add(b);
        engine.addEntity(e);

        return e;
    }

    public Entity createBubble()
    {
        Entity e = engine.createEntity();

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        switch (MathUtils.random(4))
        {
            case 0 -> tex.region = atlas.findRegion("memoli");
            case 1 -> tex.region = atlas.findRegion("yigit");
            case 2 -> tex.region = atlas.findRegion("yusuf");
            case 3 -> tex.region = atlas.findRegion("abdu");
            case 4 -> tex.region = atlas.findRegion("beratalihan");
        }

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position = getRandomPositionForBubbles();

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,0.2f,0.8f);
        b.body.setUserData(e);

        InteractableComponent i = engine.createComponent(InteractableComponent.class);
        i.interactType = InteractType.DESTROY;

        BubbleComponent bubb = engine.createComponent(BubbleComponent.class);
        bubb.type = MathUtils.random(9);
//        bubb.type = 6;

        e.add(tex);
        e.add(t);
        e.add(b);
        e.add(i);
        e.add(bubb);

        engine.addEntity(e);

        return e;
    }

    public Entity createSleepy(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.x = mapObject.x;
        t.position.y = mapObject.y;

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = mapObject.region;

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForStaticRect(mapObject);
        b.body.setUserData(e);

        InteractableComponent i = engine.createComponent(InteractableComponent.class);
        i.interactType = InteractType.GAME_OVER;


        e.add(t);
        e.add(tex);
        e.add(b);
        e.add(engine.createComponent(ContactComponent.class));
        e.add(engine.createComponent(SleepyComponent.class));

        engine.addEntity(e);

        return e;
    }

    private Vector2 getRandomPositionForBubbles()
    {
        Array<TiledMapReader.MapShape> recs = mapReader.findMapShapesByLayerAndType("BubbleSpawnPoints", RectangleMapObject.class);
        TiledMapReader.MapShape mapShape = recs.random();
        Rectangle r = mapShape.bounds;

        return new Vector2(MathUtils.random(r.x, r.x + r.width),MathUtils.random(r.y, r.y + r.height));
    }

    private Body handleBodyForDynamicCircle(Vector2 position,float rad,float offsetY,boolean isSensor)
    {
        Body body;

        BodyDef bdef = new BodyDef();
        bdef.type = BodyDef.BodyType.DynamicBody;
        bdef.position.set(position);
        bdef.fixedRotation = true;
        body = world.createBody(bdef);
        CircleShape shape = new CircleShape();
        shape.setRadius(rad);
        shape.setPosition(new Vector2(0,-offsetY));
        body.createFixture(shape,1);
        shape.dispose();

        if(isSensor)
        {
            CircleShape sensorShape = new CircleShape();
            sensorShape.setRadius(1f);
            FixtureDef fdef = new FixtureDef();
            fdef.isSensor = true;
            fdef.shape = sensorShape;
            body.createFixture(fdef);
            sensorShape.dispose();
        }

        return body;
    }

    private Body handleBodyForDynamicCircle(Vector2 position,float rad,float offsetY)
    {
        Body body;

        BodyDef bdef = new BodyDef();
        bdef.type = BodyDef.BodyType.DynamicBody;
        bdef.position.set(position);
        bdef.fixedRotation = true;
        body = world.createBody(bdef);
        CircleShape shape = new CircleShape();
        shape.setRadius(rad);
        shape.setPosition(new Vector2(0,-offsetY));
        body.createFixture(shape,1);
        shape.dispose();

        return body;
    }

    private Body handleBodyForStaticRect(TiledMapReader.MapTileObject mapTileObject)
    {
        Array<TiledMapReader.MapShape> shapes = mapTileObject.shapes;

        float width = 1f;  // mapTileObject.width;
        float height = 2f; // mapTileObject.height; todo duzelt

        float halfW = width / 2f;
        float halfH = height / 2f;

        float scaleX = width / mapTileObject.width;
        float scaleY = height / mapTileObject.height;

        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.StaticBody;
        bodyDef.position.set(mapTileObject.x + halfW, mapTileObject.y + halfH);
        bodyDef.fixedRotation = true;

        Body b = world.createBody(bodyDef);

        for(TiledMapReader.MapShape m : shapes)
        {
            Rectangle r = new Rectangle(
                m.bounds.x * scaleX,
                m.bounds.y * scaleY,
                m.bounds.width * scaleX,
                m.bounds.height * scaleY);

            PolygonShape shape = new PolygonShape();
            Vector2 center = new Vector2(
                r.x + r.width / 2f - halfW,
                r.y + r.height / 2f - halfH);
            shape.setAsBox(r.width / 2f, r.height / 2f,center,0f);
            b.createFixture(shape, 1f);
            shape.dispose();
        }

        return b;
    }
}
