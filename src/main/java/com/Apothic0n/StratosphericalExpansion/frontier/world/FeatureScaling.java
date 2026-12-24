package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.api.biome.features.types.CatchingFallFeature;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * Cave, vegetation, tree and waterfall amounts of the island overworld. Features are repeated or skipped with the
 * decoration random of their chunk, so the result stays the same for a seed and settings.
 */
public final class FeatureScaling {
    private enum Kind { TREES, VEGETATION, WATERFALLS, OTHER }

    private static final ThreadLocal<Integer> CURRENT_STEP = ThreadLocal.withInitial(() -> -1);
    private static final ThreadLocal<Float> CAVE_SIZE = ThreadLocal.withInitial(() -> 1.0f);
    private static final Map<PlacedFeature, Kind> KINDS = new ConcurrentHashMap<>();

    private static final Set<String> LUSH = Set.of(
            "minecraft:classic_vines_cave_feature", "minecraft:cave_vines",
            "minecraft:lush_caves_ceiling_vegetation", "minecraft:lush_caves_vegetation",
            "minecraft:lush_caves_clay", "minecraft:spore_blossom", "minecraft:rooted_azalea_tree",
            "strato:lush_spore_blossom", "strato:lush_cave_vines", "strato:sparse_lush_cave_vines",
            "strato:lush_cave_vine", "strato:lush_caves_vegetation", "strato:sparse_lush_caves_vegetation",
            "strato:cave_leaf_vines", "strato:cave_ceiling_shrubbery", "strato:dense_rooted_azalea_trees",
            "strato:clay_pool_with_dripleaves", "strato:dirt_pool_with_dripleaves",
            "strato:rooted_big_tall_birch_trees", "strato:rooted_tilted_tall_birch_trees",
            "strato:rooted_normal_tall_birch_trees", "strato:rooted_towering_jungle_trees",
            "strato:rooted_branching_jungle_trees", "strato:rooted_jungle_bushes");

    static boolean lushFeature(@Nullable ResourceLocation id) {
        return id != null && LUSH.contains(id.toString());
    }

    private FeatureScaling() {}

    /** Start chance of a cave or canyon with the cave density applied. */
    public static boolean isCarverStart(CarverConfiguration config, RandomSource random, boolean islandWorld) {
        double density = islandWorld ? ActiveSettings.get().fraction(CAVE_DENSITY) : 1;
        return random.nextFloat() <= Math.min(1.0, config.probability * density);
    }

    public static void beginCarving(boolean islandWorld) {
        CAVE_SIZE.set(islandWorld ? ActiveSettings.get().getFloat(com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.CAVE_SIZE) / 100.0f : 1.0f);
    }

    public static void endCarving() {
        CAVE_SIZE.set(1.0f);
    }

    public static float caveThickness(float thickness) {
        return thickness * CAVE_SIZE.get();
    }

    public static void setStep(int step) {
        CURRENT_STEP.set(step);
    }

    /** Places a decoration feature as often as the settings for its kind ask. */
    public static void place(WorldGenLevel level, PlacedFeature feature, BlockPos origin, RandomSource random, BooleanSupplier placeOnce) {
        FrontierSettings settings = ActiveSettings.get();
        FrontierParam param = settings.isFrontier() && level.getLevel().dimension() == Level.OVERWORLD ? paramFor(feature) : null;
        if (param == null) {
            placeOnce.getAsBoolean();
            return;
        }
        if (param==TREES || param==VEGETATION) {
            var t=FrontierWorlds.terrainOf(level.getLevel().getChunkSource().randomState());
            if(t!=null){
                var shape=t.forms.sample(origin.getX()+8,origin.getZ()+8);
                if(shape!=null && shape.classic() && shape.land()) return;
            }
        }
        if (lushFeature(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).getKey(feature))) {
            var terrain = FrontierWorlds.terrainOf(level.getLevel().getChunkSource().randomState());
            if (terrain != null && !terrain.column(origin.getX() + 8, origin.getZ() + 8).lush) return;
        }
        double amount = settings.fraction(param);
        int times = Mth.floor(amount);
        if (random.nextDouble() < amount - times) {
            times++;
        }
        for (int i = 0; i < times; i++) {
            placeOnce.getAsBoolean();
        }
    }

    @Nullable
    private static FrontierParam paramFor(PlacedFeature feature) {
        Kind kind = KINDS.computeIfAbsent(feature, FeatureScaling::classify);
        return switch (kind) {
            case TREES -> TREES;
            case VEGETATION -> CURRENT_STEP.get() == GenerationStep.Decoration.VEGETAL_DECORATION.ordinal() ? VEGETATION : null;
            case WATERFALLS -> WATERFALLS;
            case OTHER -> null;
        };
    }

    private static Kind classify(PlacedFeature feature) {
        ConfiguredFeature<?, ?> configured = feature.feature().value();
        if (configured.getFeatures().anyMatch(nested -> nested.feature() instanceof TreeFeature)) {
            return Kind.TREES;
        }
        if (configured.getFeatures().anyMatch(FeatureScaling::isWaterfall)) {
            return Kind.WATERFALLS;
        }
        return Kind.VEGETATION;
    }

    private static boolean isWaterfall(ConfiguredFeature<?, ?> feature) {
        if (feature.feature() instanceof CatchingFallFeature) {
            return true;
        }
        return feature.feature() instanceof SpringFeature && feature.config() instanceof SpringConfiguration spring
                && spring.state.is(FluidTags.WATER);
    }
}
