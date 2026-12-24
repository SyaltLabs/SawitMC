package org.kylan1940.sawitmc.tree;

public enum TreeStage {

    BIBIT("Bibit", 0.8f, 0.6f, 0.8f, 1.0f, 0f),
    BAYI("Bayi", 1.5f, 0.9f, 1.4f, 1.6f, 0.3f),
    REMAJA("Remaja", 2.2f, 0.8f, 3.2f, 1.4f, 0.8f),
    DEWASA("Dewasa", 3.0f, 0.9f, 5.5f, 2.2f, 0.9f);

    public final String label;
    /* skala model, lalu lebar dan tinggi hitbox (blok) */
    public final float scale;
    public final float width;
    public final float height;
    /* posisi tulisan: tinggi dari tanah, dan maju ke arah penonton biar tidak ketutup batang */
    public final float labelHeight;
    public final float labelForward;

    TreeStage(String label, float scale, float width, float height, float labelHeight, float labelForward) {
        this.labelHeight = labelHeight;
        this.labelForward = labelForward;
        this.label = label;
        this.scale = scale;
        this.width = width;
        this.height = height;
    }

    public boolean isLast() {
        return this == DEWASA;
    }
}