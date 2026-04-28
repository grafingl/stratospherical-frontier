package com.Apothic0n.StratosphericalExpansion.api.biome.features.types;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.DripstoneUtils;

final class StratoDripstoneUtils {
    private StratoDripstoneUtils() {}

    static double getDripstoneHeight(double radius, double maxRadius, double scale, double bluntness) {
        if (radius < bluntness) {
            radius = bluntness;
        }

        double adjustedRadius = radius / maxRadius * 0.384;
        double powA = 0.75 * Math.pow(adjustedRadius, 1.3333333333333333);
        double powB = Math.pow(adjustedRadius, 0.6666666666666666);
        double log = 0.3333333333333333 * Math.log(adjustedRadius);
        double height = scale * (powA - powB - log);
        height = Math.max(height, 0.0);
        return height / 0.384 * maxRadius;
    }

    static boolean isCircleMostlyEmbeddedInStone(WorldGenLevel level, BlockPos pos, int radius) {
        if (isEmptyOrWaterOrLava(level, pos)) {
            return false;
        }

        float step = 6.0F / (float) radius;
        for (float angle = 0.0F; angle < (float) (Math.PI * 2); angle += step) {
            int x = (int) (Mth.cos(angle) * (float) radius);
            int z = (int) (Mth.sin(angle) * (float) radius);
            if (isEmptyOrWaterOrLava(level, pos.offset(x, 0, z))) {
                return false;
            }
        }

        return true;
    }

    static boolean isEmptyOrWaterOrLava(LevelAccessor level, BlockPos pos) {
        return level.isStateAtPosition(pos, DripstoneUtils::isEmptyOrWaterOrLava);
    }
}
