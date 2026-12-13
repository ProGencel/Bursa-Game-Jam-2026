package com.kitswiki.overthink.factories;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.objects.PolylineMapObject;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.kitswiki.overthink.GameSession;
import com.kitswiki.overthink.Upgrade;
import com.kitswiki.overthink.components.*;
import com.kitswiki.overthink.enums.InteractType;
import com.kitswiki.overthink.enums.PlayerType;
import com.kitswiki.overthink.map.TiledMapReader;

import static com.kitswiki.overthink.utils.Constants.UNIT_SCALE;

public class EntityFactory {

    private static final short PLAYER_COLLISION = 0x0002;

    private final Engine engine;
    private final TiledMapReader mapReader;
    private final TextureAtlas atlas;
    private final World world;
    private final TextureRegion kidRegion;
    private final TextureRegion bubbleRegion;
    private final TextureRegion bulletRegion;
    private final GameSession session;
    private final Array<TiledMapReader.MapShape> spawnAreas;

    private int nextNetworkId = 1;

    public EntityFactory(Engine engine, GameSession gameSession, TiledMapReader mapReader, World world) {
        this.engine = engine;
        this.mapReader = mapReader;
        this.atlas = gameSession.getAssetManager().get("atlas/cooked/Bursa Game Jam 2026.atlas");
        this.world = world;
        kidRegion = atlas.findRegion("kid");
        bubbleRegion = new TextureRegion(gameSession.getAssetManager().get("dream/thought.png", Texture.class));
        bulletRegion = atlas.findRegion("bullet");
        this.session = gameSession;
        this.spawnAreas = mapReader.findMapShapesByLayerAndType("BubbleSpawnPoints", RectangleMapObject.class);
    }

    public void createMapCollisions() {
        if(world == null) return;

        PolygonShape box = new PolygonShape();
        try {
            FixtureDef fixture = new FixtureDef();
            fixture.shape = box;
            fixture.filter.maskBits = PLAYER_COLLISION;
            for(var hitbox : mapReader.findMapShapesByLayerAndType("collisions", RectangleMapObject.class))
            {
                Rectangle bounds = hitbox.bounds;
                if(bounds.width <= 0f || bounds.height <= 0f) continue;

                float halfWidth = bounds.width / 2f;
                float halfHeight = bounds.height / 2f;
                BodyDef body = new BodyDef();
                body.type = BodyDef.BodyType.StaticBody;
                // Tiled rotates rectangles clockwise around their top-left corner.
                body.position.set(bounds.x, bounds.y + bounds.height);
                body.angle = -hitbox.getFloat("rotation", 0f) * MathUtils.degreesToRadians;
                box.setAsBox(halfWidth, halfHeight, new Vector2(halfWidth, -halfHeight), 0f);
                world.createBody(body).createFixture(fixture);
            }
        } finally {
            box.dispose();
        }

        // Separate two-sided edges keep the line open and block players from either side.
        EdgeShape edge = new EdgeShape();
        try {
            FixtureDef fixture = new FixtureDef();
            fixture.shape = edge;
            fixture.filter.maskBits = PLAYER_COLLISION;
            for(var hitbox : mapReader.findMapShapesByLayerAndType("collisions", PolylineMapObject.class))
            {
                Body body = null;
                float[] points = hitbox.vertices;
                for(int i = 2; i < points.length; i += 2)
                {
                    if(Vector2.dst2(points[i - 2], points[i - 1], points[i], points[i + 1]) < 0.000025f) continue;
                    if(body == null) body = world.createBody(new BodyDef());
                    edge.set(points[i - 2], points[i - 1], points[i], points[i + 1]);
                    body.createFixture(fixture);
                }
            }
        } finally {
            edge.dispose();
        }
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
        e.add(p);
        e.add(s);
        addPlayerBody(e, t.position);
        engine.addEntity(e);

        return e;
    }

    private void addPlayerBody(Entity entity, Vector2 position)
    {
        if(world == null) return;
        BodyComponent body = engine.createComponent(BodyComponent.class);
        body.body = handleBodyForDynamicCircle(position,0.1f,0.8f,true);
        Fixture feet = body.body.getFixtureList().first();
        Filter playerFilter = feet.getFilterData();
        playerFilter.categoryBits = PLAYER_COLLISION;
        feet.setFilterData(playerFilter);
        body.body.setUserData(entity);
        entity.add(body);
    }

    public Entity createKid(TiledMapReader.MapTileObject mapObject)
    {
        Entity e = engine.createEntity();

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(mapObject.x + mapObject.width / 2f, mapObject.y + mapObject.height / 2f);

        TextureComponent tex = engine.createComponent(TextureComponent.class);
        tex.region = kidRegion;

        e.add(t);
        e.add(tex);
        e.add(new KidComponent());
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
        tex.region = bulletRegion;

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(position);

        BulletComponent bull = engine.createComponent(BulletComponent.class);
        bull.angle = dir.angleDeg();
        bull.scale = 1f + Upgrade.HEAVY_THOUGHTS.amount * session.count(Upgrade.HEAVY_THOUGHTS);
        bull.remainingHits = 1 + (int) Upgrade.DREAM_PIERCE.amount * session.count(Upgrade.DREAM_PIERCE);
        float speed = GameSession.BULLET_SPEED * (1f + Upgrade.WIDE_AWAKE.amount * session.count(Upgrade.WIDE_AWAKE));

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position, GameSession.BULLET_RADIUS * bull.scale, 0.8f);
        b.body.setLinearVelocity(dir.x * speed, dir.y * speed);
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
        tex.region = bubbleRegion;

        TransformComponent t = engine.createComponent(TransformComponent.class);
        t.position.set(getRandomPositionForBubbles());

        BodyComponent b = engine.createComponent(BodyComponent.class);
        b.body = handleBodyForDynamicCircle(t.position,0.2f,0.8f);
        b.body.setUserData(e);

        InteractableComponent i = engine.createComponent(InteractableComponent.class);
        i.interactType = InteractType.DESTROY;

        BubbleComponent bubb = engine.createComponent(BubbleComponent.class);
        bubb.thoughtId = MathUtils.random(BubbleComponent.THOUGHTS.length - 1);
        if(MathUtils.random() < session.difficulty() * 0.75f) bubb.movementType = MathUtils.random(1, 3);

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
        tex.region = bullet ? bulletRegion : bubbleRegion;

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
        TiledMapReader.MapShape mapShape = spawnAreas.random();
        Rectangle r = mapShape.bounds;

        return new Vector2(MathUtils.clamp(MathUtils.random(r.x, r.x + r.width), 0.6f, 35.4f),
                           MathUtils.clamp(MathUtils.random(r.y, r.y + r.height), 1.25f, 19f));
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

        // Match the drawn child for player collisions. Bubbles retain the Tiled contact area.
        PolygonShape playerBoundary = new PolygonShape();
        playerBoundary.setAsBox(kidRegion.getRegionWidth() * UNIT_SCALE / 2f,
                                kidRegion.getRegionHeight() * UNIT_SCALE / 2f);
        FixtureDef boundary = new FixtureDef();
        boundary.shape = playerBoundary;
        boundary.filter.maskBits = PLAYER_COLLISION;
        b.createFixture(boundary);
        playerBoundary.dispose();

        return b;
    }
}
