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
import com.kitswiki.overthink.enums.PlayerType;
import com.kitswiki.overthink.map.TiledMapReader;

public class EntityFactory {

    private final Engine engine;
    private final TiledMapReader mapReader;
    private final TextureAtlas atlas;
    private final World world;

    private int nextNetworkId = 1;

    public EntityFactory(Engine engine, GameSession gameSession, TiledMapReader mapReader, World world) {
        this.engine = engine;
        this.mapReader = mapReader;
        this.atlas = gameSession.getAssetManager().get("atlas/cooked/Bursa Game Jam 2026.atlas");
        this.world = world;
    }

    public Entity createLogic()
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(mapReader.findPointByName("Points","logic_spawn_point"));

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion("logic");

        PlayerComponent p = engine.createComponent(PlayerComponent.class);
        p.playerId = 0;
        p.playerType = PlayerType.LOGIC;
        p.facingLeft = false;

        e.add(t);
        e.add(tex);
        e.add(new AnimationComponent("logic"));
        e.add(new InputComponent());
        e.add(new LogicComponent());
        e.add(new ContactComponent());
        addPlayerBody(e, t.position);
        e.add(p);
        engine.addEntity(e);

        return e;
    }

    public Entity createSense()
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(mapReader.findPointByName("Points","sense_spawn_point"));

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion("sense");

        PlayerComponent p = engine.createComponent(PlayerComponent.class);
        p.playerId = 1;
        p.playerType = PlayerType.SENSE;
        p.facingLeft = false;

        SenseComponent s = engine.createComponent(SenseComponent.class);

        e.add(t);
        e.add(tex);
        e.add(new AnimationComponent("sense"));
        e.add(new InputComponent());
        e.add(new LogicComponent());
        e.add(new ContactComponent());
        addPlayerBody(e, t.position);
        e.add(p);
        e.add(s);
        engine.addEntity(e);

        return e;
    }

    private void addPlayerBody(Entity entity, Vector2 position)
    {
        if(world == null) return;
        BodyComponent body = engine.createComponent(BodyComponent.class);
        body.body = handleBodyForDynamicCircle(position,0.1f,0.8f,true);
        body.speed = 4.2f;
        body.body.setUserData(entity);
        entity.add(body);
    }

    public Entity createKid(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(mapObject.x + mapObject.width / 2f, mapObject.y + mapObject.height / 2f);

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = mapObject.region;

        e.add(t);
        e.add(tex);
        if(world != null)
        {
            BodyComponent b = engine.createComponent(BodyComponent.class);
            b.body = handleBodyForStaticRect(mapObject);
            b.body.setUserData(e);
            e.add(b);
            e.add(engine.createComponent(ContactComponent.class));
        }

        engine.addEntity(e);

        return e;
    }

    public Entity createBullet(Vector2 position, Vector2 dir)
    {
        Entity e = engine.createEntity();

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion("bullet");

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(position);

        BulletComponent bull = engine.createComponent(BulletComponent.class);
        bull.dir.set(dir);

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position, 0.15f, 0.8f);
        b.body.setLinearVelocity(bull.dir.x * bull.speed, bull.dir.y * bull.speed);
        b.body.getFixtureList().first().setSensor(true);
        b.body.setUserData(e);

        e.add(tex);
        e.add(t);
        e.add(bull);
        e.add(b);
        e.add(engine.createComponent(ContactComponent.class));
        e.add(createNetworkComponent());

        engine.addEntity(e);

        return e;
    }

    public Entity createBubble()
    {
        Entity e = engine.createEntity();

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion("bubble");

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(getRandomPositionForBubbles());

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,0.2f,0.8f);
        b.body.setUserData(e);

        InteractableComponent i = engine.createComponent(InteractableComponent.class);
        i.interactType = InteractType.DESTROY;

        BubbleComponent bubb = engine.createComponent(BubbleComponent.class);

        e.add(tex);
        e.add(t);
        e.add(b);
        e.add(i);
        e.add(bubb);
        e.add(createNetworkComponent());

        engine.addEntity(e);

        return e;
    }

    public Entity createNetworkReplica(int id, boolean bullet, float x, float y)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(x, y);

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = atlas.findRegion(bullet ? "bullet" : "bubble");

        NetworkComponent n = engine.createComponent(NetworkComponent.class);
        n.id = id;

        e.add(t);
        e.add(tex);
        e.add(n);

        if(bullet)
        {
            e.add(engine.createComponent(BulletComponent.class));
        }
        else
        {
            e.add(engine.createComponent(BubbleComponent.class));
        }

        engine.addEntity(e);

        return e;
    }

    private NetworkComponent createNetworkComponent()
    {
        NetworkComponent n = engine.createComponent(NetworkComponent.class);
        n.id = nextNetworkId++;
        return n;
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
            sensorShape.setPosition(new Vector2(0,-offsetY));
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

        float width = mapTileObject.width;
        float height = mapTileObject.height;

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
