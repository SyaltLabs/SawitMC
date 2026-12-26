package org.kylan1940.sawitmc.tree;

import java.util.List;

/*
 * Susunan bagian pohon per fase. Satu bagian = satu ItemDisplay.
 * Angka di sini harus cocok dengan model di resourcepack.
 */
public final class TreeLook {

    /* model = custom model data, y = tinggi pasang (blok), yaw = putaran (derajat) */
    public record Part(int model, float y, float yaw, float scale) {
    }

    private static final List<Part> BIBIT = List.of(
            new Part(7101, 0.575f, 0f, 1.15f));

    private static final List<Part> BAYI = List.of(
            new Part(7110, 0.75f, 0f, 1.5f),
            new Part(7111, 0.75f, 45f, 1.5f));

    private static final List<Part> REMAJA = List.of(
            new Part(7120, 2.55f, 0f, 1.7f),
            new Part(7130, 1.5f, 12f, 2f),
            new Part(7131, 1.4f, 45f, 2.2f),
            new Part(7132, 1.25f, 68f, 2.1f));

    private static final List<Part> DEWASA = List.of(
            new Part(7121, 2.85f, 0f, 1.9f),
            new Part(7140, 2.85f, 0f, 1.9f),
            new Part(7130, 4.85f, 20f, 2.95f),
            new Part(7130, 4.8f, 65f, 2.45f),
            new Part(7131, 4.75f, 0f, 3.15f),
            new Part(7131, 4.55f, 47f, 3f),
            new Part(7132, 4.5f, 24f, 3.05f),
            new Part(7132, 4.35f, 69f, 2.8f));

    private static final List<Part> DEWASA_MATANG = List.of(
            new Part(7121, 2.85f, 0f, 1.9f),
            new Part(7141, 2.85f, 0f, 1.9f),
            new Part(7130, 4.85f, 20f, 2.95f),
            new Part(7130, 4.8f, 65f, 2.45f),
            new Part(7131, 4.75f, 0f, 3.15f),
            new Part(7131, 4.55f, 47f, 3f),
            new Part(7132, 4.5f, 24f, 3.05f),
            new Part(7132, 4.35f, 69f, 2.8f));

    private TreeLook() {
    }

    /* ripe = buah sudah matang (hanya berpengaruh di fase dewasa) */
    public static List<Part> of(TreeStage stage, boolean ripe) {
        return switch (stage) {
            case BIBIT -> BIBIT;
            case BAYI -> BAYI;
            case REMAJA -> REMAJA;
            case DEWASA -> ripe ? DEWASA_MATANG : DEWASA;
        };
    }
}
