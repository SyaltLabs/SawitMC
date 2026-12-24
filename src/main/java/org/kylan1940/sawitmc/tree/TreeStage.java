package org.kylan1940.sawitmc.tree;

public enum TreeStage {

    BIBIT("Bibit", 0.8f, 0.6f, 0.8f),
    BAYI("Bayi", 1.5f, 0.9f, 1.4f),
    REMAJA("Remaja", 2.2f, 0.8f, 3.2f),
    DEWASA("Dewasa", 3.0f, 0.9f, 5.5f);

    public final String label;
    /* skala model, lalu lebar dan tinggi hitbox (blok) */
    public final float scale;
    public final float width;
    public final float height;

    TreeStage(String label, float scale, float width, float height) {
        this.label = label;
        this.scale = scale;
        this.width = width;
        this.height = height;
    }

    public boolean isLast() {
        return this == DEWASA;
    }
}
