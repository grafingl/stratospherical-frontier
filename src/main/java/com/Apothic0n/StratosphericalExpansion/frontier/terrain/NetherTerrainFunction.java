package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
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
 * The Nether terrain density: the vanilla Nether when floating islands are off, otherwise the islands with the
 * vanilla cave noise inside them. Settings are taken when the world's random state wires the noises.
 */
public final class NetherTerrainFunction implements DensityFunction {
    public static final MapCodec<NetherTerrainFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("original").forGetter(f -> f.original),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("caves").forGetter(f -> f.caves),
            Codec.unboundedMap(Codec.STRING, NoiseHolder.CODEC).fieldOf("noises").forGetter(f -> f.noises)
    ).apply(instance, (original, caves, noises) -> new NetherTerrainFunction(original, caves, noises, null)));

    private static final KeyDispatchDataCodec<NetherTerrainFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);
    private static final double DENSITY_BOUND = 100;

    private final DensityFunction original;
    private final DensityFunction caves;
    private final Map<String, NoiseHolder> noises;
    @Nullable
    private final NetherIslands islands;

    private NetherTerrainFunction(DensityFunction original, DensityFunction caves, Map<String, NoiseHolder> noises, @Nullable NetherIslands islands) {
        this.original = original;
        this.caves = caves;
        this.noises = noises;
        this.islands = islands;
    }

    @Nullable
    public NetherIslands islands() {
        return islands;
    }

    @Override
    public double compute(FunctionContext context) {
        if (islands == null) {
            return original.compute(context);
        }
        NetherIslands.Column column = new NetherIslands.Column();
        islands.fill(column, context.blockX(), context.blockZ());
        return islands.density(column, context.blockY(), caves.compute(context));
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        if (islands == null) {
            original.fillArray(values, provider);
            return;
        }
        caves.fillArray(values, provider);
        NetherIslands.Column column = new NetherIslands.Column();
        boolean filled = false;
        for (int i = 0; i < values.length; i++) {
            FunctionContext context = provider.forIndex(i);
            if (!filled || column.x != context.blockX() || column.z != context.blockZ()) {
                islands.fill(column, context.blockX(), context.blockZ());
                filled = true;
            }
            values[i] = islands.density(column, context.blockY(), values[i]);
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
        NetherIslands bound = changed ? bind(mapped) : islands;
        return visitor.apply(new NetherTerrainFunction(original.mapAll(visitor), caves.mapAll(visitor), mapped, bound));
    }

    @Nullable
    private static NetherIslands bind(Map<String, NoiseHolder> holders) {
        FrontierSettings settings = ActiveSettings.get();
        if (!settings.enabled(FrontierParams.NETHER_ENABLED)) {
            return null;
        }
        for (TerrainNoises.Key key : TerrainNoises.Key.values()) {
            NoiseHolder holder = holders.get(key.name().toLowerCase());
            if (holder == null || holder.noise() == null) {
                return null;
            }
        }
        return new NetherIslands(settings, new TerrainNoises(key -> holders.get(key.name().toLowerCase()).noise()));
    }

    @Override
    public double minValue() {
        return islands == null ? original.minValue() : -DENSITY_BOUND;
    }

    @Override
    public double maxValue() {
        return islands == null ? original.maxValue() : DENSITY_BOUND;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DISPATCH;
    }
}
