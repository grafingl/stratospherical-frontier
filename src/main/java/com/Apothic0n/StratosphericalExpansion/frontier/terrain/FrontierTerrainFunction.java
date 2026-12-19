package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The overworld terrain density. With the original generation it returns the mod's original density
 * unchanged; otherwise it returns the island terrain. The settings are taken when the world's random state
 * wires the noises, so every chunk of one world uses the same settings.
 */
public final class FrontierTerrainFunction implements DensityFunction {
    public static final MapCodec<FrontierTerrainFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("original").forGetter(f -> f.original),
            Codec.unboundedMap(Codec.STRING, NoiseHolder.CODEC).fieldOf("noises").forGetter(f -> f.noises)
    ).apply(instance, (original, noises) -> new FrontierTerrainFunction(original, noises, null)));

    private static final KeyDispatchDataCodec<FrontierTerrainFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);
    private static final double DENSITY_BOUND = 100;

    private final DensityFunction original;
    private final Map<String, NoiseHolder> noises;
    @Nullable
    private final IslandTerrain terrain;

    private FrontierTerrainFunction(DensityFunction original, Map<String, NoiseHolder> noises, @Nullable IslandTerrain terrain) {
        this.original = original;
        this.noises = noises;
        this.terrain = terrain;
    }

    @Nullable
    public IslandTerrain terrain() {
        return terrain;
    }

    @Override
    public double compute(FunctionContext context) {
        if (terrain == null) {
            return original.compute(context);
        }
        IslandTerrain.Column column = terrain.column(context.blockX(), context.blockZ());
        return terrain.density(column, context.blockY());
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        if (terrain == null) {
            original.fillArray(values, provider);
            return;
        }
        IslandTerrain.Column column = new IslandTerrain.Column();
        boolean filled = false;
        for (int i = 0; i < values.length; i++) {
            FunctionContext context = provider.forIndex(i);
            if (!filled || column.x != context.blockX() || column.z != context.blockZ()) {
                terrain.fill(column, context.blockX(), context.blockZ());
                filled = true;
            }
            values[i] = terrain.density(column, context.blockY());
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        Map<String, NoiseHolder> mapped = new LinkedHashMap<>();
        boolean changed = false;
        for (Map.Entry<String, NoiseHolder> entry : noises.entrySet()) {
            NoiseHolder holder = visitor.visitNoise(entry.getValue());
            changed |= holder != entry.getValue();
            mapped.put(entry.getKey(), holder);
        }
        IslandTerrain boundTerrain = changed ? bind(mapped) : terrain;
        return visitor.apply(new FrontierTerrainFunction(original.mapAll(visitor), mapped, boundTerrain));
    }

    @Nullable
    private static IslandTerrain bind(Map<String, NoiseHolder> holders) {
        FrontierSettings settings = ActiveSettings.get();
        if (!settings.isFrontier()) {
            return null;
        }
        for (TerrainNoises.Key key : TerrainNoises.Key.values()) {
            NoiseHolder holder = holders.get(key.name().toLowerCase());
            if (holder == null || holder.noise() == null) {
                return null;
            }
        }
        TerrainNoises terrainNoises = new TerrainNoises(key -> holders.get(key.name().toLowerCase()).noise());
        return new IslandTerrain(settings, terrainNoises);
    }

    @Override
    public double minValue() {
        return terrain == null ? original.minValue() : -DENSITY_BOUND;
    }

    @Override
    public double maxValue() {
        return terrain == null ? original.maxValue() : DENSITY_BOUND;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DISPATCH;
    }
}
