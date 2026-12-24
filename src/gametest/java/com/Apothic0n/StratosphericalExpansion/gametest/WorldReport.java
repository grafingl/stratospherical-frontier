package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.ore.OreScaling;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generates real chunks of a fresh world at several distances from spawn, measures them and writes a report:
 * island cover and heights, ore concentration, bedrock placement, how closely the preview terrain matches the real
 * chunks, chunk generation time and a hash of the blocks to compare runs. Runs only with -Dstrato.worldTest=true
 * on a dedicated server, then stops it.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class WorldReport {
    private static final boolean ENABLED = Boolean.getBoolean("strato.worldTest");
    private static final int[] DISTANCES = {0, 1200, 3000, 6000, 10000};
    private static final int WINDOW_CHUNKS = 6;
    private static final int BIOME_SURVEY_RADIUS = 6000;
    private static final int BIOME_SURVEY_STEP = 96;

    private WorldReport() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED || System.getenv("STRATO_FLOW_TEST")!=null) {
            return;
        }
        MinecraftServer server = event.getServer();
        List<String> failures = new ArrayList<>();
        StringBuilder report = new StringBuilder();
        try {
            run(server, report, failures);
        } catch (RuntimeException e) {
            failures.add("crash: " + e);
            report.append("CRASH ").append(e).append('\n');
            for (StackTraceElement element : e.getStackTrace()) {
                report.append("  at ").append(element).append('\n');
            }
        }
        report.append(failures.isEmpty() ? "RESULT: PASS\n" : "RESULT: FAIL " + failures + "\n");
        Path out = server.getServerDirectory().resolve("worldtest-report.txt");
        try {
            Files.writeString(out, report.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.halt(false);
    }

    private static void run(MinecraftServer server, StringBuilder report, List<String> failures) {
        ServerLevel level = server.overworld();
        FrontierSettings settings = ActiveSettings.get();
        IslandTerrain terrain = FrontierWorlds.terrainOf(level.getChunkSource().randomState());
        report.append("seed ").append(level.getSeed()).append(", island generation ").append(settings.isFrontier())
                .append(", settings hash ").append(Integer.toHexString(settings.hashCode()))
                .append(", preset ").append(FrontierPresets.matching(settings).map(FrontierPresets.Preset::id).orElse("custom")).append('\n');
        if(Boolean.parseBoolean(System.getenv("STRATO_LAND_TEST"))) {
            new LandformReport(level,report).verify(terrain,failures);
            return;
        }
        if(Boolean.parseBoolean(System.getenv("STRATO_WATER_TEST"))) {
            waterCheck(level,terrain,report,failures);
            return;
        }
        biomes(level, terrain, report, failures);
        NetherReport.run(server, settings, report, failures);
        if (terrain == null) {
            if (settings.isFrontier()) {
                failures.add("the overworld does not use the island terrain");
            }
            timeOriginal(level, report);
            return;
        }

        BlockPos spawn = level.getSharedSpawnPos();
        BlockState below = level.getBlockState(spawn.below());
        report.append("spawn ").append(spawn.toShortString()).append(" standing on ").append(BuiltInRegistries.BLOCK.getKey(below.getBlock())).append('\n');
        if (!below.isFaceSturdy(level, spawn.below(), Direction.UP) && !below.is(Tags.Blocks.STONES) && below.getFluidState().isEmpty() && below.isAir()) {
            failures.add("spawn is not on solid ground");
        }
        if (!level.getBlockState(spawn).isAir() && level.getBlockState(spawn).isCollisionShapeFullBlock(level, spawn)) {
            failures.add("spawn is inside a block");
        }
        IslandTerrain.Column spawnColumn = terrain.column(spawn.getX(), spawn.getZ());
        report.append(String.format("spawn island interior %.2f, thickness %.0f%n", spawnColumn.interior, spawnColumn.top - spawnColumn.bottom));

        long hash = 1;
        long started = System.nanoTime();
        int chunks = 0;
        Map<Integer, double[]> oreByRing = new TreeMap<>();
        for (int distance : DISTANCES) {
            Stats stats = new Stats();
            int cx = (int) (distance / Math.sqrt(2)) >> 4;
            int cz = cx;
            for (int i = 0; i < WINDOW_CHUNKS; i++) {
                for (int j = 0; j < WINDOW_CHUNKS; j++) {
                    ChunkAccess chunk = level.getChunk(cx + i, cz + j);
                    chunks++;
                    measure(level, chunk, terrain, stats);
                }
            }
            double oresPerThousand = stats.rock == 0 ? 0 : stats.ores * 1000.0 / stats.rock;
            double coalIronPerThousand = stats.bandRock == 0 ? 0 : stats.bandOres * 1000.0 / stats.bandRock;
            oreByRing.put(distance, new double[]{coalIronPerThousand, stats.bandRock});
            report.append(String.format("distance %5d: land %4.1f%%, top mean %5.1f sd %4.1f, stone %7d, ore blocks per 1000 stone %5.2f, coal and iron per 1000 stone at y 40..200 %5.2f (multiplier %.2f), preview surface error median %.1f p90 %.1f%n",
                    distance, 100.0 * stats.landColumns / stats.columns, stats.meanTop(), stats.sdTop(), stats.rock, oresPerThousand, coalIronPerThousand,
                    OreScaling.distanceMultiplier(settings, distance), stats.previewError(0.5), stats.previewError(0.9)));
            // The world interpolates the density over 8x4x8 block cells, the preview reads it per block, so slopes differ a little.
            if (stats.previewError(0.5) > 6) {
                failures.add("preview terrain differs from the chunks at " + distance);
            }
        }
        double elapsed = (System.nanoTime() - started) / 1.0e6;
        report.append(String.format("generated %d chunks in %.0f ms (%.1f ms per chunk)%n", chunks, elapsed, elapsed / chunks));
        for (int distance : DISTANCES) {
            int cx = (int) (distance / Math.sqrt(2)) >> 4;
            for (int i = 1; i < WINDOW_CHUNKS - 1; i++) {
                for (int j = 1; j < WINDOW_CHUNKS - 1; j++) {
                    hash = hash * 31 + terrainHash(level, level.getChunk(cx + i, cx + j));
                }
            }
        }
        report.append("terrain hash ").append(Long.toHexString(hash)).append('\n');

        double[] near = oreByRing.get(0);
        double farBest = oreByRing.entrySet().stream().filter(e -> e.getKey() >= 3000 && e.getValue()[1] > 20000)
                .mapToDouble(e -> e.getValue()[0]).max().orElse(Double.NaN);
        if (settings.enabled(FrontierParams.ORE_DISTANCE) && settings.get(FrontierParams.ORE_MAX) > settings.get(FrontierParams.ORE_START)
                && near[1] > 20000 && !Double.isNaN(farBest) && farBest <= near[0]) {
            failures.add("ores do not get richer with distance");
        }

        bedrock(level, terrain, settings, report, failures);
    }

    /** Finds a very low island, generates it and checks every bedrock block in it. */
    private static void bedrock(ServerLevel level, IslandTerrain terrain, FrontierSettings settings, StringBuilder report, List<String> failures) {
        int maxTop = (int) settings.get(FrontierParams.BEDROCK_MAX_Y);
        BlockPos low = null;
        search:
        for (int r = 0; r < 20000; r += 48) {
            for (int a = 0; a < 32; a++) {
                double angle = 2 * Math.PI * a / 32;
                int x = (int) (r * Math.cos(angle));
                int z = (int) (r * Math.sin(angle));
                IslandTerrain.Column column = terrain.column(x, z);
                if (column.isLand() && column.interior > 0.8 && column.top < maxTop - 6 && column.top - column.bottom > 24) {
                    low = new BlockPos(x, 0, z);
                    break search;
                }
            }
        }
        if (low == null) {
            report.append("bedrock: no very low island within 20000 blocks\n");
            return;
        }
        int bedrock = 0, deepslate = 0, exposed = 0, fromBelow = 0, touching = 0, aboveLimit = 0;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        int cx = low.getX() >> 4, cz = low.getZ() >> 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                ChunkAccess chunk = level.getChunk(cx + i, cz + j);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                        for (int y = level.getMinBuildHeight(); y <= top; y++) {
                            BlockState state = chunk.getBlockState(pos.set(wx, y, wz));
                            if (state.is(Blocks.DEEPSLATE)) {
                                deepslate++;
                            } else if (state.is(Blocks.BEDROCK)) {
                                bedrock++;
                                minY = Math.min(minY, y);
                                maxY = Math.max(maxY, y);
                                if (top > maxTop + 8) aboveLimit++;
                                for (Direction d : Direction.values()) {
                                    BlockState next = level.getBlockState(pos.set(wx + d.getStepX(), y + d.getStepY(), wz + d.getStepZ()));
                                    if (next.isAir()) exposed++;
                                    if (next.isAir() && d == Direction.DOWN) fromBelow++;
                                    if (next.is(Blocks.BEDROCK)) touching++;
                                }
                                pos.set(wx, y, wz);
                            }
                        }
                    }
                }
            }
        }
        report.append(String.format("bedrock: low island at %s, %d bedrock, %d deepslate (one per %.1f), y %d..%d, %d faces open to air (%d seen from below), %d touching faces, %d in columns above the height limit%n",
                low.toShortString(), bedrock, deepslate, bedrock == 0 ? 0 : (deepslate + bedrock) / (double) bedrock, minY, maxY, exposed, fromBelow, touching, aboveLimit));
        if (settings.enabled(FrontierParams.BEDROCK_UNDERSIDE) && fromBelow == 0) {
            failures.add("no bedrock seen from below with the underside option");
        }
        if (settings.enabled(FrontierParams.BEDROCK_ENABLED) && bedrock == 0) {
            failures.add("no bedrock in a very low island");
        }
        if (settings.get(FrontierParams.BEDROCK_CLUSTER) <= 1 && touching > 0) {
            failures.add("bedrock blocks touch each other");
        }
    }

    /**
     * Surface biomes on a coarse grid around spawn, counted by mod. With another biome mod installed its biomes
     * have to show up somewhere.
     */
    private static void biomes(ServerLevel level, IslandTerrain terrain, StringBuilder report, List<String> failures) {
        Map<String, Integer> byMod = new TreeMap<>();
        Map<String, Integer> byBiome = new TreeMap<>();
        Map<String, Integer> underground = new TreeMap<>();
        for (int x = -BIOME_SURVEY_RADIUS; x <= BIOME_SURVEY_RADIUS; x += BIOME_SURVEY_STEP) {
            for (int z = -BIOME_SURVEY_RADIUS; z <= BIOME_SURVEY_RADIUS; z += BIOME_SURVEY_STEP) {
                int y = terrain != null ? (int) terrain.column(x, z).top : 96;
                Holder<Biome> biome = level.getChunkSource().getGenerator().getBiomeSource()
                        .getNoiseBiome(x >> 2, y >> 2, z >> 2, level.getChunkSource().randomState().sampler());
                String id = biome.unwrapKey().map(key -> key.location().toString()).orElse("unknown");
                if (biome.is(Tags.Biomes.IS_UNDERGROUND)) {
                    underground.merge(id, 1, Integer::sum);
                }
                byMod.merge(id.substring(0, id.indexOf(':')), 1, Integer::sum);
                byBiome.merge(id, 1, Integer::sum);
            }
        }
        report.append("surface biomes by mod: ").append(byMod).append('\n');
        report.append("surface biomes: ").append(byBiome).append('\n');
        if (!underground.isEmpty()) {
            failures.add("cave biomes on the surface: " + underground);
        }
        for (String mod : List.of("biomesoplenty", "terralith", "regions_unexplored")) {
            if (ModList.get().isLoaded(mod) && !byMod.containsKey(mod)) {
                failures.add("no biomes of " + mod + " on the surface");
            }
        }
    }

    /** Chunk generation time of the original terrain, to compare with the island terrain. */
    private static void timeOriginal(ServerLevel level, StringBuilder report) {
        long started = System.nanoTime();
        int chunks = 0;
        for (int distance : DISTANCES) {
            int cx = (int) (distance / Math.sqrt(2)) >> 4;
            for (int i = 0; i < WINDOW_CHUNKS; i++) {
                for (int j = 0; j < WINDOW_CHUNKS; j++) {
                    level.getChunk(cx + i, cx + j);
                    chunks++;
                }
            }
        }
        double elapsed = (System.nanoTime() - started) / 1.0e6;
        report.append(String.format("original terrain: generated %d chunks in %.0f ms (%.1f ms per chunk)%n", chunks, elapsed, elapsed / chunks));
    }

    /**
     * Hash of what the terrain generator itself decides, read from the generator's noise columns. Decorations that
     * spill over chunk borders land in an order that depends on thread timing, in vanilla too, so they are left out.
     */
    private static long terrainHash(ServerLevel level, ChunkAccess chunk) {
        long hash = 7;
        var generator = level.getChunkSource().getGenerator();
        var randomState = level.getChunkSource().randomState();
        for (int x = 0; x < 16; x += 4) {
            for (int z = 0; z < 16; z += 4) {
                var column = generator.getBaseColumn(chunk.getPos().getMinBlockX() + x, chunk.getPos().getMinBlockZ() + z, level, randomState);
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    if (!column.getBlock(y).isAir()) {
                        hash = hash * 31 + y;
                    }
                }
            }
        }
        return hash;
    }

    /** The highest solid height of a column by the terrain density, as the side view of the preview draws it. */
    private static double previewSurface(IslandTerrain terrain, IslandTerrain.Column column) {
        for (int y = (int) Math.ceil(column.top + column.detailAmount + 2); y > column.bottom - 4; y--) {
            if (terrain.density(column, y) > 0) {
                return y;
            }
        }
        return column.top;
    }

    private static void measure(ServerLevel level, ChunkAccess chunk, IslandTerrain terrain, Stats stats) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
                stats.columns++;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                boolean land = false;
                for (int y = level.getMinBuildHeight(); y <= top; y++) {
                    BlockState state = chunk.getBlockState(pos.set(wx, y, wz));
                    if (state.isAir()) continue;
                    boolean ore = state.is(Tags.Blocks.ORES);
                    if (ore || state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)) {
                        stats.rock++;
                        if (ore) stats.ores++;
                        // Coal and iron reach every island height from 40 to 200, so they show the distance effect alone.
                        if (y >= 40 && y <= 200) {
                            stats.bandRock++;
                            if (state.is(Blocks.COAL_ORE) || state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)) {
                                stats.bandOres++;
                            }
                        }
                    }
                    land = true;
                }
                if (land) {
                    stats.landColumns++;
                    IslandTerrain.Column column = terrain.column(wx, wz);
                    if (column.isLand() && column.interior > 0.9) {
                        int surface = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                        stats.tops.add((double) surface);
                        stats.previewErrors.add(Math.abs(previewSurface(terrain, column) - surface));
                    }
                }
            }
        }
    }

    private static final class Stats {
        int columns, landColumns;
        long rock, ores, bandRock, bandOres;
        final List<Double> tops = new ArrayList<>();
        final List<Double> previewErrors = new ArrayList<>();

        double meanTop() {
            return tops.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
        }

        double sdTop() {
            double mean = meanTop();
            return Math.sqrt(tops.stream().mapToDouble(t -> (t - mean) * (t - mean)).average().orElse(Double.NaN));
        }

        double previewError(double quantile) {
            double[] sorted = previewErrors.stream().mapToDouble(Double::doubleValue).sorted().toArray();
            return sorted.length == 0 ? Double.NaN : sorted[(int) Math.min(sorted.length - 1, sorted.length * quantile)];
        }
    }

    private static void waterCheck(ServerLevel level, IslandTerrain terrain,StringBuilder out,List<String> failures) {
        var seen=new java.util.HashSet<String>();
        for(int i=2;i<26 && seen.size()<13;i++) for(int j=-4;j<=4;j++) {
            search: for(int x=i*448-192;x<i*448+192;x+=6) for(int z=j*448-192;z<j*448+192;z+=6) {
                var cell=terrain.waters.sample(x,z);
                if(cell==null || cell.upper()==null) continue;
                var pool=cell.upper();
                String key=pool.kind().name();
                if(seen.contains(key)) break search;
                if(!pool.wet() || pool.spill() || pool.landmark()!=0 || pool.level()-pool.floor()<2) continue;
                var pos=new BlockPos(x,pool.level()-1,z);
                var state=level.getBlockState(pos);
                var below=level.getBlockState(new BlockPos(x,pool.floor(),z));
                if(state.getFluidState().isEmpty() && !state.is(Blocks.ICE) || below.isAir()) continue;
                out.append("watercheck ").append(key).append(" ").append(pos).append(" ").append(state)
                        .append(" ").append(level.getBiome(pos).unwrapKey().orElseThrow().location()).append("\n");
                seen.add(key);
                break search;
            }
        }
        // Locate by the same seed-based plans, then inspect generated blocks, not just the plan.
        var checks=new java.util.HashSet<String>();
        for(int i=2;i<26 && checks.size()<4;i++) for(int j=-4;j<=4 && checks.size()<4;j++) {
            var mid=terrain.waters.sample(i*448,j*448);
            if(mid==null || mid.upper()==null || !(mid.upper().kind().marine() || mid.upper().kind().river())) continue;
            for(int x=i*448-196;x<i*448+196;x++) for(int z=j*448-196;z<j*448+196;z++) {
                var cell=terrain.waters.sample(x,z);
                if(cell==null || cell.upper()==null) continue;
                var p=cell.upper();
                if(p.landmark()!=0 && p.v()==0 && p.u()==(p.landmark()==1?0:4)) {
                    String name=p.landmark()==1?"temple":"ship";
                    if(checks.add(name)) {
                        var at=new BlockPos(x,p.floor()+(p.landmark()==1?3:2),z);
                        if(!(level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)
                                || chest.getLootTable()==null) failures.add("missing loot "+name);
                        out.append("watercheck ").append(name).append(" ").append(at).append(" ").append(level.getBlockState(at)).append("\n");
                    }
                }
                if(cell.lower()==null || !cell.lower().wet() || !p.spill() || !p.wet()) continue;
                String name=p.kind().river()?"cascade":"tier";
                if(checks.contains(name)) continue;
                var at=new BlockPos(x,p.level(),z);
                var base=new BlockPos(x,cell.lower().level(),z);
                if(!level.getFluidState(at).isSource() || !level.getFluidState(base).isSource()) continue;
                if(!level.getBlockState(new BlockPos(x,(p.bottom()+base.getY())/2,z)).isAir()) continue;
                checks.add(name);
                out.append("watercheck ").append(name).append(" ").append(at).append(" to ").append(base).append("\n");
            }
        }
        if(checks.size()!=4) failures.add("landmarks and tiers "+checks);
        if(seen.size()!=13) failures.add("found "+seen.size()+" of 13 water types");
    }
}
