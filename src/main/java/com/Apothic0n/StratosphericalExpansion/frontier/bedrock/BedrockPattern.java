package com.Apothic0n.StratosphericalExpansion.frontier.bedrock;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * Where bedrock goes inside the deepslate band, from the world seed and the block position alone.
 * <p>
 * Every block gets a hash. A block is a candidate when its hash is below a threshold, and a seed when no face
 * neighbour is a candidate with a higher hash, so two seeds never touch. With every block a candidate one block
 * in seven would be a seed; the threshold is chosen so one qualifying block in {@code interval} becomes
 * bedrock. Larger groups grow from a seed along one direction picked by its hash.
 */
public final class BedrockPattern {
    private static final int REGION_SIZE = 48;
    private static final int MIN_BAND_SPAN = 4;
    private static final double MIN_BAND_HALF_WIDTH = 1.5;
    private static final double BAND_HALF_WIDTH = 0.2;
    private static final Direction[] DIRECTIONS = Direction.values();

    private final long seed;
    private final int maxIslandTop;
    private final double position;
    private final double coverage;
    private final double minInterval;
    private final double maxInterval;
    private final int maxCluster;
    private final boolean underside;

    private BedrockPattern(long seed, FrontierSettings settings) {
        this.seed = seed;
        this.maxIslandTop = (int) settings.get(BEDROCK_MAX_Y);
        this.position = settings.fraction(BEDROCK_POSITION);
        this.coverage = settings.fraction(BEDROCK_DENSITY);
        double low = settings.get(BEDROCK_INTERVAL_MIN);
        double high = settings.get(BEDROCK_INTERVAL_MAX);
        this.minInterval = Math.min(low, high);
        this.maxInterval = Math.max(low, high);
        this.maxCluster = (int) settings.get(BEDROCK_CLUSTER);
        this.underside = settings.enabled(BEDROCK_UNDERSIDE);
    }

    @Nullable
    public static BedrockPattern of(FrontierSettings settings, long seed) {
        if (!settings.enabled(BEDROCK_ENABLED) || settings.get(BEDROCK_DENSITY) <= 0) {
            return null;
        }
        return new BedrockPattern(seed, settings);
    }

    public int maxIslandTop() {
        return maxIslandTop;
    }

    /** Whether a height lies in the middle part of a deepslate layer running from bottom to top. */
    public boolean inBand(int bottom, int top, int y) {
        int span = top - bottom;
        if (span < MIN_BAND_SPAN) {
            return false;
        }
        double center = bottom + position * span;
        double halfWidth = Math.max(MIN_BAND_HALF_WIDTH, span * BAND_HALF_WIDTH);
        return Math.abs(y - center) <= halfWidth;
    }

    /**
     * Whether a deepslate block with {@code depthBelow} rock blocks down to the air, counting itself, may also take
     * bedrock: with the underside option the lowest layer does, so bedrock shows on the underside and cave ceilings.
     */
    public boolean onUnderside(int depthBelow) {
        return underside && depthBelow == 1;
    }

    public boolean isBedrock(int x, int y, int z) {
        if (coverage < 1 && region(x, z, 0x5DEECE66DL) > coverage) {
            return false;
        }
        int groupSize = maxCluster;
        if (isSeed(x, y, z)) {
            return true;
        }
        for (int step = 1; step < groupSize; step++) {
            for (Direction direction : DIRECTIONS) {
                int sx = x - direction.getStepX() * step;
                int sy = y - direction.getStepY() * step;
                int sz = z - direction.getStepZ() * step;
                if (isSeed(sx, sy, sz)) {
                    long hash = hash(sx, sy, sz, 0x9E3779B97F4A7C15L);
                    int length = 1 + (int) Long.remainderUnsigned(hash, groupSize);
                    Direction grow = DIRECTIONS[(int) Long.remainderUnsigned(hash >>> 8, DIRECTIONS.length)];
                    if (grow == direction && step < length) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isSeed(int x, int y, int z) {
        double own = unit(hash(x, y, z, 0L));
        double threshold = threshold(x, z);
        if (own >= threshold) {
            return false;
        }
        for (Direction direction : DIRECTIONS) {
            int nx = x + direction.getStepX();
            int nz = z + direction.getStepZ();
            double neighbour = unit(hash(nx, y + direction.getStepY(), nz, 0L));
            if (neighbour > own && neighbour < (direction.getAxis() == Direction.Axis.Y ? threshold : threshold(nx, nz))) {
                return false;
            }
        }
        return true;
    }

    /** Candidate share at a column: the interval varies smoothly between its minimum and maximum. */
    private double threshold(int x, int z) {
        double interval = Mth.lerp(region(x, z, 0x2545F4914F6CDD1DL), minInterval, maxInterval);
        return candidateThreshold(interval * (1 + maxCluster) / 2.0);
    }

    /**
     * The candidate share that leaves one seed per {@code interval} blocks: a candidate with hash h is a seed when
     * none of its six neighbours is a candidate above h, so the seed share is (1 - (1 - p)^7) / 7.
     */
    static double candidateThreshold(double interval) {
        double share = Math.min(1.0 / 7.0, 1.0 / interval);
        double rest = 1 - 7 * share;
        return rest <= 0 ? 1 : 1 - Math.pow(rest, 1.0 / 7.0);
    }

    /** Smooth 0..1 value varying over about {@link #REGION_SIZE} blocks. */
    private double region(int x, int z, long salt) {
        int cellX = Math.floorDiv(x, REGION_SIZE);
        int cellZ = Math.floorDiv(z, REGION_SIZE);
        double fx = smooth((x - cellX * REGION_SIZE) / (double) REGION_SIZE);
        double fz = smooth((z - cellZ * REGION_SIZE) / (double) REGION_SIZE);
        double a = unit(hash(cellX, 0, cellZ, salt));
        double b = unit(hash(cellX + 1, 0, cellZ, salt));
        double c = unit(hash(cellX, 0, cellZ + 1, salt));
        double d = unit(hash(cellX + 1, 0, cellZ + 1, salt));
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private long hash(int x, int y, int z, long salt) {
        long h = seed ^ salt;
        h ^= x * 0x9E3779B97F4A7C15L;
        h = mix(h);
        h ^= y * 0xC2B2AE3D27D4EB4FL;
        h = mix(h);
        h ^= z * 0x165667B19E3779F9L;
        return mix(h);
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return h ^ (h >>> 33);
    }

    private static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }
}
