package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam.Category;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam.Kind;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam.Unit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every parameter of the island generator. Default values describe the balanced world.
 */
public final class FrontierParams {
    private static final Map<String, FrontierParam> BY_ID = new LinkedHashMap<>();

    public static final FrontierParam MODE = toggle("mode", Category.ISLANDS, 1, false, "preset");

    // Island sizes
    public static final FrontierParam SPAWN_SIZE = slider("islands.spawn_size", Category.ISLANDS, Unit.BLOCKS, 200, 3000, 50, 1400, false, "island_size");
    public static final FrontierParam MIN_SIZE = slider("islands.min_size", Category.ISLANDS, Unit.BLOCKS, 24, 600, 8, 48, true, "island_size");
    public static final FrontierParam MAX_SIZE = slider("islands.max_size", Category.ISLANDS, Unit.BLOCKS, 300, 4000, 50, 2600, true, "island_size");
    public static final FrontierParam LARGE_ZONE = slider("islands.large_zone_radius", Category.ISLANDS, Unit.BLOCKS, 0, 6000, 50, 1200, false, "distance_size");
    public static final FrontierParam SHRINK_SPEED = slider("islands.shrink_speed", Category.ISLANDS, Unit.PERCENT, 10, 400, 5, 100, false, "distance_size");
    public static final FrontierParam FAR_SIZE = slider("islands.far_size", Category.ISLANDS, Unit.BLOCKS, 24, 800, 8, 160, false, "island_size");
    public static final FrontierParam FRAGMENTATION = slider("islands.fragmentation", Category.ISLANDS, Unit.PERCENT, 0, 100, 1, 45, false, "fragmentation");
    public static final FrontierParam SPACING = slider("islands.spacing", Category.ISLANDS, Unit.PERCENT, 10, 300, 5, 100, false, "spacing");
    public static final FrontierParam SPACING_GROWTH = slider("islands.spacing_growth", Category.ISLANDS, Unit.PERCENT, 0, 400, 5, 100, true, "spacing");
    public static final FrontierParam LARGE_CHANCE = slider("islands.large_chance", Category.ISLANDS, Unit.PERCENT, 0, 50, 1, 8, true, "island_size");
    public static final FrontierParam SHAPE = slider("islands.shape", Category.ISLANDS, Unit.PERCENT, 0, 100, 1, 35, true, "edges");
    public static final FrontierParam EDGE_ROUGHNESS = slider("islands.edge_roughness", Category.ISLANDS, Unit.PERCENT, 0, 100, 1, 45, true, "edges");

    // Height and relief
    public static final FrontierParam MEAN_HEIGHT = slider("height.mean", Category.HEIGHT, Unit.HEIGHT, 0, 200, 1, 84, false, "height_diff");
    public static final FrontierParam MIN_HEIGHT = slider("height.min", Category.HEIGHT, Unit.HEIGHT, -40, 160, 1, 8, true, "height_diff");
    public static final FrontierParam MAX_HEIGHT = slider("height.max", Category.HEIGHT, Unit.HEIGHT, 40, 230, 1, 170, true, "height_diff");
    public static final FrontierParam SPREAD = slider("height.spread", Category.HEIGHT, Unit.BLOCKS, 0, 140, 1, 30, false, "height_diff");
    public static final FrontierParam NEIGHBOR_DIFF = slider("height.neighbor_diff", Category.HEIGHT, Unit.BLOCKS, 0, 200, 1, 60, false, "height_diff");
    public static final FrontierParam THICKNESS = slider("height.thickness", Category.HEIGHT, Unit.BLOCKS, 8, 160, 1, 60, false, "thickness");
    public static final FrontierParam ROUGHNESS = slider("height.surface_roughness", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 40, false, "relief");
    public static final FrontierParam STEEPNESS = slider("height.slope_steepness", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 35, true, "slopes");
    public static final FrontierParam MOUNTAINS = slider("height.mountains", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 22, false, "relief");
    public static final FrontierParam SMOOTHING = slider("height.smoothing", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 60, true, "slopes");
    public static final FrontierParam UNDERSIDE = slider("height.underside", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 55, true, "thickness");
    public static final FrontierParam HIGH_LOW = slider("height.high_low_frequency", Category.HEIGHT, Unit.PERCENT, 0, 100, 1, 25, true, "height_diff");

    // Start zone
    public static final FrontierParam START_RADIUS = slider("start.zone_radius", Category.START, Unit.BLOCKS, 0, 3000, 25, 800, false, "distance_size");
    public static final FrontierParam START_ISLAND = slider("start.island_size", Category.START, Unit.BLOCKS, 64, 2000, 8, 520, false, "island_size");
    public static final FrontierParam START_SOLIDITY = slider("start.solidity", Category.START, Unit.PERCENT, 0, 100, 1, 85, false, "fragmentation");
    public static final FrontierParam SPAWN_SAFETY = slider("start.spawn_safety", Category.START, Unit.PERCENT, 0, 100, 1, 80, true, "distance_size");
    public static final FrontierParam TRANSITION = slider("start.transition", Category.START, Unit.PERCENT, 0, 100, 1, 60, true, "distance_size");
    public static final FrontierParam MIN_LAND = slider("start.min_land", Category.START, Unit.AREA, 0, 800, 5, 80, true, "island_size");

