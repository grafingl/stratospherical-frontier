package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.frontier.ore.OreScaling;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherIslands;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherTerrainFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The Nether part of the world test: island cover by distance, the void, lava ocean and bedrock shells, Nether
 * biomes, fortresses and bastions, ore counts near and far, a portal built over the void, and an unchanged End.
 */
final class NetherReport {
    private static final int[] DISTANCES = {0, 400, 1200, 3000};
    private static final int COVER_WINDOW = 192;
    private static final int COVER_STEP = 8;
    private static final int BIOME_RADIUS = 1500;
    private static final int BIOME_STEP = 48;
    private static final int STRUCTURE_SEARCH_CHUNKS = 64;
    private static final int TOP = 127;
    private static final double MIN_START_ROCK = 12;
    private static final int ORE_RING_POINTS = 24;
    /** Fewer sampled chunks than this in one biome make the comparison meaningless. */
    private static final int MIN_ORE_CHUNKS = 4;
    private static final int ORE_NEAR_RING = 96;
    /**
     * Far ores must reach at least this share of the expected growth: veins in the thinner far islands are cut off
     * by the air more often, so less of the extra veins ends up in the rock.
     */
    private static final double ORE_GROWTH_SHARE = 0.4;
    /** The height range the vanilla Nether ores are placed in. */
    private static final int ORE_MIN_Y = 10;
    private static final int ORE_MAX_Y = 117;

    private NetherReport() {}

    static void run(MinecraftServer server, FrontierSettings settings, StringBuilder report, List<String> failures) {
        ServerLevel nether = server.getLevel(Level.NETHER);
        ServerLevel end = server.getLevel(Level.END);
        if (end != null && end.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator endGenerator
                && !endGenerator.generatorSettings().is(NoiseGeneratorSettings.END)) {
            failures.add("the End terrain was changed");
        }
        if (nether == null) {
            failures.add("no Nether");
            return;
        }
        NetherIslands islands = islandsOf(nether);
        report.append("nether: floating islands ").append(islands != null)
                .append(", preset ").append(FrontierPresets.matchingNether(settings).map(FrontierPresets.Preset::id).orElse("custom")).append('\n');
        biomes(nether, report, failures);
        structures(nether, report, failures);
        if (islands == null) {
            if (settings.enabled(FrontierParams.NETHER_ENABLED)) {
                failures.add("the Nether does not use the floating islands");
            }
            return;
        }
        cover(islands, report, failures);
        shells(nether, islands, settings, report, failures);
        ores(nether, settings, report, failures);
        portal(nether, islands, report, failures);
    }

    @Nullable
    static NetherIslands islandsOf(ServerLevel nether) {
        NetherIslands[] found = new NetherIslands[1];
        nether.getChunkSource().randomState().router().finalDensity().mapAll(function -> {
            if (function instanceof NetherTerrainFunction terrain && terrain.islands() != null) {
                found[0] = terrain.islands();
            }
            return function;
        });
        return found[0];
    }

    private static void biomes(ServerLevel nether, StringBuilder report, List<String> failures) {
        Map<String, Integer> counts = new TreeMap<>();
        for (int x = -BIOME_RADIUS; x <= BIOME_RADIUS; x += BIOME_STEP) {
            for (int z = -BIOME_RADIUS; z <= BIOME_RADIUS; z += BIOME_STEP) {
                String id = nether.getChunkSource().getGenerator().getBiomeSource()
                        .getNoiseBiome(x >> 2, 64 >> 2, z >> 2, nether.getChunkSource().randomState().sampler())
                        .unwrapKey().map(key -> key.location().toString()).orElse("unknown");
                counts.merge(id, 1, Integer::sum);
            }
        }
        report.append("nether biomes: ").append(counts).append('\n');
        long vanilla = counts.keySet().stream().filter(id -> id.startsWith("minecraft:")).count();
        if (vanilla < 4) {
            failures.add("only " + vanilla + " vanilla Nether biomes");
        }
    }

