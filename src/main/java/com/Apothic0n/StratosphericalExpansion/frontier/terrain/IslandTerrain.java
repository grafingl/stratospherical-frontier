package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.TerrainNoises.Key;
import net.minecraft.util.Mth;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * The floating island shape. Islands are a horizontal field: wherever it rises above a threshold there is land.
 * The field scale and threshold depend on the horizontal distance to the world origin, the fixed point the
 * spawn is searched around, so island size and spacing change smoothly with distance and never depend on
 * where the spawn ends up. Warped cells assign independent base elevations, and a
 * three-dimensional noise roughens the shape near its surfaces.
 */
public final class IslandTerrain {
    /** Density units per block: the noise router expects values around -1..1 near surfaces. */
    private static final double DENSITY_PER_BLOCK = 1.0 / 20.0;
    private static final double OUTSIDE_PENALTY = 60.0;
    private static final int WORLD_TOP_MARGIN = 244;
    private static final int WORLD_BOTTOM_MARGIN = -56;

    /** Fixed scales of the island field layers, in blocks, from continents to islets. */
    private static final double[] LAYER_SCALES = {2600, 900, 300, 100};
    private static final Key[] LAYER_KEYS = {Key.LARGE, Key.MEDIUM, Key.SMALL, Key.TINY};
    /** An island is roughly this fraction of a layer scale across. */
    private static final double ISLAND_PER_SCALE = 0.55;
    private static final double[] LOG_SCALES = java.util.Arrays.stream(LAYER_SCALES)
            .map(scale -> log2(scale * ISLAND_PER_SCALE)).toArray();
    private static final double LAYER_BANDWIDTH = 1.4;

    private static final double[] ACKLAM_A = {-3.969683028665376e+01, 2.209460984245205e+02, -2.759285104469687e+02, 1.383577518672690e+02, -3.066479806614716e+01, 2.506628277459239e+00};
    private static final double[] ACKLAM_B = {-5.447609879822406e+01, 1.615858368580409e+02, -1.556989798598866e+02, 6.680131188771972e+01, -1.328068155288572e+01};
    private static final double[] ACKLAM_C = {-7.784894002430293e-03, -3.223964580411365e-01, -2.400758277161838e+00, -2.549732539343734e+00, 4.374664141464968e+00, 2.938163982698783e+00};
    private static final double[] ACKLAM_D = {7.784695709041462e-03, 3.224671290700398e-01, 2.445134137142996e+00, 3.754408661907416e+00};

    private static final double SPAWN_COVERAGE = 0.86;
    private static final double FAR_COVERAGE = 0.28;
    private static final double SHRINK_REFERENCE = 3000;
    private static final double INTERIOR_SATURATION = 1.1;

    // Noise scales in blocks: roughly the size of one bump of each noise.
    private static final double WARP_SCALE = 900;
    private static final double VARIATION_SCALE = 3200;
    private static final double RARE_SCALE = 2800;
    private static final double EDGE_SCALE = 26;
    private static final double ISLET_SCALE = 70;
    private static final double THICKNESS_SCALE = 420;
    private static final double MOUNTAIN_SCALE = 650;
    private static final double HILL_SCALE = 110;
    private static final double UNDERSIDE_SCALE = 60;
    private static final double DETAIL_SCALE_XZ = 40;
    private static final double DETAIL_SCALE_Y = 28;

    /** Island size varies by up to this many doublings from region to region. */
    private static final double SIZE_VARIATION = 0.6;
    /** Rare large islands far away get at least this share of the spawn island size. */
    private static final double RARE_ISLAND_SIZE = 0.8;
    /** Fragmentation adds islands this many times smaller than the local island size. */
    private static final double FRAGMENT_SIZE_RATIO = 3;
    private static final double FRAGMENT_WEIGHT = 0.8;
    private static final double EDGE_WEIGHT = 0.2;
    private static final double MIN_COVERAGE = 0.04;
    private static final double MAX_COVERAGE = 0.95;
    /** Extra island field at the start island and in the start zone, in standard deviations of the field. */
    private static final double START_ISLAND_BOOST = 1.8;
    private static final double START_ZONE_BOOST = 0.8;
    private static final double MIN_LAND_PRESENCE = 0.9;
    private static final double ISLET_WEIGHT = 0.6;
    private static final double ISLET_THICKNESS = 0.35;
    private static final double MIN_THICKNESS_FACTOR = 0.55;
    private static final double MAX_THICKNESS_FACTOR = 1.3;
    private static final double MOUNTAIN_HEIGHT = 70;
    private static final double MOUNTAIN_SHARPNESS = 1.6;
    private static final double HILL_HEIGHT = 12;

