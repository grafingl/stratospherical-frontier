package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.SPAWN_SAFETY;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.START_ISLAND;

/**
 * Puts the first spawn on flat, solid ground of the start island. The search starts at the world origin, which the
 * terrain is built around, so the spawn depends on the terrain and never the other way round.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class SafeSpawn {
    private static final int STEP = 8;
    private static final int SLOPE_PROBE = 6;
    private static final int SURFACE_SEARCH = 32;
    private static final int SURFACE_STEP = 4;
    private static final int SURFACE_POINTS = 12;

    private SafeSpawn() {}

    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        ServerChunkCache chunks = level.getChunkSource();
        IslandTerrain terrain = FrontierWorlds.terrainOf(chunks.randomState());
        if (terrain == null) {
            return;
        }
        BlockPos column = findColumn(terrain, ActiveSettings.get().fraction(SPAWN_SAFETY), ActiveSettings.get().get(START_ISLAND));
        BlockPos spawn = standingSpot(level, terrain, column);
        event.getSettings().setSpawn(spawn, 0.0f);
        event.setCanceled(true);
        if (level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            level.registryAccess().registry(Registries.CONFIGURED_FEATURE)
                    .flatMap(registry -> registry.getHolder(MiscOverworldFeatures.BONUS_CHEST))
                    .ifPresent(feature -> feature.value().place(level, chunks.getGenerator(), level.random, spawn));
        }
    }

    /**
     * The generated surface at or next to a column, skipping spots where caves or ravines cut through the ground,
     * so the spawn stands on solid blocks of the island rather than in a hole.
     */
    private static BlockPos standingSpot(ServerLevel level, IslandTerrain terrain, BlockPos column) {
        for (int r = 0; r <= SURFACE_SEARCH; r += SURFACE_STEP) {
            int points = r == 0 ? 1 : SURFACE_POINTS;
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                int x = column.getX() + (int) Math.round(r * Math.cos(angle));
                int z = column.getZ() + (int) Math.round(r * Math.sin(angle));
                BlockPos spot = new BlockPos(x, surfaceY(level, x, z, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), z);
                IslandTerrain.Column c = terrain.column(x, z);
                BlockState ground = level.getBlockState(spot.below());
                if (spot.getY() > c.bottom + SURFACE_STEP && ground.isFaceSturdy(level, spot.below(), Direction.UP) && ground.getFluidState().isEmpty()) {
                    return spot;
                }
            }
        }
        return new BlockPos(column.getX(), surfaceY(level, column.getX(), column.getZ(), Heightmap.Types.MOTION_BLOCKING), column.getZ());
    }

    /** The first free height above the generated ground, generating the chunk if needed. */
    private static int surfaceY(ServerLevel level, int x, int z, Heightmap.Types type) {
        return level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)).getHeight(type, x, z) + 1;
    }

    /**
     * Walks outwards from the origin and takes the first column deep inside an island with a gentle slope; the
     * safety setting decides how flat and how far inside it must be. Without such a column the best one seen wins.
     */
    static BlockPos findColumn(IslandTerrain terrain, double safety, double startIslandSize) {
        double maxSlope = 2 + 10 * (1 - safety);
        double minInterior = 0.5 + 0.5 * safety;
        int radius = (int) Math.max(64, startIslandSize);
        BlockPos best = BlockPos.ZERO;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int ring = 0; ring * STEP <= radius; ring++) {
            int r = ring * STEP;
            int points = Math.max(1, ring * 8);
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                int x = (int) Math.round(r * Math.cos(angle));
                int z = (int) Math.round(r * Math.sin(angle));
                IslandTerrain.Column c = terrain.column(x, z);
                if (!c.isLand() || c.top - c.bottom < 8) {
                    continue;
                }
                double slope = slope(terrain, c, x, z);
                if (c.interior >= minInterior && slope <= maxSlope) {
                    return new BlockPos(x, 0, z);
                }
                double score = c.interior * 10 - slope - r * 0.01;
                if (score > bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, 0, z);
                }
            }
        }
        return best;
    }

    private static double slope(IslandTerrain terrain, IslandTerrain.Column center, int x, int z) {
        double slope = 0;
        int[][] offsets = {{SLOPE_PROBE, 0}, {-SLOPE_PROBE, 0}, {0, SLOPE_PROBE}, {0, -SLOPE_PROBE}};
        for (int[] offset : offsets) {
            IslandTerrain.Column side = terrain.column(x + offset[0], z + offset[1]);
            slope = Math.max(slope, side.isLand() ? Math.abs(side.top - center.top) : Double.POSITIVE_INFINITY);
        }
        return slope;
    }
}
