package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.function.Function;

/**
 * The seeded noises the island generator reads. Each one is a data pack noise under strato:frontier/,
 * so the world and the preview seed them the same way through the world's random state.
 */
public final class TerrainNoises {
    public enum Key {
        LARGE, MEDIUM, SMALL, TINY, ISLET, RARE, VARIATION, WARP_X, WARP_Z,
        HEIGHT, HEIGHT_MID, HEIGHT_EXTREME, RELIEF, MOUNTAINS, THICKNESS, UNDERSIDE, DETAIL;

        public final ResourceKey<NormalNoise.NoiseParameters> resourceKey = ResourceKey.create(Registries.NOISE,
                ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "frontier/" + name().toLowerCase()));
    }

    private static final int NORMALIZE_GRID = 48;
    private static final double NORMALIZE_SPACING = 2.371;

    private final NormalNoise[] noises = new NormalNoise[Key.values().length];
    private final double[] scale = new double[Key.values().length];

    public TerrainNoises(Function<Key, NormalNoise> source) {
        for (Key key : Key.values()) {
            NormalNoise noise = source.apply(key);
            noises[key.ordinal()] = noise;
            scale[key.ordinal()] = 1.0 / deviation(noise);
        }
    }

    /** Noise value with a standard deviation of about 1, sampled on the horizontal plane. */
    public double sample2d(Key key, double x, double z) {
        return noises[key.ordinal()].getValue(x, 0.0, z) * scale[key.ordinal()];
    }

    public double sample3d(Key key, double x, double y, double z) {
        return noises[key.ordinal()].getValue(x, y, z) * scale[key.ordinal()];
    }

    private static double deviation(NormalNoise noise) {
        double sum = 0;
        double squares = 0;
        int count = NORMALIZE_GRID * NORMALIZE_GRID;
        for (int i = 0; i < NORMALIZE_GRID; i++) {
            for (int j = 0; j < NORMALIZE_GRID; j++) {
                double value = noise.getValue(i * NORMALIZE_SPACING, 0.0, j * NORMALIZE_SPACING);
                sum += value;
                squares += value * value;
            }
        }
        double mean = sum / count;
        return Math.max(1.0E-4, Math.sqrt(Math.max(0, squares / count - mean * mean)));
    }
}
