package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.STRUCTURES;

/**
 * Structure frequency of the island overworld: the grid that spreads structures gets smaller or larger, so twice
 * the frequency means about twice the structures in the same area. The same grid is used to place structures and to
 * find them, so locating and maps keep working.
 */
public final class StructureScaling {
    private StructureScaling() {}

    /** Whether the island settings change the structure spacing at all. */
    public static boolean active() {
        return ActiveSettings.get().isFrontier() && ActiveSettings.get().get(STRUCTURES) != 100;
    }

    public static int spacing(RandomSpreadStructurePlacement placement) {
        double scale = 1 / Math.sqrt(ActiveSettings.get().fraction(STRUCTURES));
        return Math.max(2, (int) Math.round(placement.spacing() * scale));
    }

    private static int separation(RandomSpreadStructurePlacement placement, int spacing) {
        double scale = 1 / Math.sqrt(ActiveSettings.get().fraction(STRUCTURES));
        return Mth.clamp((int) Math.round(placement.separation() * scale), 0, spacing - 1);
    }

    /** The chunk of the grid cell holding a chunk where the structure would go, like vanilla with the scaled grid. */
    public static ChunkPos potentialChunk(RandomSpreadStructurePlacement placement, long seed, int chunkX, int chunkZ) {
        int spacing = spacing(placement);
        int cellX = Math.floorDiv(chunkX, spacing);
        int cellZ = Math.floorDiv(chunkZ, spacing);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureWithSalt(seed, cellX, cellZ, placement.salt());
        int range = spacing - separation(placement, spacing);
        int offsetX = placement.spreadType().evaluate(random, range);
        int offsetZ = placement.spreadType().evaluate(random, range);
        return new ChunkPos(cellX * spacing + offsetX, cellZ * spacing + offsetZ);
    }
}
