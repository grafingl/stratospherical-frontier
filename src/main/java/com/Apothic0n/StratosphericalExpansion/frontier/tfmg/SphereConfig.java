package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import java.util.LinkedHashMap;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import static net.neoforged.neoforge.common.ModConfigSpec.*;

public final class SphereConfig {
    public static final String COMMUNITY_VERSION = "1.3.3a-community";
    private static final Builder B = new Builder();
    public static final BooleanValue ENABLED = B.comment("Generate underground oil in new Overworld chunks.").define("enabled", true);
    public static final IntValue CHANCE = B.comment("Percent of candidate chunks before distance and rock checks.")
            .defineInRange("chancePercent", 35, 0, 100);
    public static final IntValue SPACING = B.comment("Minimum horizontal distance between centers, in blocks. Geometry may increase it.")
            .defineInRange("minSpacing", 32, 0, 256);
    public static final IntValue SHALLOW = B.comment("Center depth below local surface. Reversed pairs are sorted.")
            .defineInRange("minDepth", 6, 1, 2048);
    public static final IntValue DEEP = B.defineInRange("maxDepth", 96, 1, 2048);
    public static final IntValue MIN = B.comment("Odd diameters only. Even endpoints round inward. No eligible size means no generation.")
            .defineInRange("minDiameter", 5, 5, 21);
    public static final IntValue MAX = B.defineInRange("maxDiameter", 21, 5, 21);
    public static final IntValue[] WEIGHTS = new IntValue[3], LAYERS = new IntValue[3];
    public static final IntValue FILL = B.comment("Percent of interior height filled with source oil, remaining space is solid compressed crude.")
            .defineInRange("liquidPercent", 100, 1, 100);
    public static final IntValue MIN_OIL = B.comment("Reserve units per new reservoir. The TFMG depositMaxReserves cap also applies.")
            .defineInRange("minReserves", 1, 1, 100);
    public static final IntValue MAX_OIL = B.defineInRange("maxReserves", 100, 1, 100);
    public static final ModConfigSpec SPEC;
    static {
        String[] names = {"small", "medium", "large"};
        int[] defaults = {75, 20, 5};
        for (int i = 0; i < 3; i++) {
            B.push(names[i]);
            WEIGHTS[i] = B.comment("Relative attempt weight. Zero disables this size.")
                    .defineInRange("weight", defaults[i], 0, 10000);
            LAYERS[i] = B.comment("Shell thickness. Diameter 5 always has one layer to retain liquid.")
                    .defineInRange("layers", i + 1, i + 1, i + 2);
            B.pop();
        }
        SPEC = B.build();
    }

    /** Spheres rely on the chunk reservoirs of this TFMG Community Edition release. */
    public static boolean supported() {
        return ModList.get().getModContainerById("tfmg")
                .map(mod -> COMMUNITY_VERSION.equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }

    public static FrontierSettings forEditor(FrontierSettings settings) {
        if (!settings.enabled(SPHERE_FILE) || !SPEC.isLoaded()) return settings;
        var values = new LinkedHashMap<>(settings.values());
        values.put(SPHERE_ENABLED.id(), (double) (ENABLED.get() ? 1 : 0));
        values.put(SPHERE_CHANCE.id(), (double) CHANCE.get());
        values.put(SPHERE_SPACING.id(), (double) SPACING.get());
        values.put(SPHERE_MIN_DEPTH.id(), (double) SHALLOW.get());
        values.put(SPHERE_MAX_DEPTH.id(), (double) DEEP.get());
        values.put(SPHERE_MIN_DIAMETER.id(), (double) MIN.get());
        values.put(SPHERE_MAX_DIAMETER.id(), (double) MAX.get());
        values.put(SPHERE_FILL.id(), (double) FILL.get());
        values.put(SPHERE_MIN_RESERVES.id(), (double) MIN_OIL.get());
        values.put(SPHERE_MAX_RESERVES.id(), (double) MAX_OIL.get());
        values.put(SPHERE_SMALL_WEIGHT.id(), (double) WEIGHTS[0].get());
        values.put(SPHERE_SMALL_LAYERS.id(), (double) LAYERS[0].get());
        values.put(SPHERE_MEDIUM_WEIGHT.id(), (double) WEIGHTS[1].get());
        values.put(SPHERE_MEDIUM_LAYERS.id(), (double) LAYERS[1].get());
        values.put(SPHERE_LARGE_WEIGHT.id(), (double) WEIGHTS[2].get());
        values.put(SPHERE_LARGE_LAYERS.id(), (double) LAYERS[2].get());
        return FrontierSettings.of(values);
    }

    public static int effective(FrontierParam key, IntValue fallback) {
        var world = ActiveSettings.get();
        return world.enabled(SPHERE_FILE) ? fallback.get() : (int) world.get(key);
    }

    public static boolean enabled() {
        var world = ActiveSettings.get();
        return world.enabled(SPHERE_FILE) ? ENABLED.get() : world.enabled(SPHERE_ENABLED);
    }

    private SphereConfig() {}
}
