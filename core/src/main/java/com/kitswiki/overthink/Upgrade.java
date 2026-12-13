package com.kitswiki.overthink;

public enum Upgrade {
    RAPID_DREAMS("Hızlı Rüyalar", "Atış hızı +%25", 7, 0.25f),
    HEAVY_THOUGHTS("Ağır Düşünceler", "Mermi boyutu +%45\nAtış hızı -%15", 6, 0.45f),
    TWIN_SHOT("Çift Atış", "Atış başına +1 mermi", 9, 1f),
    DREAM_PIERCE("Delici Rüya", "Mermi başına\n+1 işaretleme", 8, 1f),
    QUIET_MIND("Sakin Zihin", "Düşünce hızı -%16", 7, 0.84f),
    CLEAR_MIND("Berrak Zihin", "Silme menzili +0,55", 5, 0.55f),
    QUICK_THINKING("Hızlı Mantık", "Mantık hızı +%18", 5, 0.18f),
    DEEP_BREATH("Derin Nefes", "Düşünce başına\n-2 Melatonin kaybı", 6, 2f),
    DREAM_RECOVERY("Rüya Molası", "Anında +4 Melatonin", 0, 4f),
    WIDE_AWAKE("Açık Gözler", "Mermi hızı +%30", 5, 0.30f);

    public static final float HEAVY_FIRE_RATE_MULTIPLIER = 0.85f;

    public final String title;
    public final String effect;
    public final int cost;
    public final float amount;

    Upgrade(String title, String effect, int cost, float amount) {
        this.title = title;
        this.effect = effect;
        this.cost = cost;
        this.amount = amount;
    }
}
