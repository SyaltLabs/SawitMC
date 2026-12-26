package org.kylan1940.sawitmc.tree;

public enum TreeStage {

    BIBIT("Bibit", 0.8f, 1.3f, 1.6f, 0f),
    BAYI("Bayi", 1.0f, 1.8f, 2.4f, 0f),
    REMAJA("Remaja", 1.4f, 2.8f, 4.3f, 0f),
    DEWASA("Dewasa", 1.3f, 5.0f, 2.2f, 1.1f);

    public final String label;
    /* lebar dan tinggi hitbox (blok) */
    public final float width;
    public final float height;
    /* posisi tulisan: tinggi dari tanah, dan maju ke arah penonton biar tidak ketutup batang */
    public final float labelHeight;
    public final float labelForward;

    TreeStage(String label, float width, float height, float labelHeight, float labelForward) {
        this.label = label;
        this.width = width;
        this.height = height;
        this.labelHeight = labelHeight;
        this.labelForward = labelForward;
    }

    public boolean isLast() {
        return this == DEWASA;
    }
}