    private final TerrainNoises noises;
    public final SkyWaters waters;
    public final Landforms forms;
    private final double cellSize, coreRadius;
    private final long cellSeed;
    private final double rings, splits, hollows, fragments, stacks, lush;

    private final double spawnSize, minSize, maxSize, farSize, largeZone, shrinkLength, fragmentation;
    private final double spacing, spacingLength, largeChance, warpAmount, edgeRoughness;
    private final double meanHeight, minHeight, maxHeight, spread, neighborDiff, thickness, roughness;
    private final double steepness, mountains, smoothing, underside, highLow;
    private final double startRadius, startIsland, solidity, safety, transitionWidth, minLandRadius;
    private final double helperIslands, islandFrequency, erosion;
    private final double rareThreshold, isletThreshold;

    public IslandTerrain(FrontierSettings settings, TerrainNoises noises) {
        this.noises = noises;
        double scale = Math.max(1, settings.fraction(RINGS) + settings.fraction(SPLITS) + settings.fraction(HOLLOWS));
        rings = settings.get(RINGS) / scale;
        splits = rings + settings.get(SPLITS) / scale;
        hollows = splits + settings.get(HOLLOWS) / scale;
        fragments = settings.fraction(FRAGMENTS);
        stacks = settings.fraction(STACKS);
        lush = settings.get(LUSH);
        spawnSize = settings.get(SPAWN_SIZE);
        minSize = settings.get(MIN_SIZE);
        maxSize = Math.max(minSize, settings.get(MAX_SIZE));
        farSize = settings.get(FAR_SIZE);
        largeZone = settings.get(LARGE_ZONE);
        shrinkLength = SHRINK_REFERENCE / settings.fraction(SHRINK_SPEED);
        fragmentation = settings.fraction(FRAGMENTATION);
        spacing = settings.fraction(SPACING);
        double growth = settings.fraction(SPACING_GROWTH);
        spacingLength = growth > 0 ? SHRINK_REFERENCE / growth : Double.POSITIVE_INFINITY;
        largeChance = settings.fraction(LARGE_CHANCE);
        warpAmount = settings.fraction(SHAPE) * 320;
        edgeRoughness = settings.fraction(EDGE_ROUGHNESS);

        meanHeight = settings.get(MEAN_HEIGHT);
        minHeight = settings.get(MIN_HEIGHT);
        maxHeight = Math.max(minHeight + 8, settings.get(MAX_HEIGHT));
        spread = settings.get(SPREAD);
        neighborDiff = settings.get(NEIGHBOR_DIFF);
        thickness = settings.get(THICKNESS);
        roughness = settings.fraction(ROUGHNESS);
        steepness = settings.fraction(STEEPNESS);
        mountains = settings.fraction(MOUNTAINS);
        smoothing = settings.fraction(SMOOTHING);
        underside = settings.fraction(UNDERSIDE);
        highLow = settings.fraction(HIGH_LOW);

        startRadius = settings.get(START_RADIUS);
        startIsland = settings.get(START_ISLAND);
        solidity = settings.fraction(START_SOLIDITY);
        safety = settings.fraction(SPAWN_SAFETY);
        transitionWidth = 150 + 1850 * settings.fraction(TRANSITION);
        minLandRadius = Math.sqrt(settings.get(MIN_LAND) * 1000.0 / Math.PI);

        cellSeed = Double.doubleToLongBits(noises.sample2d(Key.HEIGHT_MID, 1.7, -3.2));
        cellSize = Mth.clamp(farSize * 2.4, 240, 1100);
        coreRadius = Math.max(minLandRadius, Math.max(startIsland, startRadius * 0.75));

        waters = new SkyWaters(settings,cellSeed,coreRadius);
        forms=new Landforms(settings,cellSeed,coreRadius,waters);
        helperIslands = settings.fraction(HELPER_ISLANDS);
        islandFrequency = settings.fraction(ISLAND_FREQUENCY);
        erosion = settings.fraction(EROSION);
        rareThreshold = inverseNormal(1 - largeChance);
        isletThreshold = inverseNormal(1 - 0.12 * helperIslands);
    }

