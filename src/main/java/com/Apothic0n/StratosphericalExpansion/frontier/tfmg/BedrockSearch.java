package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import net.minecraft.core.BlockPos;
import javax.annotation.Nullable;

/** Select the closest column, resolving ties independently of section iteration order. */
final class BedrockSearch {
    private final BlockPos target;
    private int distance = Integer.MAX_VALUE;
    private BlockPos best;

    BedrockSearch(BlockPos target) {
        this.target = target;
    }

    void consider(BlockPos candidate) {
        int dx = candidate.getX() - target.getX();
        int dz = candidate.getZ() - target.getZ();
        int d = dx * dx + dz * dz;
        if (d < distance || (d == distance && candidate.compareTo(best) > 0)) {
            distance = d;
            best = candidate.immutable();
        }
    }

    @Nullable BlockPos best() {
        return best;
    }
}
