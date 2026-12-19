package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import net.minecraft.network.chat.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Turns parameter values into text with their unit, and parses typed values back. */
public final class ValueFormat {
    private static final DecimalFormat WHOLE = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private static final DecimalFormat FRACTION = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private ValueFormat() {}

    /** The bare number, as typed into the value field. */
    public static String number(FrontierParam param, double value) {
        return param.step() < 1 ? FRACTION.format(value) : WHOLE.format(value);
    }

    public static Component withUnit(FrontierParam param, double value) {
        if (param.kind() == FrontierParam.Kind.TOGGLE) {
            return Component.translatable(value >= 0.5 ? "options.on" : "options.off");
        }
        return Component.translatable("strato.unit." + param.unit().name().toLowerCase(Locale.ROOT), number(param, value));
    }

    /** The typed value, or NaN when it is not a number. */
    public static double parse(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