    /** Everything about a column that does not depend on height. */
    public enum Form { NORMAL, RING, SPLIT, HOLLOW }

    public static final class Column {
        public SkyWaters.Site water;
        public Landforms.Shape shape;
        private Column[] corners;
        public Form form;
        public double radial, caveFloor, caveRoof, lake;
        public boolean debris;
        private double along, across;
        public double x, z;
        /** Signed distance into the island field: negative means open sky. */
        public double presence;
        /** 0 at an island edge, 1 in its interior. */
        public double interior;
        public double baseHeight, top, bottom, detailAmount;

        public double lowerTop, lowerBottom;
        private double seam;
        public boolean lush;

        public boolean hasLower() {
            return lowerTop - lowerBottom > 1;
        }

        public boolean cavern() {
            return caveRoof > caveFloor + 3;
        }

        public boolean intersects(double minY, double maxY) {
            return (isLand() && minY <= top && maxY >= bottom && !(cavern() && minY > caveFloor && maxY < caveRoof))
                    || (hasLower() && minY <= lowerTop && maxY >= lowerBottom);
        }

        public boolean isLand() {
            return presence > 0 && top - bottom > 1;
        }
    }

    public Column column(double x, double z) {
        Column column = new Column();
        fill(column, x, z);
        return column;
    }