    // Bedrock
    public static final FrontierParam BEDROCK_ENABLED = toggle("bedrock.enabled", Category.BEDROCK, 1, false, "bedrock");
    public static final FrontierParam BEDROCK_MAX_Y = slider("bedrock.max_island_y", Category.BEDROCK, Unit.HEIGHT, -40, 128, 1, 32, false, "bedrock");
    public static final FrontierParam BEDROCK_POSITION = slider("bedrock.position", Category.BEDROCK, Unit.PERCENT, 0, 100, 1, 50, false, "bedrock");
    public static final FrontierParam BEDROCK_DENSITY = slider("bedrock.density", Category.BEDROCK, Unit.PERCENT, 0, 100, 1, 100, false, "bedrock");
    public static final FrontierParam BEDROCK_INTERVAL_MIN = slider("bedrock.interval_min", Category.BEDROCK, Unit.COUNT, 7, 40, 1, 7, true, "bedrock");
    public static final FrontierParam BEDROCK_INTERVAL_MAX = slider("bedrock.interval_max", Category.BEDROCK, Unit.COUNT, 7, 60, 1, 10, true, "bedrock");
    public static final FrontierParam BEDROCK_UNDERSIDE = toggle("bedrock.underside", Category.BEDROCK, 0, false, "bedrock");
    public static final FrontierParam BEDROCK_CLUSTER = slider("bedrock.max_cluster", Category.BEDROCK, Unit.COUNT, 1, 3, 1, 1, true, "bedrock");

    public static final FrontierParam SPHERE_FILE = toggle("sphere.file", Category.ORES, 1, false, null);
    public static final FrontierParam SPHERE_ENABLED = toggle("sphere.enabled", Category.ORES, 1, false, null);
    public static final FrontierParam SPHERE_CHANCE = slider("sphere.chance", Category.ORES, Unit.PERCENT, 0, 100, 1, 35, false, null);
    public static final FrontierParam SPHERE_SPACING = slider("sphere.spacing", Category.ORES, Unit.BLOCKS, 0, 256, 1, 32, false, null);
    public static final FrontierParam SPHERE_MIN_DEPTH = slider("sphere.min_depth", Category.ORES, Unit.BLOCKS, 1, 2048, 1, 6, false, null);
    public static final FrontierParam SPHERE_MAX_DEPTH = slider("sphere.max_depth", Category.ORES, Unit.BLOCKS, 1, 2048, 1, 96, false, null);
    public static final FrontierParam SPHERE_MIN_DIAMETER = slider("sphere.min_diameter", Category.ORES, Unit.BLOCKS, 5, 21, 2, 5, false, null);
    public static final FrontierParam SPHERE_MAX_DIAMETER = slider("sphere.max_diameter", Category.ORES, Unit.BLOCKS, 5, 21, 2, 21, false, null);
    public static final FrontierParam SPHERE_FILL = slider("sphere.fill", Category.ORES, Unit.PERCENT, 1, 100, 1, 100, false, null);
    public static final FrontierParam SPHERE_MIN_RESERVES = slider("sphere.min_reserves", Category.ORES, Unit.COUNT, 1, 100, 1, 1, false, null);
    public static final FrontierParam SPHERE_MAX_RESERVES = slider("sphere.max_reserves", Category.ORES, Unit.COUNT, 1, 100, 1, 100, false, null);
    public static final FrontierParam SPHERE_SMALL_WEIGHT = slider("sphere.small_weight", Category.ORES, Unit.COUNT, 0, 10000, 1, 75, false, null);
    public static final FrontierParam SPHERE_SMALL_LAYERS = slider("sphere.small_layers", Category.ORES, Unit.COUNT, 1, 2, 1, 1, false, null);
    public static final FrontierParam SPHERE_MEDIUM_WEIGHT = slider("sphere.medium_weight", Category.ORES, Unit.COUNT, 0, 10000, 1, 20, false, null);
    public static final FrontierParam SPHERE_MEDIUM_LAYERS = slider("sphere.medium_layers", Category.ORES, Unit.COUNT, 2, 3, 1, 2, false, null);
    public static final FrontierParam SPHERE_LARGE_WEIGHT = slider("sphere.large_weight", Category.ORES, Unit.COUNT, 0, 10000, 1, 5, false, null);
    public static final FrontierParam SPHERE_LARGE_LAYERS = slider("sphere.large_layers", Category.ORES, Unit.COUNT, 3, 4, 1, 3, false, null);

