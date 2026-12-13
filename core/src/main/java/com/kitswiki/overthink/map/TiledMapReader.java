package com.kitswiki.overthink.map;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.objects.*;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.objects.TiledMapTileMapObject;
import com.badlogic.gdx.math.Ellipse;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import static com.kitswiki.overthink.utils.Constants.UNIT_SCALE;

public class TiledMapReader {

    private final TiledMap map;
    private final MapLayers layers;
    private final float scale = UNIT_SCALE;

    public TiledMapReader(TiledMap map) {
        this.map = map;
        this.layers = map.getLayers();
    }

    public <T extends MapObject> Array<MapShape> findMapShapesByLayerAndType(String layer, Class<T> type)
    {
        Array<MapShape> mapShapes = new Array<>();
        MapLayer mapLayer = layers.get(layer);
        if(mapLayer == null) return mapShapes;
        for(MapObject m : mapLayer.getObjects().getByType(type))
        {
            mapShapes.add(toShape(m,0,0));
        }

        return mapShapes;
    }

    public Array<MapTileObject> findTileObjectsByLayer(String layer)
    {
        Array<MapTileObject> mapTileObjects = new Array<>();
        MapLayer mapLayer = layers.get(layer);
        for(TiledMapTileMapObject mapObject : mapLayer.getObjects().getByType(TiledMapTileMapObject.class))
        {
            mapTileObjects.add(toTileObject(mapObject));
        }
        return mapTileObjects;
    }

    public Vector2 findPointByName(String layer, String name)
    {
        MapLayer mapLayer = layers.get(layer);
        for(PointMapObject mapObject : mapLayer.getObjects().getByType(PointMapObject.class))
        {
            if(mapObject.getName().equals(name))
            {
                return mapObject.getPoint().cpy().scl(UNIT_SCALE);
            }
        }
        throw new IllegalArgumentException("There is no objects named -> " + name);
    }


    public static String getString(MapProperties p, String key, String def) {
        Object v = p.get(key);
        return v == null ? def : v.toString();
    }

    public static int getInt(MapProperties p, String key, int def) {
        Object v = p.get(key);
        if (v instanceof Number) return ((Number) v).intValue();
        if (v instanceof String) { try { return Integer.parseInt((String) v); } catch (NumberFormatException ignored) {} }
        return def;
    }

    public static float getFloat(MapProperties p, String key, float def) {
        Object v = p.get(key);
        if (v instanceof Number) return ((Number) v).floatValue();
        if (v instanceof String) { try { return Float.parseFloat((String) v); } catch (NumberFormatException ignored) {} }
        return def;
    }

    public static boolean getBool(MapProperties p, String key, boolean def) {
        Object v = p.get(key);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof String) return Boolean.parseBoolean((String) v);
        return def;
    }

    //Helper methods

    private MapTileObject toTileObject(TiledMapTileMapObject t) {
        TextureRegion r = t.getTile().getTextureRegion();

        Array<MapShape> shapes = new Array<>();
        for (MapObject local : t.getTile().getObjects()) {
            MapShape s = toShape(local, 0f, 0f);
            if (s == null) continue;

            MapProperties merged = new MapProperties();
            merged.putAll(t.getTile().getProperties());
            merged.putAll(t.getProperties());
            merged.putAll(local.getProperties());

            shapes.add(new MapShape(s.type, s.bounds, s.vertices, merged));
        }

        return new MapTileObject(t.getName(), r,
            t.getX() * scale, t.getY() * scale,
            r.getRegionWidth() * scale, r.getRegionHeight() * scale,
            t.getProperties(), t.getTile().getProperties(), shapes, t.getTile());
    }

    private MapShape toShape(MapObject obj, float offX, float offY) {
        MapProperties props = obj.getProperties();

        if (obj instanceof RectangleMapObject) {
            Rectangle r = ((RectangleMapObject) obj).getRectangle();
            return new MapShape(MapShape.Type.RECTANGLE, scaledRect(r.x + offX, r.y + offY, r.width, r.height), null, props);
        }
        if (obj instanceof EllipseMapObject) {
            Ellipse e = ((EllipseMapObject) obj).getEllipse();
            return new MapShape(MapShape.Type.ELLIPSE, scaledRect(e.x + offX, e.y + offY, e.width, e.height), null, props);
        }

        if (obj instanceof PolylineMapObject) {
            float[] vertices = ((PolylineMapObject) obj).getPolyline().getTransformedVertices().clone();
            for(int i = 0; i < vertices.length; i += 2)
            {
                vertices[i] = (vertices[i] + offX) * scale;
                vertices[i + 1] = (vertices[i + 1] + offY) * scale;
            }
            return new MapShape(MapShape.Type.POLYLINE, null, vertices, props);
        }

        return null;
    }

    private Rectangle scaledRect(float x, float y, float w, float h) {
        return new Rectangle(x * scale, y * scale, w * scale, h * scale);
    }

    public static class MapShape
    {
        public enum Type { RECTANGLE, ELLIPSE, POLYGON, POLYLINE }

        public final Type type;
        public final Rectangle bounds;
        public final float[] vertices;
        public final MapProperties properties;

        MapShape(Type type, Rectangle bounds, float[] vertices, MapProperties properties) {
            this.type = type;
            this.bounds = bounds;
            this.vertices = vertices;
            this.properties = properties;
        }

        public boolean has(String key) { return properties.containsKey(key); }
        public String getString(String key, String def) { return TiledMapReader.getString(properties, key, def); }
        public int getInt(String key, int def)          { return TiledMapReader.getInt(properties, key, def); }
        public float getFloat(String key, float def)    { return TiledMapReader.getFloat(properties, key, def); }
        public boolean getBool(String key, boolean def) { return TiledMapReader.getBool(properties, key, def); }
    }

    public static class MapTileObject {
        public final String name;
        public final TextureRegion region;
        public final float x, y;
        public final float width, height;
        public final MapProperties properties;
        public final MapProperties tileProperties;
        public final Array<MapShape> shapes;
        public final TiledMapTile tile;

        MapTileObject(String name, TextureRegion region, float x, float y, float w, float h,
                      MapProperties objProps, MapProperties tileProps, Array<MapShape> shapes, TiledMapTile tile) {
            this.name = name;
            this.region = region; this.x = x; this.y = y;
            this.width = w; this.height = h;
            this.properties = objProps;
            this.tileProperties = tileProps;
            this.shapes = shapes;
            this.tile = tile;
        }

        public boolean has(String key) { return properties.containsKey(key); }
        public String getString(String key, String def) { return TiledMapReader.getString(properties, key, def); }
        public int getInt(String key, int def)          { return TiledMapReader.getInt(properties, key, def); }
        public float getFloat(String key, float def)    { return TiledMapReader.getFloat(properties, key, def); }
        public boolean getBool(String key, boolean def) { return TiledMapReader.getBool(properties, key, def); }

        public boolean tileHas(String key) { return tileProperties.containsKey(key); }
        public String getTileString(String key, String def) { return TiledMapReader.getString(tileProperties, key, def); }
        public int getTileInt(String key, int def)          { return TiledMapReader.getInt(tileProperties, key, def); }
        public float getTileFloat(String key, float def)    { return TiledMapReader.getFloat(tileProperties, key, def); }
        public boolean getTileBool(String key, boolean def) { return TiledMapReader.getBool(tileProperties, key, def); }
    }
}
