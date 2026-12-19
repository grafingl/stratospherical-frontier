package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * The pictures that explain the parameters and presets. Each picture group has a low, middle and high variant,
 * picked by where the current value sits in the parameter range; a few groups have one picture only.
 */
public final class Illustrations {
    public static final int WIDTH = 320;
    public static final int HEIGHT = 180;
    private static final Set<String> SINGLE = Set.of("distance_size", "ore_distance", "bedrock");

    private Illustrations() {}

    @Nullable
    public static ResourceLocation forParam(FrontierParam param, double value) {
        String group = param.illustration();
        if (group == null || group.equals("preset")) {
            return null;
        }
        if (SINGLE.contains(group)) {
            return texture("illustrations/" + group);
        }
        double position = (value - param.min()) / (param.max() - param.min());
        String variant = position < 0.34 ? "low" : position < 0.67 ? "mid" : "high";
        return texture("illustrations/" + group + "_" + variant);
    }

    public static ResourceLocation forPreset(String presetId) {
        return texture("presets/" + presetId);
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "textures/gui/" + path + ".png");
    }
}