    // Ores, shared
    // Retain the old compatibility key. Generation can be stopped without disabling pumps.
    public static final FrontierParam ISLAND_OIL = toggle("extra.island_oil", Category.ORES, 1, false, null);
    public static final FrontierParam OIL_ENABLED = toggle("oil.enabled", Category.ORES, 1, false, null);
    public static final FrontierParam OIL_DEPOSIT = slider("oil.deposit", Category.ORES, Unit.PERCENT, 0, 100, 1, 100, false, null);
    public static final FrontierParam OIL_WELL = slider("oil.well", Category.ORES, Unit.PERCENT, 0, 100, 1, 100, false, null);
    public static final FrontierParam OIL_EXTRA = slider("oil.extra", Category.ORES, Unit.PERCENT, 0, 100, 1, 25, false, null);
    public static final FrontierParam OIL_WELL_SHARE = slider("oil.well_share", Category.ORES, Unit.PERCENT, 0, 100, 1, 0, false, null);
    public static final FrontierParam OIL_MIN = slider("oil.min_y", Category.ORES, Unit.HEIGHT, -64, 319, 1, -64, false, null);
    public static final FrontierParam OIL_MAX = slider("oil.max_y", Category.ORES, Unit.HEIGHT, -64, 319, 1, 319, false, null);
    public static final FrontierParam OIL_RADIUS = slider("oil.radius", Category.ORES, Unit.BLOCKS, 0, 16000, 50, 0, true, null);
    public static final FrontierParam OIL_COLUMN = slider("oil.column", Category.ORES, Unit.BLOCKS, 0, 384, 1, 384, true, null);
    public static final FrontierParam ORE_UNIFORM = toggle("ores.uniform", Category.ORES, 0, false, null);
    public static final FrontierParam ORE_DISTANCE = toggle("ores.distance_enabled", Category.ORES, 0, false, "ore_distance");
    public static final FrontierParam ORE_START = slider("ores.start_multiplier", Category.ORES, Unit.MULTIPLIER, 0.25, 3, 0.05, 1, false, "ore_amount");
    public static final FrontierParam ORE_MAX = slider("ores.max_multiplier", Category.ORES, Unit.MULTIPLIER, 1, 8, 0.05, 3, false, "ore_amount");
    public static final FrontierParam ORE_GROWTH = slider("ores.growth_speed", Category.ORES, Unit.PERCENT, 25, 400, 5, 100, true, "ore_distance");
    public static final FrontierParam ORE_MAX_DISTANCE = slider("ores.max_distance", Category.ORES, Unit.BLOCKS, 500, 20000, 100, 6000, false, "ore_distance");