    private static void structures(ServerLevel nether, StringBuilder report, List<String> failures) {
        var registry = nether.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var key : List.of(BuiltinStructures.FORTRESS, BuiltinStructures.BASTION_REMNANT, BuiltinStructures.RUINED_PORTAL_NETHER)) {
            HolderSet<Structure> target = HolderSet.direct(registry.getHolderOrThrow(key));
            var found = nether.getChunkSource().getGenerator().findNearestMapStructure(nether, target, BlockPos.ZERO, STRUCTURE_SEARCH_CHUNKS, false);
            report.append("nether ").append(key.location().getPath()).append(": ")
                    .append(found == null ? "none" : found.getFirst().toShortString()).append('\n');
            if (found == null) {
                failures.add("no " + key.location().getPath() + " within " + STRUCTURE_SEARCH_CHUNKS + " chunks");
            }
        }
    }

    private static void cover(NetherIslands islands, StringBuilder report, List<String> failures) {
        NetherIslands.Column column = new NetherIslands.Column();
        double previous = 1;
        for (int distance : DISTANCES) {
            int land = 0;
            int total = 0;
            for (int x = distance - COVER_WINDOW; x <= distance + COVER_WINDOW; x += COVER_STEP) {
                for (int z = -COVER_WINDOW; z <= COVER_WINDOW; z += COVER_STEP) {
                    islands.fill(column, x, z);
                    land += column.land ? 1 : 0;
                    total++;
                }
            }
            double share = land / (double) total;
            report.append(String.format("nether land at %d: %.0f%%%n", distance, share * 100));
            if (share <= 0.02) {
                failures.add("no Nether islands at " + distance);
            }
            if (distance > 0 && share > previous + 0.1) {
                failures.add("Nether islands get denser with distance at " + distance);
            }
            previous = share;
        }
    }

    /** The column at the origin: rock inside the start island, then the void or lava below and the shells. */
    private static void shells(ServerLevel nether, NetherIslands islands, FrontierSettings settings, StringBuilder report, List<String> failures) {
        BlockPos empty = emptyColumn(islands);
        ChunkAccess chunk = nether.getChunk(empty);
        BlockState bottom = chunk.getBlockState(empty.atY(1));
        BlockState top = chunk.getBlockState(empty.atY(TOP));
        BlockState lava = chunk.getBlockState(empty.atY((int) settings.get(FrontierParams.NETHER_LAVA_LEVEL) - 1));
        report.append("nether empty column ").append(empty.getX()).append(',').append(empty.getZ())
                .append(": y1 ").append(bottom.getBlock()).append(", y").append(TOP).append(' ').append(top.getBlock())
                .append(", below lava level ").append(lava.getBlock()).append('\n');
        boolean floor = settings.enabled(FrontierParams.NETHER_FLOOR);
        boolean lavaOcean = settings.enabled(FrontierParams.NETHER_LAVA_OCEAN);
        if (!floor && !lavaOcean && !bottom.isAir()) {
            failures.add("no void under the Nether islands");
        }
        if (floor && !bottom.is(Blocks.BEDROCK) && bottom.isAir()) {
            failures.add("no Nether floor");
        }
        if (lavaOcean && !floor && !lava.is(Blocks.LAVA)) {
            failures.add("no lava ocean");
        }
        if (settings.enabled(FrontierParams.NETHER_CEILING) != top.is(Blocks.BEDROCK)) {
            failures.add("the Nether ceiling does not follow its setting");
        }
        ChunkAccess start = nether.getChunk(0, 0);
        int rock = 0;
        int columns = 0;
        for (int x = 0; x < 16; x += 3) {
            for (int z = 0; z < 16; z += 3) {
                for (int y = 1; y < TOP - 8; y++) {
                    rock += start.getBlockState(new BlockPos(x, y, z)).isAir() ? 0 : 1;
                }
                columns++;
            }
        }
        double perColumn = rock / (double) columns;
        StringBuilder profile = new StringBuilder();
        DensityFunction density = nether.getChunkSource().randomState().router().finalDensity();
        for (int y = 0; y < TOP; y += 4) {
            String block = BuiltInRegistries.BLOCK.getKey(start.getBlockState(new BlockPos(8, y, 8)).getBlock()).getPath();
            double value = density.compute(new DensityFunction.SinglePointContext(8, y, 8));
            profile.append(y).append(':').append(block).append(value > 0 ? "+" : "-").append(' ');
        }
        report.append("nether start column profile (y, block, density): ").append(profile).append('\n');
        report.append(String.format("nether start island: %.1f blocks per column%n", perColumn));
        if (perColumn < MIN_START_ROCK) {
            failures.add("the Nether start island is missing");
        }
    }

    private static BlockPos emptyColumn(NetherIslands islands) {
        NetherIslands.Column column = new NetherIslands.Column();
        for (int x = 1200; x < 6000; x += 16) {
            islands.fill(column, x, 0);
            if (column.shape == 0) {
                NetherIslands.Column next = new NetherIslands.Column();
                islands.fill(next, x + 8, 8);
                if (next.shape == 0) {
                    return new BlockPos(x, 0, 0);
                }
            }
        }
        return new BlockPos(6000, 0, 0);
    }

    /**
     * Ore per rock on two rings of chunks, close to the origin and at the full ore distance, counted only in Nether
     * wastes chunks, as each biome has its own ore features.
     */
    private static void ores(ServerLevel nether, FrontierSettings settings, StringBuilder report, List<String> failures) {
        int farDistance = (int) settings.get(FrontierParams.NETHER_ORE_DISTANCE);
        int[] near = oreRing(nether, ORE_NEAR_RING);
        int[] far = oreRing(nether, farDistance);
        double nearRate = rate(near);
        double farRate = rate(far);
        double expected = OreScaling.netherMultiplier(settings, farDistance, false) / OreScaling.netherMultiplier(settings, ORE_NEAR_RING, false);
        report.append(String.format("nether wastes quartz+gold per 1000 netherrack: %.1f near (%d chunks), %.1f at %d (%d chunks), x%.2f, expected x%.2f; ancient debris %d near, %d far%n",
                nearRate, near[3], farRate, farDistance, far[3], farRate / Math.max(1.0E-9, nearRate), expected, near[2], far[2]));
        if (near[3] < MIN_ORE_CHUNKS || far[3] < MIN_ORE_CHUNKS) {
            report.append("nether ores: too few Nether wastes chunks to compare\n");
            return;
        }
        if (farRate < nearRate * (1 + (expected - 1) * ORE_GROWTH_SHARE)) {
            failures.add("Nether ores do not get richer with distance");
        }
    }

    private static double rate(int[] counts) {
        return counts[0] == 0 ? 0 : counts[1] * 1000.0 / counts[0];
    }

    /** Netherrack, quartz and gold ore, ancient debris and the number of chunks counted, in Nether wastes chunks around a ring. */
    private static int[] oreRing(ServerLevel nether, int radius) {
        int[] counts = new int[4];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < ORE_RING_POINTS; i++) {
            double angle = 2 * Math.PI * i / ORE_RING_POINTS;
            int chunkX = (int) Math.round(radius * Math.cos(angle)) >> 4;
            int chunkZ = (int) Math.round(radius * Math.sin(angle)) >> 4;
            if (!seen.add(ChunkPos.asLong(chunkX, chunkZ))
                    || !nether.getBiome(new BlockPos((chunkX << 4) + 8, 64, (chunkZ << 4) + 8)).is(Biomes.NETHER_WASTES)) {
                continue;
            }
            ChunkAccess chunk = nether.getChunk(chunkX, chunkZ);
            counts[3]++;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = ORE_MIN_Y; y <= ORE_MAX_Y; y++) {
                        BlockState state = chunk.getBlockState(pos.set(x, y, z));
                        if (state.is(Blocks.NETHERRACK)) {
                            counts[0]++;
                        } else if (state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)) {
                            counts[1]++;
                        } else if (state.is(Blocks.ANCIENT_DEBRIS)) {
                            counts[2]++;
                        }
                    }
                }
            }
        }
        return counts;
    }

    /** A portal leading into the void must come with a platform to stand on. */
    private static void portal(ServerLevel nether, NetherIslands islands, StringBuilder report, List<String> failures) {
        BlockPos target = emptyColumn(islands).atY(70);
        var portal = nether.getPortalForcer().createPortal(target, Direction.Axis.X);
        if (portal.isEmpty()) {
            failures.add("no portal could be built over the void");
            return;
        }
        BlockPos corner = portal.get().minCorner;
        boolean platform = nether.getBlockState(corner.below()).is(Blocks.OBSIDIAN);
        report.append("nether portal over the void at ").append(corner.toShortString()).append(", obsidian below ").append(platform).append('\n');
        if (!platform) {
            failures.add("a portal over the void has nothing to stand on");
        }
    }
}
