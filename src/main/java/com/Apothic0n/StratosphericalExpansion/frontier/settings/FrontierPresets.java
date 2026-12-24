package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * The built-in presets. Each one is the balanced world with a few parameters changed. Overworld presets and Nether
 * presets each cover the parameters of their own dimension, so one can be picked without touching the other.
 */
public final class FrontierPresets {
    public record Preset(String id, FrontierSettings settings) {
        public String translationKey() {
            return "strato.preset." + id;
        }
    }

    public static final Preset ORIGINAL = preset("original", Map.of(MODE, 0.0));

    public static final Preset BALANCED = preset("balanced", Map.of());

    public static final Preset CONTINENTS = preset("continents", Map.ofEntries(
            Map.entry(SPAWN_SIZE, 2600.0), Map.entry(FAR_SIZE, 700.0), Map.entry(MAX_SIZE, 4000.0),
            Map.entry(LARGE_ZONE, 4000.0), Map.entry(SHRINK_SPEED, 40.0), Map.entry(FRAGMENTATION, 15.0),
            Map.entry(SPACING, 60.0), Map.entry(SPACING_GROWTH, 40.0), Map.entry(LARGE_CHANCE, 30.0),
            Map.entry(HELPER_ISLANDS, 10.0), Map.entry(THICKNESS, 80.0), Map.entry(MOUNTAINS, 60.0),
            Map.entry(START_ISLAND, 900.0), Map.entry(START_RADIUS, 1600.0)));

    public static final Preset FLAT = preset("flat", Map.ofEntries(
            Map.entry(F_PANORAMA, 0.0), Map.entry(F_BETA_RELIEF, 12.0), Map.entry(F_ABYSS, 0.0), Map.entry(F_SPIRE_HEIGHT, 108.0), Map.entry(F_CONE, 24.0),
            Map.entry(SPREAD, 4.0), Map.entry(NEIGHBOR_DIFF, 4.0), Map.entry(HIGH_LOW, 0.0),
            Map.entry(MOUNTAINS, 8.0), Map.entry(ROUGHNESS, 15.0), Map.entry(SMOOTHING, 90.0),
            Map.entry(STEEPNESS, 15.0), Map.entry(MIN_HEIGHT, 64.0), Map.entry(MAX_HEIGHT, 104.0),
            Map.entry(BEDROCK_MAX_Y, 90.0)));

    public static final Preset ARCHIPELAGO = preset("archipelago", Map.ofEntries(
            Map.entry(SPAWN_SIZE, 500.0), Map.entry(FAR_SIZE, 72.0), Map.entry(MAX_SIZE, 900.0),
            Map.entry(LARGE_ZONE, 300.0), Map.entry(SHRINK_SPEED, 160.0), Map.entry(FRAGMENTATION, 75.0),
            Map.entry(SPACING, 80.0), Map.entry(HELPER_ISLANDS, 80.0), Map.entry(ISLAND_FREQUENCY, 150.0),
            Map.entry(LARGE_CHANCE, 4.0), Map.entry(START_ISLAND, 260.0), Map.entry(START_RADIUS, 400.0),
            Map.entry(THICKNESS, 40.0)));

    public static final Preset EXTREME = preset("extreme", Map.ofEntries(
            Map.entry(SPAWN_SIZE, 700.0), Map.entry(FAR_SIZE, 48.0), Map.entry(LARGE_ZONE, 400.0),
            Map.entry(SHRINK_SPEED, 220.0), Map.entry(FRAGMENTATION, 70.0), Map.entry(SPACING, 220.0),
            Map.entry(SPACING_GROWTH, 250.0), Map.entry(LARGE_CHANCE, 2.0), Map.entry(HELPER_ISLANDS, 15.0),
            Map.entry(SPREAD, 50.0), Map.entry(NEIGHBOR_DIFF, 40.0), Map.entry(START_ISLAND, 220.0),
            Map.entry(START_RADIUS, 300.0), Map.entry(ORE_START, 0.8), Map.entry(ORE_MAX, 6.0),
            Map.entry(ORE_MAX_DISTANCE, 4000.0), Map.entry(ORE_GROWTH, 160.0)));

    public static final List<Preset> BUILT_IN = List.of(BALANCED, ORIGINAL, CONTINENTS, FLAT, ARCHIPELAGO, EXTREME);

    public static final Preset NETHER_VANILLA = preset("nether_vanilla", Map.of(NETHER_ENABLED, 0.0));

    public static final Preset NETHER_FLOATING = preset("nether_floating", Map.of());