    public static final FrontierParam W_WATERS = toggle("water.waters", Category.WATER, 1, false, null);
    public static final FrontierParam W_FREQUENCY = slider("water.frequency", Category.WATER, Unit.PERCENT, 0, 100, 1, 39, false, null);
    public static final FrontierParam W_OCEAN = slider("water.ocean", Category.WATER, Unit.PERCENT, 0, 100, 1, 17, false, null);
    public static final FrontierParam W_SEA = slider("water.sea", Category.WATER, Unit.PERCENT, 0, 100, 1, 13, false, null);
    public static final FrontierParam W_RIVER = slider("water.river", Category.WATER, Unit.PERCENT, 0, 100, 1, 17, false, null);
    public static final FrontierParam W_LAKE = slider("water.lake", Category.WATER, Unit.PERCENT, 0, 100, 1, 12, false, null);
    public static final FrontierParam W_MOUNTAIN = slider("water.mountain", Category.WATER, Unit.PERCENT, 0, 100, 1, 8, false, null);
    public static final FrontierParam W_VOLCANO = slider("water.volcano", Category.WATER, Unit.PERCENT, 0, 100, 1, 4, false, null);
    public static final FrontierParam W_LAGOON = slider("water.lagoon", Category.WATER, Unit.PERCENT, 0, 100, 1, 7, false, null);
    public static final FrontierParam W_FROZEN = slider("water.frozen", Category.WATER, Unit.PERCENT, 0, 100, 1, 7, false, null);
    public static final FrontierParam W_POND = slider("water.pond", Category.WATER, Unit.PERCENT, 0, 100, 1, 10, false, null);
    public static final FrontierParam W_SWAMP = slider("water.swamp", Category.WATER, Unit.PERCENT, 0, 100, 1, 8, false, null);
    public static final FrontierParam W_GLACIER = slider("water.glacier", Category.WATER, Unit.PERCENT, 0, 100, 1, 5, false, null);
    public static final FrontierParam W_ATOLL = slider("water.atoll", Category.WATER, Unit.PERCENT, 0, 100, 1, 9, false, null);
    public static final FrontierParam W_CAVE_RIVER = slider("water.cave_river", Category.WATER, Unit.PERCENT, 0, 100, 1, 6, false, null);
    public static final FrontierParam W_OCEAN_SIZE = slider("water.ocean_size", Category.WATER, Unit.BLOCKS, 144, 328, 4, 264, false, null);
    public static final FrontierParam W_LAKE_SIZE = slider("water.lake_size", Category.WATER, Unit.BLOCKS, 48, 176, 4, 100, false, null);
    public static final FrontierParam W_DEPTH = slider("water.depth", Category.WATER, Unit.BLOCKS, 12, 48, 1, 32, false, null);
    public static final FrontierParam W_LAKE_DEPTH = slider("water.lake_depth", Category.WATER, Unit.BLOCKS, 3, 24, 1, 11, false, null);
    public static final FrontierParam W_RIVER_WIDTH = slider("water.river_width", Category.WATER, Unit.BLOCKS, 4, 36, 1, 13, false, null);
    public static final FrontierParam W_RIVER_DEPTH = slider("water.river_depth", Category.WATER, Unit.BLOCKS, 2, 10, 1, 5, false, null);
    public static final FrontierParam W_BENDS = slider("water.bends", Category.WATER, Unit.PERCENT, 0, 100, 1, 65, false, null);
    public static final FrontierParam W_BREACH = slider("water.breach", Category.WATER, Unit.PERCENT, 0, 100, 1, 28, false, null);
    public static final FrontierParam W_CASCADES = slider("water.cascades", Category.WATER, Unit.PERCENT, 0, 100, 1, 30, false, null);
    public static final FrontierParam W_TIERS = slider("water.tiers", Category.WATER, Unit.PERCENT, 0, 100, 1, 18, false, null);
    public static final FrontierParam W_DROP = slider("water.drop", Category.WATER, Unit.BLOCKS, 42, 88, 1, 58, false, null);
    public static final FrontierParam W_DRAINS = slider("water.drains", Category.WATER, Unit.PERCENT, 0, 100, 1, 10, false, null);
    public static final FrontierParam W_TRENCHES = slider("water.trenches", Category.WATER, Unit.PERCENT, 0, 100, 1, 44, false, null);
    public static final FrontierParam W_REEFS = slider("water.reefs", Category.WATER, Unit.PERCENT, 0, 100, 1, 48, false, null);
    public static final FrontierParam W_ISLETS = slider("water.islets", Category.WATER, Unit.PERCENT, 0, 100, 1, 42, false, null);
    public static final FrontierParam W_CRACKS = slider("water.cracks", Category.WATER, Unit.PERCENT, 0, 100, 1, 40, false, null);
    public static final FrontierParam W_WRECKS = slider("water.wrecks", Category.WATER, Unit.PERCENT, 0, 100, 1, 26, false, null);
    public static final FrontierParam W_TEMPLES = slider("water.temples", Category.WATER, Unit.PERCENT, 0, 100, 1, 16, false, null);

