package com.Apothic0n.StratosphericalExpansion.frontier;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.TerrainNoises;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Builds the terrain noises from the mod's noise files, seeded the way the overworld's legacy random state seeds them. */
public final class TestNoises {
    private TestNoises() {}

    public static TerrainNoises create(long seed) {
        PositionalRandomFactory random = new LegacyRandomSource(seed).forkPositional();
        return new TerrainNoises(key -> NormalNoise.create(random.fromHashOf(key.resourceKey.location()), parameters(key)));
    }

    private static NormalNoise.NoiseParameters parameters(TerrainNoises.Key key) {
        String path = "/data/strato/worldgen/noise/frontier/" + key.name().toLowerCase() + ".json";
        try (InputStream stream = TestNoises.class.getResourceAsStream(path)) {
            JsonObject json = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            DoubleArrayList amplitudes = new DoubleArrayList();
            json.getAsJsonArray("amplitudes").forEach(value -> amplitudes.add(value.getAsDouble()));
            return new NormalNoise.NoiseParameters(json.get("firstOctave").getAsInt(), amplitudes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