    public static final Preset NETHER_LAVA_ARCHIPELAGO = preset("nether_lava_archipelago", Map.ofEntries(
            Map.entry(NETHER_LAVA_OCEAN, 1.0), Map.entry(NETHER_LAVA_LEVEL, 31.0), Map.entry(NETHER_FLOOR, 1.0),
            Map.entry(NETHER_ISLAND_SIZE, 60.0), Map.entry(NETHER_FAR_SIZE, 28.0), Map.entry(NETHER_COVERAGE, 35.0),
            Map.entry(NETHER_FAR_COVERAGE, 20.0), Map.entry(NETHER_MEAN_HEIGHT, 48.0), Map.entry(NETHER_HEIGHT_SPREAD, 8.0),
            Map.entry(NETHER_THICKNESS, 22.0)));

    public static final Preset NETHER_ABYSS = preset("nether_abyss", Map.ofEntries(
            Map.entry(NETHER_CEILING, 0.0), Map.entry(NETHER_COVERAGE, 30.0), Map.entry(NETHER_FAR_COVERAGE, 12.0),
            Map.entry(NETHER_ISLAND_SIZE, 70.0), Map.entry(NETHER_FAR_SIZE, 24.0), Map.entry(NETHER_HEIGHT_SPREAD, 28.0),
            Map.entry(NETHER_THICKNESS, 34.0), Map.entry(NETHER_ROUGHNESS, 75.0)));

    public static final Preset NETHER_CONTINENTS = preset("nether_continents", Map.ofEntries(
            Map.entry(NETHER_START_SIZE, 480.0), Map.entry(NETHER_ISLAND_SIZE, 260.0), Map.entry(NETHER_FAR_SIZE, 140.0),
            Map.entry(NETHER_SHRINK_DISTANCE, 2500.0), Map.entry(NETHER_COVERAGE, 70.0), Map.entry(NETHER_FAR_COVERAGE, 45.0),
            Map.entry(NETHER_THICKNESS, 48.0)));

    public static final Preset NETHER_EXTREME = preset("nether_extreme", Map.ofEntries(
            Map.entry(NETHER_START_SIZE, 96.0), Map.entry(NETHER_ISLAND_SIZE, 48.0), Map.entry(NETHER_FAR_SIZE, 20.0),
            Map.entry(NETHER_SHRINK_DISTANCE, 600.0), Map.entry(NETHER_COVERAGE, 28.0), Map.entry(NETHER_FAR_COVERAGE, 10.0),
            Map.entry(NETHER_HEIGHT_SPREAD, 24.0), Map.entry(NETHER_THICKNESS, 18.0), Map.entry(NETHER_ORE_MAX, 4.0),
            Map.entry(NETHER_DEBRIS_GROWTH, 70.0)));

    /** Stands for Nether settings that match no preset; picking it changes nothing. */
    public static final Preset NETHER_CUSTOM = new Preset("nether_custom", FrontierSettings.DEFAULTS);

    public static final List<Preset> NETHER = List.of(NETHER_FLOATING, NETHER_VANILLA, NETHER_LAVA_ARCHIPELAGO,
            NETHER_ABYSS, NETHER_CONTINENTS, NETHER_EXTREME);

    private FrontierPresets() {}

    public static Optional<Preset> byId(String id) {
        return BUILT_IN.stream().filter(preset -> preset.id().equals(id)).findFirst();
    }

    public static boolean isNether(FrontierParam param) {
        return param.category() == FrontierParam.Category.NETHER;
    }

    /** The built-in overworld preset these settings match, if any. */
    public static Optional<Preset> matching(FrontierSettings settings) {
        if (!settings.isFrontier()) {
            return Optional.of(ORIGINAL);
        }
        return BUILT_IN.stream().filter(preset -> preset.settings().sameAs(settings, param -> !isNether(param))).findFirst();
    }

    /** The built-in Nether preset these settings match, if any. */
    public static Optional<Preset> matchingNether(FrontierSettings settings) {
        if (!settings.enabled(NETHER_ENABLED)) {
            return Optional.of(NETHER_VANILLA);
        }
        return NETHER.stream().filter(preset -> preset.settings().sameAs(settings, FrontierPresets::isNether)).findFirst();
    }

    /** The settings with the parameters of the preset's dimension taken from the preset. */
    public static FrontierSettings apply(Preset preset, FrontierSettings settings) {
        boolean nether = NETHER.contains(preset);
        return settings.withAll(preset.settings().complete().only(param -> isNether(param) == nether));
    }

    private static Preset preset(String id, Map<FrontierParam, Double> overrides) {
        Map<String, Double> values = new LinkedHashMap<>();
        overrides.forEach((param, value) -> values.put(param.id(), value));
        return new Preset(id, FrontierSettings.of(values));
    }
}