    public static final FrontierParam F_ENABLED = toggle("forms.enabled", Category.FORMS, 1, false, null);
    public static final FrontierParam F_FREQUENCY = slider("forms.frequency", Category.FORMS, Unit.PERCENT, 0, 100, 1, 22, false, null);
    public static final FrontierParam F_SIZE = slider("forms.size", Category.FORMS, Unit.BLOCKS, 48, 146, 1, 86, false, null);
    public static final FrontierParam F_BETA = slider("forms.beta", Category.FORMS, Unit.PERCENT, 0, 100, 1, 16, false, null);
    public static final FrontierParam F_BETA_RADIUS = slider("forms.beta_radius", Category.FORMS, Unit.BLOCKS, 48, 148, 1, 100, false, null);
    public static final FrontierParam F_BETA_RELIEF = slider("forms.beta_relief", Category.FORMS, Unit.BLOCKS, 8, 62, 1, 46, false, null);
    public static final FrontierParam F_BETA_ARCH = slider("forms.beta_arch", Category.FORMS, Unit.PERCENT, 0, 100, 1, 100, false, null);
    public static final FrontierParam F_BETA_LAKE = slider("forms.beta_lake", Category.FORMS, Unit.PERCENT, 0, 100, 1, 68, false, null);
    public static final FrontierParam F_BETA_TREES = slider("forms.beta_trees", Category.FORMS, Unit.PERCENT, 0, 100, 1, 32, false, null);
    public static final FrontierParam F_PANORAMA = slider("forms.panorama", Category.FORMS, Unit.COUNT, 0, 20000, 1, 2048, false, null);
    public static final FrontierParam F_INVERTED = slider("forms.inverted", Category.FORMS, Unit.COUNT, 0, 100, 1, 16, false, null);
    public static final FrontierParam F_TREES = slider("forms.trees", Category.FORMS, Unit.PERCENT, 0, 100, 1, 63, false, null);
    public static final FrontierParam F_FUNGI = slider("forms.fungi", Category.FORMS, Unit.PERCENT, 0, 100, 1, 38, false, null);
    public static final FrontierParam F_VINES = slider("forms.vines", Category.FORMS, Unit.PERCENT, 0, 100, 1, 45, false, null);
    public static final FrontierParam F_MAZE = slider("forms.maze", Category.FORMS, Unit.COUNT, 0, 100, 1, 18, false, null);
    public static final FrontierParam F_PASSAGE = slider("forms.passage", Category.FORMS, Unit.BLOCKS, 3, 11, 1, 5, false, null);
    public static final FrontierParam F_SPACING = slider("forms.spacing", Category.FORMS, Unit.BLOCKS, 16, 38, 1, 23, false, null);
    public static final FrontierParam F_VOLCANO = slider("forms.volcano", Category.FORMS, Unit.COUNT, 0, 100, 1, 12, false, null);
    public static final FrontierParam F_CONE = slider("forms.cone", Category.FORMS, Unit.BLOCKS, 24, 77, 1, 47, false, null);
    public static final FrontierParam F_CRATER = slider("forms.crater", Category.FORMS, Unit.BLOCKS, 6, 24, 1, 14, false, null);
    public static final FrontierParam F_STREAMS = slider("forms.streams", Category.FORMS, Unit.PERCENT, 0, 100, 1, 52, false, null);
    public static final FrontierParam F_SMOKE = slider("forms.smoke", Category.FORMS, Unit.PERCENT, 0, 100, 1, 65, false, null);
    public static final FrontierParam F_CRYSTAL = slider("forms.crystal", Category.FORMS, Unit.COUNT, 0, 100, 1, 16, false, null);
    public static final FrontierParam F_SHARDS = slider("forms.shards", Category.FORMS, Unit.PERCENT, 0, 100, 1, 62, false, null);
    public static final FrontierParam F_SHARD_HEIGHT = slider("forms.shard_height", Category.FORMS, Unit.BLOCKS, 6, 44, 1, 23, false, null);
    public static final FrontierParam F_TWINS = slider("forms.twins", Category.FORMS, Unit.COUNT, 0, 100, 1, 24, false, null);
    public static final FrontierParam F_GAP = slider("forms.gap", Category.FORMS, Unit.BLOCKS, 16, 64, 1, 36, false, null);
    public static final FrontierParam F_ROPE = slider("forms.rope", Category.FORMS, Unit.PERCENT, 0, 100, 1, 64, false, null);
    public static final FrontierParam F_BROKEN = slider("forms.broken", Category.FORMS, Unit.PERCENT, 0, 100, 1, 17, false, null);
    public static final FrontierParam F_CABLE = slider("forms.cable", Category.FORMS, Unit.PERCENT, 0, 100, 1, 42, false, null);
    public static final FrontierParam F_SPIRE = slider("forms.spire", Category.FORMS, Unit.COUNT, 0, 100, 1, 14, false, null);
    public static final FrontierParam F_SPIRE_HEIGHT = slider("forms.spire_height", Category.FORMS, Unit.BLOCKS, 68, 200, 1, 158, false, null);
    public static final FrontierParam F_SPIRE_WIDTH = slider("forms.spire_width", Category.FORMS, Unit.BLOCKS, 15, 52, 1, 29, false, null);
    public static final FrontierParam F_MINES = slider("forms.mines", Category.FORMS, Unit.PERCENT, 0, 100, 1, 34, false, null);
    public static final FrontierParam F_ABYSS = slider("forms.abyss", Category.FORMS, Unit.PERCENT, 0, 100, 1, 6, false, null);
    public static final FrontierParam F_ABYSS_Y = slider("forms.abyss_y", Category.FORMS, Unit.HEIGHT, -40, -6, 1, -27, false, null);
    public static final FrontierParam F_ABYSS_SIZE = slider("forms.abyss_size", Category.FORMS, Unit.BLOCKS, 36, 126, 1, 68, false, null);
    public static final FrontierParam F_RUINS = slider("forms.ruins", Category.FORMS, Unit.PERCENT, 0, 100, 1, 71, false, null);
    public static final FrontierParam F_VEINS = slider("forms.veins", Category.FORMS, Unit.PERCENT, 0, 100, 1, 0, false, null);
    public static final FrontierParam F_STILT = slider("forms.stilt", Category.FORMS, Unit.PERCENT, 0, 100, 1, 24, false, null);
    public static final FrontierParam F_HOUSES = slider("forms.houses", Category.FORMS, Unit.COUNT, 3, 7, 1, 5, false, null);
    public static final FrontierParam F_DAM = slider("forms.dam", Category.FORMS, Unit.PERCENT, 0, 100, 1, 26, false, null);
    public static final FrontierParam F_GROTTO = slider("forms.grotto", Category.FORMS, Unit.PERCENT, 0, 100, 1, 47, false, null);
    public static final FrontierParam F_ICE = slider("forms.ice", Category.FORMS, Unit.PERCENT, 0, 100, 1, 44, false, null);