    public void fill(Column c, double x, double z) {
        c.x = x;
        c.z = z;
        c.water=waters.sample(x,z);
        c.corners=null;
        c.shape=c.water==null?forms.sample(x,z):null;
        if(c.shape!=null && c.shape.edge()>=-10) {
            var a=c.shape;
            c.radial=c.seam=999;
            c.form=a.tunnel()?Form.HOLLOW:Form.NORMAL;
            c.debris=false;
            c.lush=Math.floorMod(Landforms.mix(a.key()+0x68c994L),100)<lush;
            c.detailAmount=0;
            c.baseHeight=a.level();
            c.presence=a.land()?1:-1;
            c.interior=a.land()?1:0;
            c.top=a.top()+.5;
            c.bottom=a.bottom()-.5;
            c.lowerTop=0; c.lowerBottom=1;
            c.caveFloor=a.tunnel()?a.floor()+.5:0;
            c.caveRoof=a.tunnel()?a.roof()-.5:0;
            c.lake=-64;
            return;
        }
        if(c.water!=null && (c.water.edge()>=-10 || c.water.lower()!=null)) {
            var pool=c.water.upper();
            var lower=c.water.lower();
            if(pool==null) { pool=lower; lower=null; }
            c.form=pool!=null && pool.vault()?Form.HOLLOW:Form.NORMAL;
            c.radial=c.seam=999;
            c.debris=c.lush=false;
            c.detailAmount=0;
            c.baseHeight=pool==null?0:pool.level();
            c.presence=pool==null?-1:1;
            c.interior=pool==null?0:1;
            c.top=pool==null?0:pool.top()+.5;
            c.bottom=pool==null?1:pool.bottom()-.5;
            c.lowerTop=lower==null?0:lower.top()+.5;
            c.lowerBottom=lower==null?1:lower.bottom()-.5;
            c.caveFloor=c.caveRoof=c.lake=0;
            if(c.form==Form.HOLLOW) {
                c.caveFloor=pool.floor()+.5;
                c.caveRoof=pool.roof()-.5;
                c.lake=pool.level();
            }
            return;
        }
        double distance = Math.sqrt(x * x + z * z);
        double sizeProgress = progress(distance, shrinkLength);
        double spacingProgress = progress(distance, spacingLength);
        double startWeight = 1 - smoothstep(startRadius, startRadius + transitionWidth, distance);

        double wx = x;
        double wz = z;
        if (warpAmount > 0) {
            wx += warpAmount * noises.sample2d(Key.WARP_X, x / WARP_SCALE, z / WARP_SCALE);
            wz += warpAmount * noises.sample2d(Key.WARP_Z, x / WARP_SCALE, z / WARP_SCALE);
        }

        double size = Mth.lerp(sizeProgress, spawnSize, farSize);
        size *= Math.pow(2, SIZE_VARIATION * noises.sample2d(Key.VARIATION, x / VARIATION_SCALE, z / VARIATION_SCALE));
        if (largeChance > 0) {
            double rare = noises.sample2d(Key.RARE, x / RARE_SCALE, z / RARE_SCALE);
            double rareWeight = smoothstep(rareThreshold - 0.25, rareThreshold + 0.25, rare) * sizeProgress;
            size = Mth.lerp(rareWeight, size, Math.max(size, spawnSize * RARE_ISLAND_SIZE));
        }
        size = Mth.clamp(size, minSize, maxSize);

        double field = layeredField(wx, wz, size);
        double frag = fragmentation * (1 - solidity * startWeight);
        if (frag > 0) {
            double detail = layeredField(wx, wz, size / FRAGMENT_SIZE_RATIO);
            field = (field + FRAGMENT_WEIGHT * frag * detail) / Math.sqrt(1 + FRAGMENT_WEIGHT * FRAGMENT_WEIGHT * frag * frag);
        }
        field += edgeRoughness * EDGE_WEIGHT * noises.sample2d(Key.TINY, wx / EDGE_SCALE, wz / EDGE_SCALE);

        double coverage = Mth.lerp(spacingProgress, SPAWN_COVERAGE, FAR_COVERAGE / spacing) * islandFrequency;
        coverage = Mth.clamp(coverage, MIN_COVERAGE, MAX_COVERAGE);
        double presence = field - inverseNormal(1 - coverage);

        double startCore = 1 - smoothstep(startIsland * 0.7, startIsland * 1.2, distance);
        presence += START_ISLAND_BOOST * startCore * (0.5 + 0.5 * solidity) + START_ZONE_BOOST * solidity * startWeight;
        if (distance < minLandRadius) {
            double inner = 1 - Math.pow(distance / minLandRadius, 4);
            presence = Math.max(presence, MIN_LAND_PRESENCE * inner);
        }

        double islet = 0;
        if (helperIslands > 0) {
            double isletField = noises.sample2d(Key.ISLET, wx / ISLET_SCALE, wz / ISLET_SCALE);
            islet = (isletField - isletThreshold) * ISLET_WEIGHT * (1 - startWeight);
        }
        boolean isletWins = islet > presence;
        presence = Math.max(presence, islet);
        // Compress the protected spawn area into the central cell. Farther away the
        // seed and cell coordinates alone determine height, never the local slope.
        double scale = Math.max(0, distance - coreRadius) / Math.max(1, distance);
        elevation(c, (x + 0.35 * (wx - x)) * scale, (z + 0.35 * (wz - z)) * scale);
        c.debris = false;
        c.caveFloor = c.caveRoof = c.lake = 0;
        if (c.form != Form.NORMAL) {
            double radius = Math.min(115, cellSize * .28);
            double edge = noises.sample2d(Key.TINY, x / 55, z / 55);
            double r = c.radial + edge * 4;
            double mass = (radius - r) / 22;
            presence = Math.max(presence, mass);
            if (mass > 0) isletWins = false;
            if (c.form == Form.RING) {
                presence = Math.min(presence, (r - radius * .42) / 15);
            } else if (c.form == Form.SPLIT) {
                double cleft = Math.abs(c.across + 8 * Math.sin(c.along / 26) + 2 * edge);
                double cut = (cleft - 12) / 14;
                // A fork off the main fissure produces a third slab on one side.
                double fork = Math.abs(c.along + c.across * .36 - 20 + 2 * edge);
                cut = Math.min(cut, Math.max((fork - 8) / 12, -c.across / 14));
                presence = Math.min(presence, cut);
            }
        }
        // Detached rock fragments around broad coasts, outside the protected spawn.
        if (fragments > 0 && startWeight < .1 && size > 230 && presence < 0 && presence > -1.05
                && c.form == Form.NORMAL && islet < 0) {
            double rock = noises.sample2d(Key.TINY, wx / 26, wz / 26);
            double band = Math.min(-presence - .18, presence + 1.05);
            double fragment = Math.min((rock - 1.25 + .75 * Math.log(2 * fragments)) * .6, band * 2);
            if (fragment > presence) {
                presence = fragment;
                c.debris = fragment > 0;
                isletWins = true;
            }
        }
        presence = Math.min(presence, (c.seam - 6) / 32);
        if(c.water!=null) presence=minWaterEdge(presence,c.water.edge());
        if(c.shape!=null) presence=minWaterEdge(presence,c.shape.edge());
        c.presence = presence;
        double interior = smoothstep(0, INTERIOR_SATURATION, presence);
        c.interior = interior;
        double height = c.baseHeight;

        double thick = thickness * Mth.clamp(0.9 + 0.25 * noises.sample2d(Key.THICKNESS, x / THICKNESS_SCALE, z / THICKNESS_SCALE), MIN_THICKNESS_FACTOR, MAX_THICKNESS_FACTOR);
        if (isletWins) {
            thick *= ISLET_THICKNESS;
        }
        double calm = 1 - 0.6 * startWeight * safety;
        double rise = (4 + 0.12 * thick) * Math.sqrt(interior);
        double ridge = Mth.clamp(noises.sample2d(Key.MOUNTAINS, x / MOUNTAIN_SCALE, z / MOUNTAIN_SCALE), 0, 1.6);
        double mountain = mountains * MOUNTAIN_HEIGHT * Math.pow(ridge, MOUNTAIN_SHARPNESS) * interior * interior * calm;
        double hills = roughness * HILL_HEIGHT * noises.sample2d(Key.RELIEF, x / HILL_SCALE, z / HILL_SCALE) * (1 - 0.75 * smoothing) * interior * calm;
        double edgeProfile = Math.pow(interior, 0.25 + 1.5 * (1 - steepness));
        c.top = height + (rise + mountain + hills) * edgeProfile;

        double hang = Math.min(2, Math.abs(noises.sample2d(Key.UNDERSIDE, x / UNDERSIDE_SCALE, z / UNDERSIDE_SCALE)));
        c.bottom = height - thick * Math.pow(interior, 0.5 + 2.5 * underside) - hang * thick * 0.2 * underside * interior;

        double detail = (3 + 14 * erosion) * (1 - 0.5 * smoothing) * (0.6 + 0.8 * steepness);
        c.detailAmount = detail * Mth.clamp(interior * 2.5, 0, 1) * calm;

        if (c.form == Form.HOLLOW && interior > 0) {
            double radius = Math.min(115, cellSize * .28);
            double strength = smoothstep(.96, .62, c.radial / radius) * smoothstep(.3, .92, interior);
            double ripple = noises.sample2d(Key.SMALL, x / 34, z / 34);
            double level = height - 23;
            c.bottom = Math.min(c.bottom, height - strength * (42 + hang * 4));
            c.lake = level;
            double basin = (c.radial / radius - .27) * 28 + ripple * 2;
            c.caveFloor = Math.max(c.bottom + 8, level + Mth.clamp(basin, -5, 6));
            c.caveRoof = Math.min(c.top - 10, level - 9 + strength * (25 + ripple * 3));
        }

        // Independent, low rock shelves. Taper before touching the upper island,
        // keeping clear air even when its underside is eroded.
        c.lowerTop = minHeight - 1;
        c.lowerBottom = minHeight + 1;
        if (stacks > 0 && highLow > 0 && height - minHeight > 64 && startWeight < 1 && spread + neighborDiff >= 32) {
            double mask = noises.sample2d(Key.HEIGHT_EXTREME, wx / 260, wz / 260);
            double strength = stacks * smoothstep(1.3 - highLow, 2.1 - highLow, mask)
                    * (1 - startWeight) * smoothstep(0.05, 0.4, interior)
                    * smoothstep(38, 68, c.bottom - c.detailAmount * 2 - minHeight)
                    * smoothstep(64, 90, height - minHeight);
            c.lowerTop += strength * (5 + hills * 0.25);
            c.lowerBottom -= strength * Math.min(54, thick * (0.72 + hang * 0.1));
        }
    }

