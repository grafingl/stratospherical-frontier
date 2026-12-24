package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import com.Apothic0n.StratosphericalExpansion.frontier.bedrock.BedrockPattern;
import com.Apothic0n.StratosphericalExpansion.frontier.ore.OreScaling;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.function.BooleanSupplier;

/**
 * Draws preview pictures from the real island terrain: a map from above, a vertical slice, a cut through the
 * island layers with bedrock and an estimate of the ores, and the height field for the 3D view. Runs off the
 * render thread; every loop asks whether the request is still wanted, so a newer one can take over at once.
 */
public final class PreviewRenderer {
    public static final int WORLD_BOTTOM = -64;
    public static final int WORLD_HEIGHT = 320;
    private static final int SKY = 0xFF9FC5FF;
    private static final int VOID = 0xFF1B2A44;
    private static final int DIRT = 0xFF866043;
    private static final int STONE = 0xFF7D7D7D;
    private static final int DEEPSLATE = 0xFF4D4D52;
    private static final int BEDROCK = 0xFF1E1E1E;
    private static final int SNOW = 0xFFF0F6F8;
    /** Height where most biomes switch from deepslate to stone. */
    private static final int STONE_LINE = 32;
    /** Rock between bedrock and the air above it, as in the world. */
    private static final int BEDROCK_SURFACE_MARGIN = 3;
    private static final int LAND_SEARCH = 2000;
    private static final int CROP_MARGIN = 8;
    private static final int MIN_CROP_ROWS = 64;

    /** Ores drawn in the cut, with roughly how many ore blocks per stone block a vanilla world has. */
    private static final OreLook[] ORES = {
            new OreLook("coal", 0xFF262626, 0.0090), new OreLook("iron", 0xFFD8AF93, 0.0060),
            new OreLook("copper", 0xFFE0734F, 0.0040), new OreLook("gold", 0xFFFCEE4B, 0.0012),
            new OreLook("redstone", 0xFFFF2020, 0.0020), new OreLook("lapis", 0xFF1D5ACD, 0.0008),
            new OreLook("diamond", 0xFF5DECF5, 0.0005), new OreLook("emerald", 0xFF17DD62, 0.0003)};

    private record OreLook(String name, int color, double share) {}

    private PreviewRenderer() {}

