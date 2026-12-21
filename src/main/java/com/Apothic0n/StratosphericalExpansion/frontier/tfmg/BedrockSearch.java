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

    @Nullable
    static BlockPos target(long seed, int chunkX, int chunkZ) {
        var random = net.minecraft.util.RandomSource.create(seed ^ 0x54f6a82bd93L
                ^ (chunkX * 341873128712L + chunkZ * 132897987541L));
        if (random.nextInt(4) != 0) return null;
        return new BlockPos(chunkX * 16 + random.nextInt(16), 0, chunkZ * 16 + random.nextInt(16));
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
