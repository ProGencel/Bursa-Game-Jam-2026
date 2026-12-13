package com.kitswiki.overthink.components;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;

public class BubbleComponent implements Component, Pool.Poolable {

    public final Vector2 dir = new Vector2();
    public static final String[] THOUGHTS = {
        "Neden cevap vermedi?", "Ya başaramazsam?", "Saçma bir şey mi söyledim?",
        "Yarın ne olacak?", "Herkes beni yargılıyor.", "Daha iyisini yapabilirdim.",
        "Gördü ama yazmadı.", "Ya yeterli değilsem?"
    };

    public static final String[] SYMBOLS = {"?!#", "@*?", "#&!", "!%?", "?&*", "%#@", "*@!", "!?&"};

    public boolean marked;
    public int thoughtId;
    public int movementType;
    public float age;

    @Override
    public void reset() {
        dir.setZero();
        marked = false;
        thoughtId = 0;
        movementType = 0;
        age = 0f;
    }

}