    /** The map seen from above: island tops coloured by biome and lit from the north-west. */
    public static PreviewImage top(PreviewWorld world, PreviewRequest request, BooleanSupplier cancelled) {
        IslandTerrain terrain = world.terrain();
        int size = request.width();
        int rows = request.height();
        int[] pixels = new int[size * rows];
        double[] tops = new double[size * rows];
        boolean[] land = new boolean[size * rows];
        IslandTerrain.Column column = new IslandTerrain.Column();
        for (int j = 0; j < rows; j++) {
            if (cancelled.getAsBoolean()) return null;
            for (int i = 0; i < size; i++) {
                terrain.fill(column, request.worldX(i), request.worldZ(j));
                int index = j * size + i;
                land[index] = column.isLand();
                tops[index] = surfaceHeight(column);
                if (land[index]) {
                    pixels[index] = surfaceColor(world, column);
                }
            }
        }
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < size; i++) {
                int index = j * size + i;
                if (!land[index]) {
                    pixels[index] = VOID;
                    continue;
                }
                double west = i > 0 && land[index - 1] ? tops[index - 1] : tops[index] - 6;
                double north = j > 0 && land[index - size] ? tops[index - size] : tops[index] - 6;
                double light = 1 + Mth.clamp((tops[index] - west + tops[index] - north) / (request.blocksPerPixel() * 6), -0.35, 0.3);
                pixels[index] = shade(pixels[index], light * (0.85 + tops[index] / 900));
            }
        }
        return new PreviewImage(size, rows, pixels, request, 0);
    }

    /** A vertical slice along the x axis through the view centre, from the bottom to the top of the world. */
    public static PreviewImage side(PreviewWorld world, PreviewRequest request, BooleanSupplier cancelled) {
        IslandTerrain terrain = world.terrain();
        int width = request.width();
        int height = WORLD_HEIGHT / 2;
        int[] pixels = new int[width * height];
        IslandTerrain.Column column = new IslandTerrain.Column();
        for (int i = 0; i < width; i++) {
            if (cancelled.getAsBoolean()) return null;
            terrain.fill(column, request.worldX(i), request.centerZ());
            int depth = 0;
            for (int row = 0; row < height; row++) {
                int y = WORLD_BOTTOM + WORLD_HEIGHT - 1 - row * 2;
                boolean solid = terrain.density(column, y) > 0;
                if (!solid) {
                    depth = 0;
                    pixels[row * width + i] = column.water!=null || column.shape!=null ? liquid(column,y) : world.settings().enabled(com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.CAVE_LAKES) && column.cavern() && y > column.caveFloor && y <= column.lake
                            && y < column.caveRoof ? 0xFF387EAD : SKY;
                    continue;
                }
                pixels[row * width + i] = depth == 0 ? surfaceColor(world, column) : depth < 2 ? DIRT : y < STONE_LINE ? DEEPSLATE : STONE;
                depth++;
            }
        }
        return new PreviewImage(width, height, pixels, request, WORLD_BOTTOM + WORLD_HEIGHT - 1);
    }

    /**
     * The inside of the islands, one block per pixel, in two windows: one at the spawn and one at the chosen distance,
     * so ore concentration and bedrock can be compared. The ores are an estimate from the ore settings.
     */
    public static PreviewImage section(PreviewWorld world, PreviewRequest request, BooleanSupplier cancelled) {
        int window = request.width() / 2;
        int width = window * 2;
        int[] pixels = new int[width * WORLD_HEIGHT];
        double[] spawn = nearestLand(world.terrain(), 0, 0);
        double[] far = nearestLand(world.terrain(), request.sectionDistance(), 0);
        drawSection(world, spawn[0], spawn[1], window, pixels, width, 0, cancelled);
        drawSection(world, far[0], far[1], window, pixels, width, window, cancelled);
        if (cancelled.getAsBoolean()) return null;
        int first = WORLD_HEIGHT, last = 0;
        for (int row = 0; row < WORLD_HEIGHT; row++) {
            for (int i = 0; i < width; i++) {
                if (pixels[row * width + i] != SKY) {
                    first = Math.min(first, row);
                    last = Math.max(last, row);
                    break;
                }
            }
        }
        if (first > last) {
            first = WORLD_HEIGHT / 3;
            last = WORLD_HEIGHT * 2 / 3;
        }
        int top = Math.max(0, first - CROP_MARGIN);
        int bottom = Math.min(WORLD_HEIGHT - 1, Math.max(last + CROP_MARGIN, top + MIN_CROP_ROWS));
        int rows = bottom - top + 1;
        int[] cropped = new int[width * rows];
        System.arraycopy(pixels, top * width, cropped, 0, width * rows);
        for (int y = 0; y < rows; y++) {
            cropped[y * width + window] = 0xFFFFFFFF;
        }
        return new PreviewImage(width, rows, cropped, request, WORLD_BOTTOM + WORLD_HEIGHT - 1 - top);
    }

    /** The middle of the nearest island interior around a point, so a cut never falls into a gap. */
    private static double[] nearestLand(IslandTerrain terrain, double x, double z) {
        for (int r = 0; r <= LAND_SEARCH; r += 16) {
            int points = Math.max(1, r / 8);
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                double px = x + r * Math.cos(angle), pz = z + r * Math.sin(angle);
                IslandTerrain.Column column = terrain.column(px, pz);
                if (column.isLand() && column.interior > 0.7) {
                    return new double[]{px, pz};
                }
            }
        }
        return new double[]{x, z};
    }

    private static void drawSection(PreviewWorld world, double centerX, double z, int window, int[] pixels, int width, int offset, BooleanSupplier cancelled) {
        IslandTerrain terrain = world.terrain();
        FrontierSettings settings = world.settings();
        BedrockPattern bedrock = world.bedrock();
        double oreMultiplier = OreScaling.distanceMultiplier(settings, Math.hypot(centerX, z));
        int bedrockTop = (int) settings.get(FrontierParams.BEDROCK_MAX_Y);
        IslandTerrain.Column column = new IslandTerrain.Column();
        boolean[] solid = new boolean[WORLD_HEIGHT];
        for (int i = 0; i < window; i++) {
            if (cancelled.getAsBoolean()) return;
            int x = (int) Math.round(centerX - window / 2.0 + i);
            terrain.fill(column, x, z);
            for (int y = 0; y < WORLD_HEIGHT; y++) {
                solid[y] = terrain.density(column, WORLD_BOTTOM + y) > 0;
            }
            int above = 0;
            for (int y = WORLD_HEIGHT - 1; y >= 0; y--) {
                int index = (WORLD_HEIGHT - 1 - y) * width + offset + i;
                if (!solid[y]) {
                    above = 0;
                    pixels[index] = liquid(column,WORLD_BOTTOM+y);
                    continue;
                }
                above++;
                int worldY = WORLD_BOTTOM + y;
                int color = above == 1 ? surfaceColor(world, column) : above < 4 ? DIRT : worldY < STONE_LINE ? DEEPSLATE : STONE;
                if (above >= 4) {
                    if (bedrock != null && worldY <= 0 && isBedrock(bedrock, solid, y, above, bedrockTop, x, worldY, (int) Math.round(z))) {
                        color = BEDROCK;
                    } else {
                        color = ore(settings, oreMultiplier, x, worldY, (int) Math.round(z), color);
                    }
                }
                pixels[index] = color;
            }
        }
    }

    private static boolean isBedrock(BedrockPattern bedrock, boolean[] solid, int y, int depthAbove, int bedrockTop, int x, int worldY, int z) {
        int top = y + depthAbove - 1;
        int bottom = y;
        while (bottom > 0 && solid[bottom - 1]) bottom--;
        int depthBelow = y - bottom + 1;
        if (depthAbove <= BEDROCK_SURFACE_MARGIN || WORLD_BOTTOM + top > bedrockTop) {
            return false;
        }
        if (bedrock.onUnderside(depthBelow)) {
            return bedrock.isBedrock(x, worldY, z);
        }
        if (depthBelow <= BEDROCK_SURFACE_MARGIN) {
            return false;
        }
        int deepslateTop = Math.min(WORLD_BOTTOM + top - BEDROCK_SURFACE_MARGIN, STONE_LINE);
        return bedrock.inBand(WORLD_BOTTOM + bottom, deepslateTop, worldY) && bedrock.isBedrock(x, worldY, z);
    }

    private static int ore(FrontierSettings settings, double multiplier, int x, int y, int z, int rock) {
        double roll = hash(x, y, z);
        for (OreLook look : ORES) {
            FrontierParams.OreParams params = FrontierParams.vanillaOre(look.name()).orElseThrow();
            boolean custom = settings.enabled(params.customY());
            double low = custom ? settings.get(params.minY()) : params.minY().defaultValue();
            double high = custom ? settings.get(params.maxY()) : params.maxY().defaultValue();
            if (y < Math.min(low, high) || y > Math.max(low, high)) continue;
            double middle = (low + high) / 2;
            double weight = custom && settings.enabled(FrontierParams.ORE_UNIFORM) ? 0.5 : 1 - Math.abs(y - middle) / Math.max(1, Math.abs(high - low) / 2);
            double chance = look.share() * 2 * weight * multiplier * settings.fraction(params.frequency()) * settings.fraction(params.size());
            if (roll < chance) {
                return look.color();
            }
            roll -= chance;
        }
        return rock;
    }

    /** Height field for the 3D view: one cell per sample, with its top, bottom and surface colour. */
    public static PreviewImage heightField(PreviewWorld world, PreviewRequest request, BooleanSupplier cancelled) {
        IslandTerrain terrain = world.terrain();
        int size = request.width();
        int[] colors = new int[size * size];
        float[] tops = new float[size * size];
        float[] bottoms = new float[size * size];
        float[] lowerTops = new float[size * size];
        float[] lowerBottoms = new float[size * size];
        IslandTerrain.Column column = new IslandTerrain.Column();
        for (int j = 0; j < size; j++) {
            if (cancelled.getAsBoolean()) return null;
            for (int i = 0; i < size; i++) {
                terrain.fill(column, request.worldX(i), request.worldZ(j));
                int index = j * size + i;
                lowerTops[index] = column.hasLower() ? (column.water!=null ? column.water.lower().surface() : (float) column.lowerTop) : Float.NaN;
                lowerBottoms[index] = (float) column.lowerBottom;
                if (column.isLand()) {
                    colors[index] = surfaceColor(world, column);
                    tops[index] = (float) surfaceHeight(column);
                    bottoms[index] = (float) column.bottom;
                } else {
                    tops[index] = Float.NaN;
                }
            }
        }
        return new PreviewImage(size, size, colors, request, 0, tops, bottoms, lowerTops, lowerBottoms);
    }

    private static com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters.Pool pool(IslandTerrain.Column c) {
        return c.water==null?null:c.water.upper()!=null?c.water.upper():c.water.lower();
    }

    private static double surfaceHeight(IslandTerrain.Column c) {
        if(c.shape!=null && (c.shape.lava() || c.shape.lake())) return c.shape.level();
        var p=pool(c);
        return p==null?c.top:p.surface();
    }

    private static int liquid(IslandTerrain.Column c,int y) {
        if(c.shape!=null && (c.shape.lava() || c.shape.lake()) && y<=c.shape.level() && y>c.shape.top()) return c.shape.color();
        if(c.water==null) return SKY;
        var p=pool(c);
        if(p==null) return SKY;
        if(y<=p.floor()) p=c.water.lower();
        if(p==null || y<=p.floor() || y>p.level()) return SKY;
        return p.vault()?0xff3087cb:p.color();
    }

    private static int surfaceColor(PreviewWorld world, IslandTerrain.Column column) {
        if(column.shape!=null && column.shape.land()) return column.shape.color();
        if(pool(column)!=null) return pool(column).color();
        if (column.top > 160) {
            return SNOW;
        }
        int x = (int) column.x, z = (int) column.z;
        Holder<Biome> biome = world.biome(x, (int) column.top, z);
        if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BEACH)) return 0xFFDBCFA3;
        if (biome.is(BiomeTags.IS_BADLANDS)) return 0xFFB9653A;
        if (biome.is(Biomes.CHERRY_GROVE)) return 0xFFE8A6C6;
        if (biome.is(Biomes.MUSHROOM_FIELDS)) return 0xFF6F6265;
        if (biome.is(Biomes.STONY_PEAKS) || biome.is(Biomes.STONY_SHORE)) return 0xFF8A8A8A;
        if (biome.value().coldEnoughToSnow(new net.minecraft.core.BlockPos(x, (int) column.top, z))) return SNOW;
        return 0xFF000000 | biome.value().getGrassColor(x, z);
    }

    private static int shade(int argb, double light) {
        int r = (int) Mth.clamp(((argb >> 16) & 0xFF) * light, 0, 255);
        int g = (int) Mth.clamp(((argb >> 8) & 0xFF) * light, 0, 255);
        int b = (int) Mth.clamp((argb & 0xFF) * light, 0, 255);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static double hash(int x, int y, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return ((h ^ (h >>> 33)) >>> 11) * 0x1.0p-53;
    }
}