    private static double minWaterEdge(double presence,double edge) {
        return Math.min(presence,(-edge-10)/14);
    }

    private void elevation(Column c, double x, double z) {
        double u = x / cellSize, v = z / cellSize;
        int cx = Mth.floor(u + 0.5), cz = Mth.floor(v + 0.5);
        double first = Double.POSITIVE_INFINITY, second = first;
        int ax = 0, az = 0;
        for (int i = cx - 1; i <= cx + 1; i++) {
            for (int j = cz - 1; j <= cz + 1; j++) {
                long hash = Mth.getSeed(i, 0, j) ^ cellSeed;
                hash = (hash ^ (hash >>> 30)) * 0xbf58476d1ce4e5b9L;
                hash = (hash ^ (hash >>> 27)) * 0x94d049bb133111ebL;
                double dx = u - i - ((hash & 65535) / 65535.0 - 0.5) * 0.48;
                double dz = v - j - (((hash >>> 32) & 65535) / 65535.0 - 0.5) * 0.48;
                double d = dx * dx + dz * dz;
                if (d < first) {
                    second = first;
                    first = d;
                    c.across = dx * cellSize;
                    c.along = dz * cellSize;
                    ax = i;
                    az = j;
                } else second = Math.min(second, d);
            }
        }
        // One seeded choice per elevation cell, shared by both layers and all decorations.
        // Leave the large central spawn island free of the dense cave canopy.
        long roll = cellSeed ^ (ax * 341873128712L + az * 132897987541L);
        roll = (roll ^ (roll >>> 30)) * 0xbf58476d1ce4e5b9L;
        roll = (roll ^ (roll >>> 27)) * 0x94d049bb133111ebL;
        c.radial = Math.sqrt(first) * cellSize;
        if ((roll & 1) != 0) {
            double temp = c.across;
            c.across = c.along;
            c.along = temp;
        }
        int kind = Math.floorMod(roll >>> 20, 100);
        c.form = ax == 0 && az == 0 ? Form.NORMAL : kind < rings ? Form.RING
                : kind < splits ? Form.SPLIT : kind < hollows ? Form.HOLLOW : Form.NORMAL;
        c.lush = (ax != 0 || az != 0) && Math.floorMod(roll ^ (roll >>> 31), 100) < lush;
        c.seam = (Math.sqrt(second) - Math.sqrt(first)) * cellSize * 0.5;
        double height = meanHeight;
        if (ax != 0 || az != 0) {
            double regional = noises.sample2d(Key.HEIGHT, ax * cellSize / 1800, az * cellSize / 1800);
            double local = noises.sample2d(Key.HEIGHT_MID, ax * 2.13, az * 2.13);
            height += spread * regional + neighborDiff * Math.tanh(local * (0.8 + highLow));
        }
        c.baseHeight = softClamp(height, minHeight, maxHeight);
    }

