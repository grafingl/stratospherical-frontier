package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * An immutable set of parameter values. Values not stored here fall back to the parameter default,
 * so files written by older versions or by hand stay readable.
 */
public final class FrontierSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final Codec<FrontierSettings> CODEC = Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
            .xmap(FrontierSettings::of, FrontierSettings::values);

    public static final FrontierSettings DEFAULTS = new FrontierSettings(Map.of());

    private final Map<String, Double> values;

    private FrontierSettings(Map<String, Double> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /** Keeps only known parameters and puts every value into its allowed range. */
    public static FrontierSettings of(Map<String, Double> raw) {
        Map<String, Double> clean = new TreeMap<>();
        raw.forEach((id, value) -> FrontierParams.byId(id).ifPresent(param -> clean.put(id, param.clamp(value))));
        return new FrontierSettings(clean);
    }

    public double get(FrontierParam param) {
        Double value = values.get(param.id());
        return value != null ? value : param.defaultValue();
    }

    public float getFloat(FrontierParam param) {
        return (float) get(param);
    }

    public boolean enabled(FrontierParam param) {
        return get(param) >= 0.5;
    }

    /** Fraction of a percent parameter: 100% is 1.0. */
    public double fraction(FrontierParam param) {
        return get(param) / 100.0;
    }

    public boolean isFrontier() {
        return enabled(FrontierParams.MODE);
    }

    public FrontierSettings with(FrontierParam param, double value) {
        Map<String, Double> copy = new LinkedHashMap<>(values);
        copy.put(param.id(), param.clamp(value));
        return of(copy);
    }

    public FrontierSettings withAll(FrontierSettings overrides) {
        Map<String, Double> copy = new LinkedHashMap<>(values);
        copy.putAll(overrides.values);
        return of(copy);
    }

    /** Every parameter with an explicit value, including mod ore entries. */
    public Map<String, Double> values() {
        return values;
    }

    /** All parameters with their effective values, as written to settings files. */
    public FrontierSettings complete() {
        Map<String, Double> copy = new LinkedHashMap<>();
        FrontierParams.all().forEach(param -> copy.put(param.id(), get(param)));
        copy.putAll(values);
        return of(copy);
    }

    /** Whether both settings give the same value to every parameter the filter accepts. */
    public boolean sameAs(FrontierSettings other, Predicate<FrontierParam> filter) {
        return FrontierParams.all().stream().filter(filter).allMatch(param -> get(param) == other.get(param));
    }

    /** The explicit values of the parameters the filter accepts. */
    public FrontierSettings only(Predicate<FrontierParam> filter) {
        Map<String, Double> kept = new LinkedHashMap<>();
        values.forEach((id, value) -> FrontierParams.byId(id).filter(filter).ifPresent(param -> kept.put(id, value)));
        return new FrontierSettings(kept);
    }

    public String toJson() {
        JsonElement json = CODEC.encodeStart(JsonOps.INSTANCE, complete()).getOrThrow();
        return GSON.toJson(json);
    }

    public static Optional<FrontierSettings> fromJson(String text) {
        try {
            JsonElement json = JsonParser.parseString(text);
            if (!(json instanceof JsonObject)) {
                return Optional.empty();
            }
            return CODEC.parse(JsonOps.INSTANCE, json).result();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FrontierSettings settings && settings.complete().values.equals(complete().values);
    }

    @Override
    public int hashCode() {
        return complete().values.hashCode();
    }
}
