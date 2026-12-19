package com.Apothic0n.StratosphericalExpansion.illustrations;

import com.Apothic0n.StratosphericalExpansion.frontier.bedrock.BedrockPattern;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.TerrainNoises;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * Renders the pictures of the settings screen from the real island terrain with Minecraft block textures: each
 * picture uses the balanced settings with the parameter it explains set low, middle or high. Run with
 * {@code ./gradlew renderIllustrations}; the pictures go to the mod's GUI textures.
 */
public final class RenderIllustrations {
    private static final int W = 320, H = 180;
    private static final long SEED = 20261219L;

    private RenderIllustrations() {}

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out.resolve("illustrations"));
        Files.createDirectories(out.resolve("presets"));
        TerrainNoises noises = noises(SEED);

        // Island size, fragmentation, spacing and density: wide aerial views of far lands with uniform settings.
        aerialSet(out, noises, "island_size", new double[]{90, 320, 1100}, (s, v) -> uniform(s).with(FAR_SIZE, v).with(SPAWN_SIZE, v).with(MIN_SIZE, Math.min(v, 48)));
        aerialSet(out, noises, "fragmentation", new double[]{0, 45, 100}, (s, v) -> uniform(s).with(FRAGMENTATION, v).with(FAR_SIZE, 420).with(SPAWN_SIZE, 420));
        aerialSet(out, noises, "spacing", new double[]{40, 100, 250}, (s, v) -> uniform(s).with(SPACING, v).with(FAR_SIZE, 260).with(SPAWN_SIZE, 260).with(LARGE_ZONE, 0).with(SPACING_GROWTH, 400));
        aerialSet(out, noises, "density", new double[]{40, 100, 190}, (s, v) -> uniform(s).with(ISLAND_FREQUENCY, v).with(HELPER_ISLANDS, v / 2).with(FAR_SIZE, 260).with(SPAWN_SIZE, 260).with(LARGE_ZONE, 0).with(SPACING_GROWTH, 400));
        aerialSet(out, noises, "edges", new double[]{0, 50, 100}, (s, v) -> uniform(s).with(EDGE_ROUGHNESS, v).with(SHAPE, v).with(EROSION, v).with(FAR_SIZE, 380).with(SPAWN_SIZE, 380));

        // Relief and slopes: close views of one large island.
        closeSet(out, noises, "relief", new double[]{0, 45, 100}, (s, v) -> s.with(MOUNTAINS, v).with(ROUGHNESS, v).with(SMOOTHING, 100 - v * 0.6));
        closeSet(out, noises, "slopes", new double[]{0, 50, 100}, (s, v) -> s.with(STEEPNESS, v).with(SMOOTHING, 100 - v).with(EROSION, v * 0.8));

        // Heights between islands and island thickness: side views.
        sideSet(out, noises, "height_diff", new double[]{0, 40, 130}, (s, v) -> uniform(s).with(SPREAD, v).with(NEIGHBOR_DIFF, v).with(HIGH_LOW, v / 2).with(FAR_SIZE, 200).with(SPAWN_SIZE, 200), 2000, 3);
        sideSet(out, noises, "thickness", new double[]{18, 60, 140}, (s, v) -> uniform(s).with(THICKNESS, v).with(UNDERSIDE, v / 1.6).with(FAR_SIZE, 380).with(SPAWN_SIZE, 380), 700, 1.0);

        // Island size changing with distance: the balanced world from spawn outwards.
        distanceStrip(out, noises);

        // Inside the islands.
        for (int i = 0; i < 3; i++) caves(out, i);
        bedrock(out);
        for (int i = 0; i < 3; i++) ores(out, i, new double[]{1, 2.2, 4.5}[i], new String[]{"low", "mid", "high"}[i]);
        oreDistance(out);

        // Presets.
        for (FrontierPresets.Preset preset : FrontierPresets.BUILT_IN) {
            BufferedImage image = preset.settings().isFrontier() ? presetView(noises, preset.settings()) : originalView();
            ImageIO.write(image, "png", out.resolve("presets/" + preset.id() + ".png").toFile());
        }
        FrontierSettings custom = FrontierPresets.BALANCED.settings().with(MOUNTAINS, 90).with(SPREAD, 50).with(FRAGMENTATION, 70).with(SPAWN_SIZE, 900);
        ImageIO.write(presetView(noises, custom), "png", out.resolve("presets/custom.png").toFile());
    }

    private interface Variant {
        FrontierSettings apply(FrontierSettings settings, double value);
    }

    /** Settings where size and spacing do not depend on the distance, so one view shows one value. */
    private static FrontierSettings uniform(FrontierSettings settings) {
        return settings.with(LARGE_ZONE, 6000).with(START_RADIUS, 0).with(START_ISLAND, 64).with(MIN_LAND, 0).with(LARGE_CHANCE, 0);
    }

    private static void aerialSet(Path out, TerrainNoises noises, String name, double[] values, Variant variant) throws IOException {
        String[] suffix = {"low", "mid", "high"};
        for (int i = 0; i < 3; i++) {
            FrontierSettings settings = variant.apply(FrontierPresets.BALANCED.settings(), values[i]);
            IslandTerrain terrain = new IslandTerrain(settings, noises);
            VoxelScene scene = VoxelScene.fromTerrain(terrain, 3200, 3200, 1500, -40, 230, 6, 0);
            VoxelRenderer renderer = new VoxelRenderer(W, H, 35, 48);
            renderer.fit(scene, 0.96);
            renderer.draw(scene);
            ImageIO.write(renderer.image(), "png", out.resolve("illustrations/" + name + "_" + suffix[i] + ".png").toFile());
        }
    }

    /** Close views of one whole island, so relief and slopes are seen together with the island edge. */
    private static void closeSet(Path out, TerrainNoises noises, String name, double[] values, Variant variant) throws IOException {
        String[] suffix = {"low", "mid", "high"};
        for (int i = 0; i < 3; i++) {
            FrontierSettings settings = variant.apply(uniform(FrontierPresets.BALANCED.settings()), values[i])
                    .with(FAR_SIZE, 170).with(SPAWN_SIZE, 170).with(FRAGMENTATION, 0).with(ISLAND_FREQUENCY, 30).with(HELPER_ISLANDS, 0);
            IslandTerrain terrain = new IslandTerrain(settings, noises);
            double[] center = largestIsland(new IslandTerrain(variant.apply(uniform(FrontierPresets.BALANCED.settings()), values[1])
                    .with(FAR_SIZE, 170).with(SPAWN_SIZE, 170).with(FRAGMENTATION, 0).with(ISLAND_FREQUENCY, 30).with(HELPER_ISLANDS, 0), noises), 2000, 2000, 900);
            VoxelScene scene = VoxelScene.fromTerrain(terrain, center[0], center[1], 340, -40, 250, 1, 0.012);
            VoxelRenderer renderer = new VoxelRenderer(W, H, 40, 28);
            renderer.fit(scene, 0.96);
            renderer.draw(scene);
            ImageIO.write(renderer.image(), "png", out.resolve("illustrations/" + name + "_" + suffix[i] + ".png").toFile());
        }
    }

    /** The point with the deepest island interior near a place, used to centre close views on a whole island. */
    private static double[] largestIsland(IslandTerrain terrain, double x0, double z0, int radius) {
        double best = -1;
        double[] center = {x0, z0};
        for (int dx = -radius; dx <= radius; dx += 16) {
            for (int dz = -radius; dz <= radius; dz += 16) {
                IslandTerrain.Column column = terrain.column(x0 + dx, z0 + dz);
                double score = column.presence - Math.hypot(dx, dz) / radius * 0.3;
                if (column.isLand() && score > best) {
                    best = score;
                    center = new double[]{x0 + dx, z0 + dz};
                }
            }
        }
        return center;
    }

    private static void sideSet(Path out, TerrainNoises noises, String name, double[] values, Variant variant, int across, double step) throws IOException {
        String[] suffix = {"low", "mid", "high"};
        for (int i = 0; i < 3; i++) {
            FrontierSettings settings = variant.apply(FrontierPresets.BALANCED.settings(), values[i]);
            IslandTerrain terrain = new IslandTerrain(settings, noises);
            VoxelScene scene = VoxelScene.fromTerrain(terrain, 5000, 5000, across, -64, 256, step, 0.01);
            double scale = W / (double) across * 1.25;
            VoxelRenderer renderer = new VoxelRenderer(W, H, 20, 6);
            renderer.fit(scene, 0.96);
            renderer.draw(scene);
            ImageIO.write(renderer.image(), "png", out.resolve("illustrations/" + name + "_" + suffix[i] + ".png").toFile());
        }
    }

    private static void distanceStrip(Path out, TerrainNoises noises) throws IOException {
        IslandTerrain terrain = new IslandTerrain(FrontierPresets.BALANCED.settings(), noises);
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        double blocksPerPixel = 11000.0 / W;
        IslandTerrain.Column column = new IslandTerrain.Column();
        for (int px = 0; px < W; px++) {
            for (int py = 0; py < H; py++) {
                double x = px * blocksPerPixel - 900, z = (py - H / 2.0) * blocksPerPixel;
                terrain.fill(column, x, z);
                int color = column.isLand() ? VoxelRenderer.mix(0x5F9F45, 0xA8D080, Math.min(1, Math.max(0, (column.top - 60) / 80))) : 0x203458;
                image.setRGB(px, py, 0xFF000000 | color);
            }
        }
        int spawn = (int) (900 / blocksPerPixel);
        for (int py = H / 2 - 3; py <= H / 2 + 3; py++) for (int px = spawn - 3; px <= spawn + 3; px++) image.setRGB(px, py, 0xFFFF3030);
        ImageIO.write(image, "png", out.resolve("illustrations/distance_size.png").toFile());
    }

    /** A wall of stone with cave tunnels, one tunnel picture per cave density. */
    private static void caves(Path out, int level) throws IOException {
        int cols = 40, rows = 22;
        byte[] grid = new byte[cols * rows];
        java.util.Arrays.fill(grid, Materials.STONE);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (r > 14) grid[r * cols + c] = Materials.DEEPSLATE;
        java.util.Random random = new java.util.Random(77 + level);
        int tunnels = new int[]{1, 3, 7}[level];
        double width = new double[]{1.3, 1.8, 2.4}[level];
        for (int t = 0; t < tunnels; t++) {
            double x = random.nextInt(cols), y = 4 + random.nextInt(rows - 8), angle = random.nextDouble() * Math.PI * 2;
            for (int s = 0; s < 70; s++) {
                angle += (random.nextDouble() - 0.5) * 0.6;
                x += Math.cos(angle) * 0.8;
                y += Math.sin(angle) * 0.35;
                for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
                    if ((c - x) * (c - x) + (r - y) * (r - y) * 2 < width * width) grid[r * cols + c] = Materials.SKY;
                }
            }
        }
        drawGrid(out.resolve("illustrations/caves_" + new String[]{"low", "mid", "high"}[level] + ".png"), grid, cols, rows);
    }

    /** A cut through a very low island with the real bedrock pattern in the middle of its deepslate. */
    private static void bedrock(Path out) throws IOException {
        int cols = 40, rows = 22;
        byte[] grid = new byte[cols * rows];
        BedrockPattern pattern = BedrockPattern.of(FrontierPresets.BALANCED.settings(), SEED);
        for (int c = 0; c < cols; c++) {
            double edge = Math.min(c, cols - 1 - c);
            int top = 2 + (int) Math.max(0, 3 - edge);
            int bottom = rows - 1 - (int) Math.max(0, (5 - edge) * 1.6);
            for (int r = 0; r < rows; r++) {
                byte block = Materials.SKY;
                if (r >= top && r <= bottom) {
                    int depth = r - top;
                    block = depth == 0 ? Materials.GRASS : depth < 3 ? Materials.DIRT : r < 6 ? Materials.STONE : Materials.DEEPSLATE;
                    int y = -r;
                    if (block == Materials.DEEPSLATE && depth > 3 && bottom - r > 3
                            && pattern.inBand(-bottom, -top - 3, y) && pattern.isBedrock(c, y, 0)) {
                        block = Materials.BEDROCK;
                    }
                }
                grid[r * cols + c] = block;
            }
        }
        drawGrid(out.resolve("illustrations/bedrock.png"), grid, cols, rows);
    }

    /** A rock wall with ore blocks at three ore multipliers. */
    private static void ores(Path out, int index, double multiplier, String suffix) throws IOException {
        int cols = 40, rows = 22;
        byte[] grid = new byte[cols * rows];
        byte[] stoneOres = {Materials.COAL, Materials.IRON, Materials.COPPER, Materials.GOLD, Materials.REDSTONE, Materials.LAPIS, Materials.EMERALD};
        byte[] deepOres = {Materials.DEEP_COAL, Materials.DEEP_IRON, Materials.DEEP_GOLD, Materials.DEEP_REDSTONE, Materials.DEEP_LAPIS, Materials.DEEP_DIAMOND};
        java.util.Random random = new java.util.Random(5);
        for (int i = 0; i < grid.length; i++) grid[i] = i / cols > 12 ? Materials.DEEPSLATE : Materials.STONE;
        int veins = (int) Math.round(7 * multiplier);
        for (int v = 0; v < veins; v++) {
            int c = random.nextInt(cols), r = random.nextInt(rows);
            boolean deep = r > 12;
            byte ore = deep ? deepOres[random.nextInt(deepOres.length)] : stoneOres[random.nextInt(stoneOres.length)];
            int size = 2 + random.nextInt(4);
            for (int k = 0; k < size; k++) {
                int cc = c + random.nextInt(3) - 1, rr = r + random.nextInt(3) - 1;
                if (cc >= 0 && rr >= 0 && cc < cols && rr < rows) grid[rr * cols + cc] = ore;
            }
        }
        drawGrid(out.resolve("illustrations/ore_amount_" + suffix + ".png"), grid, cols, rows);
    }

    /** Islands shrinking and ores growing from spawn outwards, as three cuts side by side. */
    private static void oreDistance(Path out) throws IOException {
        int cols = 40, rows = 22;
        byte[] grid = new byte[cols * rows];
        java.util.Random random = new java.util.Random(11);
        byte[] ores = {Materials.COAL, Materials.IRON, Materials.GOLD, Materials.REDSTONE, Materials.LAPIS, Materials.DIAMOND, Materials.COPPER};
        int[][] islands = {{0, 13, 3, 20}, {15, 26, 6, 16}, {30, 37, 8, 13}};
        java.util.Arrays.fill(grid, Materials.SKY);
        for (int k = 0; k < islands.length; k++) {
            int[] island = islands[k];
            double chance = new double[]{0.06, 0.13, 0.26}[k];
            for (int c = island[0]; c <= island[1]; c++) {
                for (int r = island[2]; r <= island[3]; r++) {
                    int depth = r - island[2];
                    double edge = Math.min(c - island[0], island[1] - c);
                    if (r > island[3] - Math.max(0, 3 - edge) * 2) continue;
                    byte block = depth == 0 ? Materials.GRASS : depth < 2 ? Materials.DIRT : Materials.STONE;
                    if (block == Materials.STONE && random.nextDouble() < chance) block = ores[random.nextInt(ores.length)];
                    grid[r * cols + c] = block;
                }
            }
        }
        drawGrid(out.resolve("illustrations/ore_distance.png"), grid, cols, rows);
    }

    private static void drawGrid(Path file, byte[] grid, int cols, int rows) throws IOException {
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        int cell = W / cols;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                byte block = grid[r * cols + c];
                for (int py = 0; py < cell; py++) {
                    for (int px = 0; px < cell; px++) {
                        int x = c * cell + px, y = r * cell + py;
                        if (y >= H) continue;
                        int color = block == Materials.SKY ? 0xFF000000 | VoxelRenderer.mix(0x78A7FF, 0xC3D9FF, y / (double) H)
                                : Materials.sample(block, 1, (px + 0.5) / cell, (py + 0.5) / cell);
                        image.setRGB(x, y, color);
                    }
                }
            }
        }
        ImageIO.write(image, "png", file.toFile());
    }

    /** A wide view of a preset around spawn, with the start continent in the middle. */
    private static BufferedImage presetView(TerrainNoises noises, FrontierSettings settings) {
        IslandTerrain terrain = new IslandTerrain(settings, noises);
        VoxelScene scene = VoxelScene.fromTerrain(terrain, 0, 0, 9000, -64, 256, 16, 0);
        VoxelRenderer renderer = new VoxelRenderer(W, H, 38, 42);
        renderer.fit(scene, 0.98);
        renderer.draw(scene);
        return renderer.image();
    }

    /** The original generation: the mod's original density built on the End terrain noise. */
    private static BufferedImage originalView() {
        OriginalNoise noise = new OriginalNoise(new LegacyRandomSource(SEED));
        double step = 4;
        int across = 640;
        VoxelScene scene = new VoxelScene((int) (across / step), (int) (320 / step), (int) (across / step), 0, 0, -64, step);
        for (int x = 0; x < scene.sizeX; x++) {
            for (int z = 0; z < scene.sizeZ; z++) {
                int depth = 0;
                for (int y = scene.sizeY - 1; y >= 0; y--) {
                    int bx = (int) (x * step), by = (int) scene.worldY(y), bz = (int) (z * step);
                    double n = noise.compute(bx, by, bz);
                    double g1 = clamp((by + 64) / 48.0, 0, 1) * 0.8;
                    double g2 = 1 - 0.26 * clamp((by - 128) / 127.0, 0, 1);
                    double density = -0.32 + g1 * (0.234375 - 23.457 + g2 * (23.4375 + n));
                    if (density <= 0) {
                        depth = 0;
                        continue;
                    }
                    scene.set(x, y, z, depth == 0 ? Materials.GRASS : depth == 1 ? Materials.DIRT : by < 32 ? Materials.DEEPSLATE : Materials.STONE);
                    depth++;
                }
            }
        }
        VoxelRenderer renderer = new VoxelRenderer(W, H, 38, 22);
        renderer.fit(scene, 0.96);
        renderer.draw(scene);
        return renderer.image();
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    private static TerrainNoises noises(long seed) {
        PositionalRandomFactory random = new LegacyRandomSource(seed).forkPositional();
        return new TerrainNoises(key -> NormalNoise.create(random.fromHashOf(key.resourceKey.location()), parameters(key)));
    }

    private static NormalNoise.NoiseParameters parameters(TerrainNoises.Key key) {
        String path = "/data/strato/worldgen/noise/frontier/" + key.name().toLowerCase() + ".json";
        try (InputStream stream = RenderIllustrations.class.getResourceAsStream(path)) {
            JsonObject json = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            DoubleArrayList amplitudes = new DoubleArrayList();
            json.getAsJsonArray("amplitudes").forEach(value -> amplitudes.add(value.getAsDouble()));
            return new NormalNoise.NoiseParameters(json.get("firstOctave").getAsInt(), amplitudes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
