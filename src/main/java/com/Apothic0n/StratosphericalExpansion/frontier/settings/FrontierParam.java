package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import net.minecraft.util.Mth;

/**
 * One adjustable world generation parameter: its range, step, unit and value in the balanced world.
 * Labels and descriptions come from the language files under {@code strato.param.<id>}.
 */
public record FrontierParam(String id, Category category, Kind kind, Unit unit, double min, double max, double step,
                            double defaultValue, boolean advanced, String illustration) {

    public enum Category { ISLANDS, HEIGHT, START, BEDROCK, ORES, WATER, FORMS, EXTRA, NETHER }

    public enum Kind { SLIDER, TOGGLE }

    public enum Unit { BLOCKS, HEIGHT, PERCENT, MULTIPLIER, AREA, COUNT, NONE }

    public double clamp(double value) {
        if (Double.isNaN(value)) {
            return defaultValue;
        }
        double clamped = Mth.clamp(value, min, max);
        if (id.startsWith("sphere.") && step == 2) return min + Math.round((clamped - min) / step) * step;
        return step > 0 ? Math.round(clamped / step) * step : clamped;
    }

    public boolean isValid(double value) {
        return !Double.isNaN(value) && value >= min && value <= max;
    }

    public String translationKey() {
        return "strato.param." + id;
    }

    public String descriptionKey() {
        return translationKey() + ".desc";
    }
}
