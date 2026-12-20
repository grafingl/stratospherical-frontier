package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.TerrainNoises.Key;
import net.minecraft.util.Mth;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * Floating islands of the Nether. Like the overworld islands they are a horizontal field with land wherever it
 * rises above a threshold, getting smaller and sparser with distance from the Nether origin, with a solid start
 * island there. Inside, the vanilla Nether cave noise hollows the rock, so biomes, lava pockets and the feel of
 * the Nether stay; an optional bedrock ceiling and floor close the dimension as in vanilla.
 */
public final class NetherIslands {
    private static final double DENSITY_PER_BLOCK = 1.0 / 8.0;
    /** The Nether reads the overworld noises this many noise units away, so the two dimensions do not mirror each other. */
    private static final double OFFSET = 527.31;

    /**
     * Fixed scales of the island field layers in blocks, blended by the local island size. Sampling at fixed scales
     * keeps the field smooth: dividing coordinates by a scale that changes with distance would stretch the noise.
     */
    private static final double[] LAYER_SCALES = {260, 110, 46};
    private static final Key[] LAYER_KEYS = {Key.MEDIUM, Key.SMALL, Key.TINY};
    /** One bump of the island field is this many island sizes across. */
    private static final double FIELD_SCALE_PER_SIZE = 1.1;
    private static final double LAYER_BANDWIDTH = 1.3;
    private static final double EDGE_SCALE = 15;
    private static final double EDGE_WEIGHT = 0.3;
    private static final double WARP_SCALE = 120;
    private static final double WARP_PER_SIZE = 0.35;
    /** How much field above the threshold turns an island edge into its full thickness. */
    private static final double EDGE_WIDTH = 0.6;
    /** Field above the threshold held at the middle of the start island: twice what full thickness needs. */
    private static final double START_FIELD = 2 * EDGE_WIDTH;
    private static final double START_BOOST = 2.6;
    private static final double START_FALLOFF = 10;
    private static final double START_SOLID_BIAS = 1.2;
    private static final double START_CARVER_MARGIN = 16;
    private static final double START_EDGE_INNER = 0.55;
    private static final double START_EDGE_OUTER = 1.2;

    private static final double HEIGHT_SCALE = 380;
    private static final double THICKNESS_SCALE = 160;
    private static final double THICKNESS_VARIATION = 0.3;
    private static final double HILL_SCALE = 36;
    private static final double HILL_HEIGHT = 7;
    private static final double UNDERSIDE_SCALE = 18;
    private static final double UNDERSIDE_DEPTH = 9;
    private static final double DETAIL_SCALE_XZ = 22;
    private static final double DETAIL_SCALE_Y = 14;
    private static final double DETAIL_WEIGHT = 0.35;
    /** Added to the cave noise inside islands when caves are at 0%: high enough to fill nearly every cave. */
    private static final double SOLID_CAVE_BIAS = 1.6;

    private static final int LOWEST_BOTTOM = 2;
    private static final int HIGHEST_TOP = 116;
    private static final double CEILING_Y = 122;
    private static final double FLOOR_Y = 5;
    private static final double SHELL_SCALE = 28;
    private static final double SHELL_VARIATION = 3;

    private final TerrainNoises noises;
    private final double startRadius, islandSize, farSize, shrinkDistance, coverage, farCoverage;
    private final double meanHeight, heightSpread, thickness, roughness, caveBias;
    private final double carverShare;
    private final boolean ceiling, floor;

    /** Shape of one column, reused across calls to avoid allocation. */
    public static final class Column {
        public int x, z;
        public boolean land;
        /** 0 at and beyond the island edge, 1 well inside. */
        public double shape;
        /** 1 on the start island, fading to 0 around it. */
        public double start;
        public double top, bottom;
    }

    public NetherIslands(FrontierSettings settings, TerrainNoises noises) {
        this.noises = noises;
        this.startRadius = settings.get(NETHER_START_SIZE) / 2;
        this.islandSize = settings.get(NETHER_ISLAND_SIZE);
        this.farSize = settings.get(NETHER_FAR_SIZE);
        this.shrinkDistance = settings.get(NETHER_SHRINK_DISTANCE);
        this.coverage = settings.fraction(NETHER_COVERAGE);
        this.farCoverage = settings.fraction(NETHER_FAR_COVERAGE);
        this.meanHeight = settings.get(NETHER_MEAN_HEIGHT);
        this.heightSpread = settings.get(NETHER_HEIGHT_SPREAD);
        this.thickness = settings.get(NETHER_THICKNESS);
        this.roughness = settings.fraction(NETHER_ROUGHNESS);
        this.caveBias = (1 - settings.fraction(NETHER_CAVES)) * SOLID_CAVE_BIAS;
        this.carverShare = settings.fraction(NETHER_CAVES);
        this.ceiling = settings.enabled(NETHER_CEILING);
        this.floor = settings.enabled(NETHER_FLOOR);
    }

    /** Share of the vanilla Nether cave carvers kept: carvers made for a solid Nether would shred thin islands. */
    public double carverShare() {
        return carverShare;
    }

