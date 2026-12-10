package com.kitswiki.overthink.map;

import com.badlogic.ashley.core.Entity;
import com.kitswiki.overthink.factories.EntityFactory;

public class ObjectCreator {

    private final TiledMapReader mapReader;
    private final EntityFactory factory;

    public ObjectCreator(TiledMapReader mapReader, EntityFactory factory) {
        this.mapReader = mapReader;
        this.factory = factory;
    }

    public Entity createSleepy()
    {
        Entity e = new Entity();
        for(TiledMapReader.MapTileObject m : mapReader.findTileObjectsByLayer("StaticObjects"))
        {
            String type = m.getString("type","");
            switch (type)
            {
                case "sleepy" -> e = factory.createSleepy(m);
            }
        }
        return e;
    }
}