    public static final FrontierParam CLEAR_SKY = toggle("extra.clear_sky", Category.EXTRA, 1, true, null);
    public static final FrontierParam PLANT_SUPPORT = toggle("extra.plant_support", Category.EXTRA, 1, true, null);
    public static final FrontierParam HIDDEN_ROOMS = toggle("extra.hidden_rooms", Category.EXTRA, 1, true, null);

    // Island forms and atmosphere
    public static final FrontierParam DEPTH_FOG = slider("extra.depth_fog", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 100, false, null);
    public static final FrontierParam FOG_HEIGHT = slider("extra.fog_height", Category.EXTRA, Unit.HEIGHT, -48, 96, 1, 8, false, null);
    public static final FrontierParam FOG_SPEED = slider("extra.fog_speed", Category.EXTRA, Unit.PERCENT, 0, 300, 5, 100, false, null);
    public static final FrontierParam FOG_QUALITY = slider("extra.fog_quality", Category.EXTRA, Unit.COUNT, 8, 48, 4, 24, true, null);
    public static final FrontierParam MIST = slider("extra.mist", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 33, false, null);
    public static final FrontierParam COOLING = slider("extra.cooling", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 33, false, null);
    public static final FrontierParam RINGS = slider("extra.rings", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 7, false, null);
    public static final FrontierParam SPLITS = slider("extra.splits", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 10, false, null);
    public static final FrontierParam HOLLOWS = slider("extra.hollows", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 8, false, null);
    public static final FrontierParam CAVE_LAKES = toggle("extra.cave_lakes", Category.EXTRA, 1, false, null);
    public static final FrontierParam CAVE_GARDENS = toggle("extra.cave_gardens", Category.EXTRA, 1, false, null);
    public static final FrontierParam BRIDGES = slider("extra.bridges", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 67, false, null);
    public static final FrontierParam FRAGMENTS = slider("extra.fragments", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 50, false, null);
    public static final FrontierParam VILLAGES = slider("extra.villages", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 33, false, null);
    public static final FrontierParam Y_MINES = toggle("extra.yung_mines", Category.EXTRA, 1, false, null);
    public static final FrontierParam Y_DUNGEONS = toggle("extra.yung_dungeons", Category.EXTRA, 1, false, null);
    public static final FrontierParam Y_STRONGHOLDS = toggle("extra.yung_strongholds", Category.EXTRA, 1, false, null);
    public static final FrontierParam Y_SURFACE = toggle("extra.yung_surface", Category.EXTRA, 1, false, null);
    public static final FrontierParam Y_FLOOR = slider("extra.yung_floor", Category.EXTRA, Unit.BLOCKS, 0, 8, 1, 3, false, null);
    public static final FrontierParam DUNGEON_COVER = toggle("extra.dungeon_cover", Category.EXTRA, 1, false, null);
    public static final FrontierParam LOW_ISLANDS = slider("extra.low_islands", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 60, false, null);
    public static final FrontierParam DUNGEON_SOIL = toggle("extra.dungeon_soil", Category.EXTRA, 1, false, null);
    public static final FrontierParam DUNGEON_TREES = slider("extra.dungeon_trees", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 100, false, null);
    public static final FrontierParam LUSH = slider("extra.lush", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 10, false, null);
    public static final FrontierParam STACKS = slider("extra.stacks", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 100, false, null);

    // Other generation
    public static final FrontierParam CAVE_DENSITY = slider("extra.cave_density", Category.EXTRA, Unit.PERCENT, 0, 300, 5, 100, false, "caves");
    public static final FrontierParam CAVE_SIZE = slider("extra.cave_size", Category.EXTRA, Unit.PERCENT, 25, 250, 5, 100, false, "caves");
    public static final FrontierParam HELPER_ISLANDS = slider("extra.helper_islands", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 30, false, "density");
    public static final FrontierParam ISLAND_FREQUENCY = slider("extra.island_frequency", Category.EXTRA, Unit.PERCENT, 25, 200, 5, 100, false, "density");
    public static final FrontierParam EROSION = slider("extra.erosion", Category.EXTRA, Unit.PERCENT, 0, 100, 1, 40, true, "edges");
    public static final FrontierParam VEGETATION = slider("extra.vegetation", Category.EXTRA, Unit.PERCENT, 0, 300, 5, 100, false, null);
    public static final FrontierParam STRUCTURES = slider("extra.structures", Category.EXTRA, Unit.PERCENT, 25, 300, 5, 100, false, null);
    public static final FrontierParam TREES = slider("extra.trees", Category.EXTRA, Unit.PERCENT, 0, 300, 5, 100, false, null);
    public static final FrontierParam WATERFALLS = slider("extra.waterfalls", Category.EXTRA, Unit.PERCENT, 0, 300, 5, 100, true, null);
    public static final FrontierParam VOID_POOLS = slider("extra.void_pools", Category.EXTRA, Unit.PERCENT, 0, 100, 5, 50, false, null);

