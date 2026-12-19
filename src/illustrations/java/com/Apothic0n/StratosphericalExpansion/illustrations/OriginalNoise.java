package com.Apothic0n.StratosphericalExpansion.illustrations;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

import java.util.stream.IntStream;

/**
 * The End terrain noise the original mod builds its islands on (vanilla "blended noise" with the End scales),
 * computed the same way without the density function machinery, which needs a running game.
 */
final class OriginalNoise {
    private static final double SCALE = 684.412 * 0.25;
    private static final double XZ_FACTOR = 80, Y_FACTOR = 160, SMEAR = 8;
    private final PerlinNoise minLimit, maxLimit, main;

    OriginalNoise(RandomSource random) {
        minLimit = PerlinNoise.createLegacyForBlendedNoise(random, IntStream.rangeClosed(-15, 0));
        maxLimit = PerlinNoise.createLegacyForBlendedNoise(random, IntStream.rangeClosed(-15, 0));
        main = PerlinNoise.createLegacyForBlendedNoise(random, IntStream.rangeClosed(-7, 0));
    }

    @SuppressWarnings("deprecation")
    double compute(int x, int y, int z) {
        double bx = x * SCALE, by = y * SCALE, bz = z * SCALE;
        double mx = bx / XZ_FACTOR, my = by / Y_FACTOR, mz = bz / XZ_FACTOR;
        double smear = SCALE * SMEAR, mainSmear = smear / Y_FACTOR;
        double low = 0, high = 0, mainValue = 0, factor = 1;
        for (int i = 0; i < 8; i++) {
            ImprovedNoise octave = main.getOctaveNoise(i);
            if (octave != null) {
                mainValue += octave.noise(PerlinNoise.wrap(mx * factor), PerlinNoise.wrap(my * factor), PerlinNoise.wrap(mz * factor), mainSmear * factor, my * factor) / factor;
            }
            factor /= 2;
        }
        double blend = (mainValue / 10 + 1) / 2;
        factor = 1;
        for (int i = 0; i < 16; i++) {
            double wx = PerlinNoise.wrap(bx * factor), wy = PerlinNoise.wrap(by * factor), wz = PerlinNoise.wrap(bz * factor);
            ImprovedNoise lowOctave = minLimit.getOctaveNoise(i);
            if (blend < 1 && lowOctave != null) low += lowOctave.noise(wx, wy, wz, smear * factor, by * factor) / factor;
            ImprovedNoise highOctave = maxLimit.getOctaveNoise(i);
            if (blend > 0 && highOctave != null) high += highOctave.noise(wx, wy, wz, smear * factor, by * factor) / factor;
            factor /= 2;
        }
        return Mth.clampedLerp(low / 512, high / 512, blend) / 128;
    }
}