    /** Density at a block position of a filled column; positive is solid. */
    public double density(Column c, double y) {
        // The fluid planner uses block-aligned ledges. Interpolate sub-block probes
        // across those ledges without changing any integer worldgen samples.
        if((c.water!=null && c.water.edge()>-6 || c.shape!=null && c.shape.edge()>-6) && (c.x!=Math.floor(c.x) || c.z!=Math.floor(c.z))) {
            double x=Math.floor(c.x),z=Math.floor(c.z);
            if(c.corners==null) c.corners=new Column[]{column(x,z),column(x+1,z),column(x,z+1),column(x+1,z+1)};
            return Mth.lerp(c.z-z,Mth.lerp(c.x-x,density(c.corners[0],y),density(c.corners[1],y)),
                    Mth.lerp(c.x-x,density(c.corners[2],y),density(c.corners[3],y)));
        }
        double blocks = Math.min(c.top - y, y - c.bottom);
        if (c.presence < 0) {
            blocks += c.presence * OUTSIDE_PENALTY;
        }
        if (c.detailAmount > 0) {
            // The roughness fades out away from the surface, so the density stays continuous.
            double fade = 1 - Math.abs(blocks) / (3 * c.detailAmount + 4);
            if (fade > 0) {
                blocks += c.detailAmount * fade * noises.sample3d(Key.DETAIL, c.x / DETAIL_SCALE_XZ, y / DETAIL_SCALE_Y, c.z / DETAIL_SCALE_XZ);
            }
        }
        if (c.form == Form.HOLLOW && c.caveRoof > c.caveFloor) {
            blocks = Math.min(blocks, Math.max(c.caveFloor - y, y - c.caveRoof));
        }
        // Both cells approach the same negative density at their boundary.
        if (c.seam < 6) blocks = Mth.lerp(smoothstep(0, 6, c.seam), -12, blocks);
        // An inverted span contributes only negative density when the shelf fades out.
        double lower = Math.min(c.lowerTop - y, y - c.lowerBottom);
        blocks = Math.max(blocks, lower);
        if (y > WORLD_TOP_MARGIN) {
            blocks -= (y - WORLD_TOP_MARGIN) * 2;
        } else if (y < WORLD_BOTTOM_MARGIN) {
            blocks -= (WORLD_BOTTOM_MARGIN - y) * 2;
        }
        if(c.water!=null) blocks=Mth.lerp(smoothstep(-24,-10,c.water.edge()),blocks,Mth.clamp(blocks,-24,24));
        if(c.shape!=null) {
            if(c.shape.edge()>=-10 && !c.shape.land()) blocks=-24;
            blocks=Mth.lerp(smoothstep(-26,-10,c.shape.edge()),blocks,Mth.clamp(blocks,-24,24));
        }
        return blocks * DENSITY_PER_BLOCK;
    }