    // The Nether, measured in Nether blocks from its origin, which sits under the overworld origin at 1:8
    public static final FrontierParam NETHER_ENABLED = toggle("nether.enabled", Category.NETHER, 1, false, null);
    public static final FrontierParam NETHER_START_SIZE = slider("nether.start_size", Category.NETHER, Unit.BLOCKS, 32, 600, 8, 160, false, null);
    public static final FrontierParam NETHER_ISLAND_SIZE = slider("nether.island_size", Category.NETHER, Unit.BLOCKS, 16, 400, 2, 90, false, null);
    public static final FrontierParam NETHER_FAR_SIZE = slider("nether.far_size", Category.NETHER, Unit.BLOCKS, 12, 300, 4, 40, false, null);
    public static final FrontierParam NETHER_SHRINK_DISTANCE = slider("nether.shrink_distance", Category.NETHER, Unit.BLOCKS, 100, 5000, 50, 1000, false, null);
    public static final FrontierParam NETHER_COVERAGE = slider("nether.coverage", Category.NETHER, Unit.PERCENT, 5, 90, 1, 45, false, null);
    public static final FrontierParam NETHER_FAR_COVERAGE = slider("nether.far_coverage", Category.NETHER, Unit.PERCENT, 5, 90, 1, 22, true, null);
    public static final FrontierParam NETHER_MEAN_HEIGHT = slider("nether.mean_height", Category.NETHER, Unit.HEIGHT, 24, 104, 1, 64, false, null);
    public static final FrontierParam NETHER_HEIGHT_SPREAD = slider("nether.height_spread", Category.NETHER, Unit.BLOCKS, 0, 40, 1, 14, false, null);
    public static final FrontierParam NETHER_THICKNESS = slider("nether.thickness", Category.NETHER, Unit.BLOCKS, 6, 80, 1, 28, false, null);
    public static final FrontierParam NETHER_ROUGHNESS = slider("nether.roughness", Category.NETHER, Unit.PERCENT, 0, 100, 1, 50, true, null);
    public static final FrontierParam NETHER_CAVES = slider("nether.caves", Category.NETHER, Unit.PERCENT, 0, 100, 1, 35, false, null);
    public static final FrontierParam NETHER_LAVA_OCEAN = toggle("nether.lava_ocean", Category.NETHER, 0, false, null);
    public static final FrontierParam NETHER_LAVA_LEVEL = slider("nether.lava_level", Category.NETHER, Unit.HEIGHT, 1, 100, 1, 31, false, null);
    public static final FrontierParam NETHER_CEILING = toggle("nether.ceiling", Category.NETHER, 1, false, null);
    public static final FrontierParam NETHER_FLOOR = toggle("nether.floor", Category.NETHER, 0, false, null);
    public static final FrontierParam NETHER_ORE_MAX = slider("nether.ore_max_multiplier", Category.NETHER, Unit.MULTIPLIER, 1, 6, 0.05, 2.5, false, null);
    public static final FrontierParam NETHER_ORE_DISTANCE = slider("nether.ore_max_distance", Category.NETHER, Unit.BLOCKS, 100, 5000, 50, 1500, true, null);
    public static final FrontierParam NETHER_DEBRIS_GROWTH = slider("nether.debris_growth", Category.NETHER, Unit.PERCENT, 0, 100, 1, 40, false, null);

    /** Per-ore settings of the vanilla ores, in the order the screen lists them. */
    public static final List<OreParams> VANILLA_ORES = List.of(
            vanillaOre("coal", 40, 240),
            vanillaOre("iron", 0, 200),
            vanillaOre("copper", 16, 150),
            vanillaOre("gold", -16, 90),
            vanillaOre("diamond", -64, 52),
            vanillaOre("emerald", 96, 255),
            vanillaOre("lapis", -24, 84),
            vanillaOre("redstone", -64, 64));

    private FrontierParams() {}

