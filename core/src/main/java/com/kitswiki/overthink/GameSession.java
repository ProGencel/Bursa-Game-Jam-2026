package com.kitswiki.overthink;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayDeque;
import java.util.Arrays;

public class GameSession {

    public static final int MAX_SLEEP = 100;
    public static final int SLEEP_PER_KILL = 2;
    public static final int SLEEP_LOSS = 8;
    public static final int DUST_PER_KILL = 1;
    public static final float START_SPAWN_INTERVAL = 8.6f;
    public static final float MIN_SPAWN_INTERVAL = 5.2f;
    public static final float DIFFICULTY_RAMP = 360f;
    public static final float START_BUBBLE_SPEED = 0.85f;
    public static final float MAX_BUBBLE_SPEED = 1.45f;
    public static final float LOGIC_SPEED = 4.2f;
    public static final float SOLVE_RANGE = 1.3f;
    public static final float SHOT_INTERVAL = 0.27f;
    public static final float BULLET_SPEED = 9f;
    public static final float BULLET_RADIUS = 0.15f;

    public static final int[] UPGRADE_THRESHOLDS = {20, 40, 60, 80};
    public static final float CHOICE_DURATION = 15f;
    public static final int MIN_SLEEP_LOSS = 2;

    private final AssetManager assetManager;
    private float elapsedTime;

    public boolean gameOver;
    public boolean won;
    public int destroyedBubbles;
    public int melatonin;
    public int dreamDust;
    private int peakMelatonin;
    private int eventId;
    private final ArrayDeque<DreamEvent> recentEvents = new ArrayDeque<>();
    private int nextThreshold;
    public final boolean[] reachedThresholds = new boolean[UPGRADE_THRESHOLDS.length];
    public Upgrade[] offers = new Upgrade[0];
    public float choiceSeconds;
    public int[] upgrades = new int[Upgrade.values().length];
    public int localPlayerId;

    public GameSession(AssetManager assetManager, boolean host) {
        this.assetManager = assetManager;
        localPlayerId = host ? 1 : 0;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public float difficulty() {
        return Math.min(1f, elapsedTime / DIFFICULTY_RAMP);
    }

    public void updateTime(float deltaTime) {
        elapsedTime += deltaTime;
    }

    public enum EventType { SHOT, SOLVE, POP, HIT, UPGRADE, WIN, LOSS }

    public static class DreamEvent {
        public int id;
        public EventType type;
        public float x;
        public float y;
        public float angle;
    }

    public void emit(EventType type, float x, float y, float angle) {
        DreamEvent event = new DreamEvent();
        event.id = ++eventId;
        event.type = type;
        event.x = x;
        event.y = y;
        event.angle = angle;
        if(recentEvents.size() == 32) recentEvents.removeFirst();
        recentEvents.addLast(event);
    }

    public Iterable<DreamEvent> events() {
        return recentEvents;
    }

    public DreamEvent[] snapshotEvents() {
        return recentEvents.toArray(DreamEvent[]::new);
    }

    public void receiveEvents(DreamEvent[] events) {
        recentEvents.clear();
        recentEvents.addAll(Arrays.asList(events));
    }

    public int choiceRound() {
        int round = 0;
        for(boolean reached : reachedThresholds) if(reached) round++;
        return round;
    }

    public void defeatThought() {
        destroyedBubbles++;
        dreamDust += DUST_PER_KILL;
        addMelatonin(SLEEP_PER_KILL);
    }

    public void thoughtReachedKid(float x, float y) {
        emit(EventType.HIT, x, y, 0f);
        int previous = melatonin;
        melatonin = Math.max(0, melatonin - Math.max(MIN_SLEEP_LOSS, SLEEP_LOSS - (int) Upgrade.DEEP_BREATH.amount * count(Upgrade.DEEP_BREATH)));
        gameOver = previous > 0 && melatonin == 0;
        if(gameOver) emit(EventType.LOSS, x, y, 0f);
    }

    private void addMelatonin(int amount) {
        melatonin = Math.min(MAX_SLEEP, melatonin + amount);
        peakMelatonin = Math.max(peakMelatonin, melatonin);
    }

    public int count(Upgrade upgrade) {
        return upgrades[upgrade.ordinal()];
    }

    public boolean choosingUpgrade() {
        return offers.length != 0;
    }

    public void tickChoice(float deltaTime) {
        if(!choosingUpgrade()) return;
        choiceSeconds = Math.max(0f, choiceSeconds - deltaTime);
        if(choiceSeconds > 0f) return;
        Upgrade[] affordable = Arrays.stream(offers).filter(offer -> offer.cost <= dreamDust).toArray(Upgrade[]::new);
        choose(affordable[MathUtils.random(affordable.length - 1)]);
    }

    public void checkMilestones() {
        if(gameOver || choosingUpgrade()) return;
        if(nextThreshold < UPGRADE_THRESHOLDS.length && peakMelatonin >= UPGRADE_THRESHOLDS[nextThreshold])
        {
            reachedThresholds[nextThreshold++] = true;
            Upgrade[] pool = Arrays.stream(Upgrade.values())
                .filter(upgrade -> upgrade != Upgrade.DREAM_RECOVERY && upgrade.cost <= dreamDust)
                .toArray(Upgrade[]::new);
            if(pool.length < 2)
                pool = Arrays.stream(Upgrade.values()).filter(upgrade -> upgrade != Upgrade.DREAM_RECOVERY).toArray(Upgrade[]::new);
            int first = MathUtils.random(pool.length - 1);
            int second = (first + MathUtils.random(1, pool.length - 1)) % pool.length;
            offers = new Upgrade[] {pool[first], pool[second], Upgrade.DREAM_RECOVERY};
            choiceSeconds = CHOICE_DURATION;
        }
        else if(melatonin == MAX_SLEEP)
        {
            won = true;
            gameOver = true;
            emit(EventType.WIN, 0f, 0f, 0f);
        }
    }

    public void choose(Upgrade upgrade) {
        if(gameOver || !choosingUpgrade() || !Arrays.asList(offers).contains(upgrade) || upgrade.cost > dreamDust) return;
        dreamDust -= upgrade.cost;
        upgrades[upgrade.ordinal()]++;
        emit(EventType.UPGRADE, 0f, 0f, 0f);
        if(upgrade == Upgrade.DREAM_RECOVERY) addMelatonin((int) upgrade.amount);
        offers = new Upgrade[0];
        choiceSeconds = 0f;
        checkMilestones();
    }

    public void applySnapshot(float elapsedTime, int destroyedBubbles, boolean gameOver) {
        this.elapsedTime = elapsedTime;
        this.destroyedBubbles = destroyedBubbles;
        this.gameOver = gameOver;
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }
}