    /** Blend of the fixed-scale layers whose islands are closest to the wanted size, with a deviation of about 1. */
    private double layeredField(double x, double z, double islandSize) {
        double logSize = log2(islandSize);
        double sum = 0;
        double weights = 0;
        for (int i = 0; i < LAYER_SCALES.length; i++) {
            double weight = Math.max(0, 1 - Math.abs(logSize - LOG_SCALES[i]) / LAYER_BANDWIDTH);
            if (weight > 0) {
                sum += weight * noises.sample2d(LAYER_KEYS[i], x / LAYER_SCALES[i], z / LAYER_SCALES[i]);
                weights += weight * weight;
            }
        }
        if (weights == 0) {
            int nearest = logSize > LOG_SCALES[0] ? 0 : LAYER_SCALES.length - 1;
            return noises.sample2d(LAYER_KEYS[nearest], x / LAYER_SCALES[nearest], z / LAYER_SCALES[nearest]);
        }
        return sum / Math.sqrt(weights);
    }

    /** 0 inside the large island zone, rising smoothly towards 1 further out over the given length. */
    private double progress(double distance, double length) {
        if (distance <= largeZone || Double.isInfinite(length)) {
            return 0;
        }
        double u = (distance - largeZone) / length;
        return 1 - Math.exp(-u * u);
    }

    public static double smoothstep(double edge0, double edge1, double value) {
        double t = Mth.clamp((value - edge0) / (edge1 - edge0), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double softClamp(double value, double low, double high) {
        double soft = Math.min(24, (high - low) / 4);
        if (value > high - soft) {
            return high - soft * Math.exp(-(value - (high - soft)) / soft);
        }
        if (value < low + soft) {
            return low + soft * Math.exp(-((low + soft) - value) / soft);
        }
        return value;
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2);
    }

    /** Inverse of the standard normal distribution (Acklam's approximation). */
    static double inverseNormal(double p) {
        p = Mth.clamp(p, 1.0E-9, 1 - 1.0E-9);
        double low = 0.02425;
        if (p < low) {
            double q = Math.sqrt(-2 * Math.log(p));
            return (((((ACKLAM_C[0] * q + ACKLAM_C[1]) * q + ACKLAM_C[2]) * q + ACKLAM_C[3]) * q + ACKLAM_C[4]) * q + ACKLAM_C[5]) / ((((ACKLAM_D[0] * q + ACKLAM_D[1]) * q + ACKLAM_D[2]) * q + ACKLAM_D[3]) * q + 1);
        }
        if (p > 1 - low) {
            double q = Math.sqrt(-2 * Math.log(1 - p));
            return -(((((ACKLAM_C[0] * q + ACKLAM_C[1]) * q + ACKLAM_C[2]) * q + ACKLAM_C[3]) * q + ACKLAM_C[4]) * q + ACKLAM_C[5]) / ((((ACKLAM_D[0] * q + ACKLAM_D[1]) * q + ACKLAM_D[2]) * q + ACKLAM_D[3]) * q + 1);
        }
        double q = p - 0.5;
        double r = q * q;
        return (((((ACKLAM_A[0] * r + ACKLAM_A[1]) * r + ACKLAM_A[2]) * r + ACKLAM_A[3]) * r + ACKLAM_A[4]) * r + ACKLAM_A[5]) * q / (((((ACKLAM_B[0] * r + ACKLAM_B[1]) * r + ACKLAM_B[2]) * r + ACKLAM_B[3]) * r + ACKLAM_B[4]) * r + 1);
    }
}
