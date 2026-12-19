package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * The built-in presets. Each one is the balanced world with a few parameters changed.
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

    private FrontierPresets() {}

    public static Optional<Preset> byId(String id) {
        return BUILT_IN.stream().filter(preset -> preset.id().equals(id)).findFirst();
    }

    /** The built-in preset these settings are identical to, if any. */
    public static Optional<Preset> matching(FrontierSettings settings) {
        if (!settings.isFrontier()) {
            return Optional.of(ORIGINAL);
        }
        return BUILT_IN.stream().filter(preset -> preset.settings().equals(settings)).findFirst();
    }

    private static Preset preset(String id, Map<FrontierParam, Double> overrides) {
        Map<String, Double> values = new LinkedHashMap<>();
        overrides.forEach((param, value) -> values.put(param.id(), value));
        return new Preset(id, FrontierSettings.of(values));
    }
}
