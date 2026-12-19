package com.Apothic0n.StratosphericalExpansion.illustrations;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** Block kinds of the illustrations and their Minecraft textures, tinted like in the game. */
final class Materials {
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, DEEPSLATE = 4, BEDROCK = 5, SNOW = 6, LOG = 7, LEAVES = 8,
            COAL = 9, IRON = 10, COPPER = 11, GOLD = 12, REDSTONE = 13, LAPIS = 14, DIAMOND = 15, EMERALD = 16,
            DEEP_IRON = 17, DEEP_GOLD = 18, DEEP_REDSTONE = 19, DEEP_LAPIS = 20, DEEP_DIAMOND = 21, DEEP_COAL = 22, SKY = 23;
    private static final int COUNT = 24;
    private static final int GRASS_TINT = 0x7CBD6B;
    private static final int LEAF_TINT = 0x59AE30;

    /** Top, side and bottom texture of each block, 16x16 ARGB. */
    private static final int[][][] FACES = new int[COUNT][3][];

    static {
        set(GRASS, tint("grass_block_top", GRASS_TINT), grassSide(), load("dirt"));
        all(DIRT, load("dirt"));
        all(STONE, load("stone"));
        set(DEEPSLATE, load("deepslate_top"), load("deepslate"), load("deepslate_top"));
        all(BEDROCK, load("bedrock"));
        set(SNOW, load("snow"), load("grass_block_snow"), load("dirt"));
        set(LOG, load("oak_log_top"), load("oak_log"), load("oak_log_top"));
        all(LEAVES, tint("oak_leaves", LEAF_TINT));
        all(COAL, load("coal_ore"));
        all(IRON, load("iron_ore"));
        all(COPPER, load("copper_ore"));
        all(GOLD, load("gold_ore"));
        all(REDSTONE, load("redstone_ore"));
        all(LAPIS, load("lapis_ore"));
        all(DIAMOND, load("diamond_ore"));
        all(EMERALD, load("emerald_ore"));
        all(DEEP_IRON, load("deepslate_iron_ore"));
        all(DEEP_GOLD, load("deepslate_gold_ore"));
        all(DEEP_REDSTONE, load("deepslate_redstone_ore"));
        all(DEEP_LAPIS, load("deepslate_lapis_ore"));
        all(DEEP_DIAMOND, load("deepslate_diamond_ore"));
        all(DEEP_COAL, load("deepslate_coal_ore"));
    }

    private Materials() {}

    /** Texture colour of a face at texture coordinates 0..1; face 0 is the top, 1 a side, 2 the bottom. */
    static int sample(byte block, int face, double u, double v) {
        int[] texture = FACES[block][face];
        int tx = Math.min(15, Math.max(0, (int) (u * 16)));
        int ty = Math.min(15, Math.max(0, (int) (v * 16)));
        return texture[ty * 16 + tx];
    }

    /** Average colour of a face, for faces smaller than a few pixels. */
    static int average(byte block, int face) {
        int[] texture = FACES[block][face];
        long r = 0, g = 0, b = 0, n = 0;
        for (int argb : texture) {
            if ((argb >>> 24) < 128) continue;
            r += (argb >> 16) & 0xFF;
            g += (argb >> 8) & 0xFF;
            b += argb & 0xFF;
            n++;
        }
        return n == 0 ? 0 : 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private static void all(byte block, int[] texture) {
        set(block, texture, texture, texture);
    }

    private static void set(byte block, int[] top, int[] side, int[] bottom) {
        FACES[block][0] = top;
        FACES[block][1] = side;
        FACES[block][2] = bottom;
    }

    private static int[] grassSide() {
        int[] side = load("grass_block_side");
        int[] overlay = tint("grass_block_side_overlay", GRASS_TINT);
        for (int i = 0; i < side.length; i++) {
            if ((overlay[i] >>> 24) > 128) side[i] = overlay[i];
        }
        return side;
    }

    private static int[] tint(String name, int tint) {
        int[] texture = load(name);
        for (int i = 0; i < texture.length; i++) {
            int argb = texture[i];
            int r = ((argb >> 16) & 0xFF) * ((tint >> 16) & 0xFF) / 255;
            int g = ((argb >> 8) & 0xFF) * ((tint >> 8) & 0xFF) / 255;
            int b = (argb & 0xFF) * (tint & 0xFF) / 255;
            texture[i] = (argb & 0xFF000000) | r << 16 | g << 8 | b;
        }
        return texture;
    }

    private static int[] load(String name) {
        try (InputStream stream = Materials.class.getResourceAsStream("/assets/minecraft/textures/block/" + name + ".png")) {
            if (stream == null) throw new IllegalStateException("Missing texture " + name);
            BufferedImage image = ImageIO.read(stream);
            int[] pixels = new int[256];
            image.getRGB(0, 0, 16, 16, pixels, 0, 16);
            return pixels;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