    /**
     * The switch a parameter needs turned on to have any effect, or empty when it always works. Island parameters of
     * the overworld need the island generation itself, which the "Original generation" variant turns off.
     */
    public static Optional<FrontierParam> requires(FrontierParam param) {
        if (param == MODE || param == NETHER_ENABLED) {
            return Optional.empty();
        }
        if (param == SPHERE_FILE || param == SPHERE_ENABLED) return Optional.empty();
        if (param.id().startsWith("sphere.")) return Optional.of(SPHERE_ENABLED);
        if (param == ISLAND_OIL) return Optional.of(BEDROCK_ENABLED);
        if (param == OIL_ENABLED) return Optional.of(ISLAND_OIL);
        if (param.id().startsWith("oil.")) return Optional.of(OIL_ENABLED);
        if (param.id().startsWith("ore.") && (param.id().endsWith(".min_y") || param.id().endsWith(".max_y"))) {
            return byId(param.id().substring(0, param.id().lastIndexOf('.') + 1) + "custom_y");
        }
        if (param.category()==Category.FORMS && param!=F_ENABLED) return Optional.of(F_ENABLED);
        if (param.category()==Category.WATER && param!=W_WATERS) return Optional.of(W_WATERS);
        if (param==Y_MINES || param==Y_DUNGEONS || param==Y_STRONGHOLDS) return Optional.of(DUNGEON_COVER);
        if (param == DUNGEON_TREES) return Optional.of(DUNGEON_SOIL);
        if (param == NETHER_LAVA_LEVEL) {
            return Optional.of(NETHER_LAVA_OCEAN);
        }
        if (param.category() == Category.NETHER) {
            return Optional.of(NETHER_ENABLED);
        }
        if (param.category() == Category.BEDROCK && param != BEDROCK_ENABLED) {
            return Optional.of(BEDROCK_ENABLED);
        }
        if (param == ORE_START || param == ORE_MAX || param == ORE_GROWTH || param == ORE_MAX_DISTANCE) {
            return Optional.of(ORE_DISTANCE);
        }
        return Optional.of(MODE);
    }

    public record OreParams(String ore, FrontierParam frequency, FrontierParam size, FrontierParam customY, FrontierParam minY, FrontierParam maxY) {}

    public static List<FrontierParam> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }

    public static Optional<FrontierParam> byId(String id) {
        FrontierParam param = BY_ID.get(id);
        if (param == null && isModOreParam(id)) {
            param = modOreParam(id);
        }
        return Optional.ofNullable(param);
    }

    public static Optional<OreParams> vanillaOre(String ore) {
        return VANILLA_ORES.stream().filter(params -> params.ore().equals(ore)).findFirst();
    }

    // Ores from other mods: settings per ore block, keyed as ore.mod.<namespace>.<path>.<field>.
    public static final List<String> MOD_FIELDS = List.of("custom_y", "min_y", "max_y", "frequency", "size");
    public static final String MOD_ORE_PREFIX = "ore.mod.";

    public static String modOreId(String oreKey, String field) {
        return MOD_ORE_PREFIX + oreKey.replace(':', '.') + "." + field;
    }

    public static String modOreKey(String paramId) {
        String rest = paramId.substring(MOD_ORE_PREFIX.length(), paramId.lastIndexOf('.'));
        int split = rest.indexOf('.');
        return rest.substring(0, split) + ":" + rest.substring(split + 1);
    }

    private static boolean isModOreParam(String id) {
        return id.startsWith(MOD_ORE_PREFIX) && MOD_FIELDS.contains(id.substring(id.lastIndexOf('.') + 1))
                && id.substring(MOD_ORE_PREFIX.length()).chars().filter(c -> c == '.').count() >= 2;
    }

    public static FrontierParam modOreParam(String id) {
        if (id.endsWith(".custom_y"))
            return new FrontierParam(id, Category.ORES, Kind.TOGGLE, Unit.NONE, 0, 1, 1, 0, false, null);
        if (id.endsWith(".min_y") || id.endsWith(".max_y"))
            return new FrontierParam(id, Category.ORES, Kind.SLIDER, Unit.HEIGHT, -64, 319, 1,
                    id.endsWith(".min_y") ? -64 : 319, false, null);
        boolean frequency = id.endsWith(".frequency");
        return new FrontierParam(id, Category.ORES, Kind.SLIDER, Unit.PERCENT,
                frequency ? 0 : 25, frequency ? 400 : 300, 5, 100, true, "ore_amount");
    }

    private static OreParams vanillaOre(String ore, double minY, double maxY) {
        String base = "ore." + ore + ".";
        return new OreParams(ore,
                slider(base + "frequency", Category.ORES, Unit.PERCENT, 0, 400, 5, 100, false, "ore_amount"),
                slider(base + "size", Category.ORES, Unit.PERCENT, 25, 300, 5, 100, true, "ore_amount"),
                toggle(base + "custom_y", Category.ORES, 1, false, null),
                slider(base + "min_y", Category.ORES, Unit.HEIGHT, -64, 319, 1, minY, false, "ore_amount"),
                slider(base + "max_y", Category.ORES, Unit.HEIGHT, -64, 319, 1, maxY, false, "ore_amount"));
    }

    private static FrontierParam slider(String id, Category category, Unit unit, double min, double max, double step,
                                        double defaultValue, boolean advanced, String illustration) {
        return register(new FrontierParam(id, category, Kind.SLIDER, unit, min, max, step, defaultValue, advanced, illustration));
    }

    private static FrontierParam toggle(String id, Category category, double defaultValue, boolean advanced, String illustration) {
        return register(new FrontierParam(id, category, Kind.TOGGLE, Unit.NONE, 0, 1, 1, defaultValue, advanced, illustration));
    }

    private static FrontierParam register(FrontierParam param) {
        BY_ID.put(param.id(), param);
        return param;
    }
}