    /** Whether a point is on the start island or close to it, where no carver cuts, so the first portal stands on rock. */
    public boolean isNearStartIsland(int x, int z) {
        double distance = Math.sqrt((double) x * x + (double) z * z);
        return distance < startRadius * START_EDGE_OUTER + START_CARVER_MARGIN;
    }

    /** 0 at the origin, approaching 1 far away. */
    public double progress(double distance) {
        double u = distance / shrinkDistance;
        return 1 - Math.exp(-u * u);
    }

    public void fill(Column column, int x, int z) {
        column.x = x;
        column.z = z;
        double distance = Math.sqrt((double) x * x + (double) z * z);
        double t = progress(distance);
        double size = islandSize * Math.pow(farSize / islandSize, t);
        double cover = Mth.lerp(t, coverage, farCoverage);
        double wx = x + size * WARP_PER_SIZE * sample(Key.WARP_X, x, z, WARP_SCALE);
        double wz = z + size * WARP_PER_SIZE * sample(Key.WARP_Z, x, z, WARP_SCALE);
        double field = field(wx, wz, size * FIELD_SCALE_PER_SIZE);
        double start = IslandTerrain.smoothstep(startRadius * START_EDGE_OUTER, startRadius * START_EDGE_INNER, distance);
        double threshold = IslandTerrain.inverseNormal(1 - cover);
        // The start island is always there: at its middle the field is held well above the threshold.
        field = Math.max(field + START_BOOST * start, threshold + START_FIELD * start - START_FALLOFF * (1 - start));
        double edge = field - threshold;
        // Thickness goes to zero at the island edge, so the density stays continuous into the empty space around it.
        double shape = Math.sqrt(Mth.clamp(edge / EDGE_WIDTH, 0, 1));
        column.land = edge > 0;
        column.shape = shape;
        column.start = start;
        double top = meanHeight + heightSpread * sample(Key.HEIGHT, x, z, HEIGHT_SCALE)
                + roughness * HILL_HEIGHT * shape * sample(Key.RELIEF, x, z, HILL_SCALE);
        double depth = thickness * shape * (1 + THICKNESS_VARIATION * sample(Key.THICKNESS, x, z, THICKNESS_SCALE))
                + roughness * UNDERSIDE_DEPTH * shape * Math.abs(sample(Key.UNDERSIDE, x, z, UNDERSIDE_SCALE));
        top = Mth.clamp(top, LOWEST_BOTTOM, HIGHEST_TOP);
        column.top = top;
        column.bottom = Math.max(LOWEST_BOTTOM, top - depth);
    }

    /** Island field with a standard deviation of about 1, its bumps about {@code scale} blocks across. */
    private double field(double x, double z, double scale) {
        double sum = 0;
        double squares = 0;
        for (int i = 0; i < LAYER_SCALES.length; i++) {
            double weight = Math.max(0, 1 - Math.abs(Math.log(scale / LAYER_SCALES[i]) / Math.log(2)) / LAYER_BANDWIDTH);
            if (weight > 0) {
                sum += weight * sample(LAYER_KEYS[i], x, z, LAYER_SCALES[i]);
                squares += weight * weight;
            }
        }
        if (squares == 0) {
            int nearest = scale > LAYER_SCALES[0] ? 0 : LAYER_SCALES.length - 1;
            sum = sample(LAYER_KEYS[nearest], x, z, LAYER_SCALES[nearest]);
            squares = 1;
        }
        double main = sum / Math.sqrt(squares);
        return (main + EDGE_WEIGHT * sample(Key.ISLET, x, z, EDGE_SCALE)) / Math.sqrt(1 + EDGE_WEIGHT * EDGE_WEIGHT);
    }

    /** A noise at a fixed scale in blocks, read away from where the overworld reads it. */
    private double sample(Key key, double x, double z, double scale) {
        return noises.sample2d(key, x / scale + OFFSET, z / scale + OFFSET);
    }

    /**
     * Density at a height of a filled column. {@code caveNoise} is the vanilla Nether cave noise at this point,
     * positive in rock.
     */
    public double density(Column column, int y, double caveNoise) {
        double inside = Math.min(column.top - y, y - column.bottom) * DENSITY_PER_BLOCK;
        if (column.shape > 0) {
            inside += column.shape * roughness * DETAIL_WEIGHT * noises.sample3d(Key.DETAIL,
                    column.x / DETAIL_SCALE_XZ + OFFSET, y / DETAIL_SCALE_Y, column.z / DETAIL_SCALE_XZ + OFFSET);
        }
        // The start island keeps most of its rock, so the first portal has solid ground around it.
        double density = Math.min(inside, caveNoise + caveBias + START_SOLID_BIAS * column.start);
        if (ceiling || floor) {
            // Bounded, so the top and bottom layers stay closed everywhere.
            double shell = SHELL_VARIATION * Mth.clamp(sample(Key.VARIATION, column.x, column.z, SHELL_SCALE), -1, 1);
            if (ceiling) {
                density = Math.max(density, (y - (CEILING_Y + shell)) * DENSITY_PER_BLOCK);
            }
            if (floor) {
                density = Math.max(density, (FLOOR_Y + shell - y) * DENSITY_PER_BLOCK);
            }
        }
        return density;
    }
}
