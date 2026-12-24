package com.Apothic0n.StratosphericalExpansion.frontier.ore;

import com.Apothic0n.StratosphericalExpansion.core.objects.StratoBlocks;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import net.neoforged.fml.ModList;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.neoforged.neoforge.common.Tags;

import javax.annotation.Nullable;
import java.util.Optional;

import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

/**
 * Scales every ore vein attempt in the island overworld and the floating Nether: how many veins are placed grows with
 * the distance to the dimension's origin, and in the overworld each ore has its own frequency, vein size and height
 * range. Works on any ore made with the vanilla ore features, so ores of other mods follow the distance too.
 */
public final class OreScaling {
    private static final ThreadLocal<Boolean> PLACING = ThreadLocal.withInitial(() -> false);
    private static final int ROCK_SEARCH = 12;

    private OreScaling() {}

    /** Places the scaled attempts for one vanilla attempt, or returns null to let the feature run unchanged. */
    @Nullable
    public static Boolean place(Feature<OreConfiguration> feature, FeaturePlaceContext<OreConfiguration> context) {
        if (PLACING.get()) {
            return null;
        }
        FrontierSettings settings = ActiveSettings.get();
        ResourceKey<Level> dimension = context.level().getLevel().dimension();
        boolean overworld = dimension == Level.OVERWORLD && settings.isFrontier();
        boolean nether = dimension == Level.NETHER && settings.enabled(NETHER_ENABLED);
        OreConfiguration config = context.config();
        if (config.targetStates.isEmpty()) {
            return null;
        }
        BlockState ore = config.targetStates.get(0).state;
        // The biome modifier also matches vanilla Overworld biomes shared by other presets.
        if (ore.is(StratoBlocks.COIN_ORE.get()) && (!overworld || !ModList.get().isLoaded("numismatics"))) {
            return false;
        }
        if ((!overworld && !nether) || !ore.is(Tags.Blocks.ORES)) {
            return null;
        }
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        double distance = Math.sqrt((double) origin.getX() * origin.getX() + (double) origin.getZ() * origin.getZ());
        OreRule rule = overworld ? OreRule.of(settings, ore.getBlock()) : OreRule.UNCHANGED;
        double amount = rule.frequency() * (overworld
                ? distanceMultiplier(settings, distance)
                : netherMultiplier(settings, distance, ore.is(Blocks.ANCIENT_DEBRIS)));
        // Preserve the original feature, its random stream and horizontal position.
        if (overworld && !rule.hasHeightRange() && amount == 1 && rule.size() == 1) return null;
        int attempts = Mth.floor(amount);
        if (amount != attempts && random.nextDouble() < amount - attempts) {
            attempts++;
        }
        if (attempts == 0) {
            return false;
        }
        int size = Math.max(1, Math.round(config.size * (float) rule.size()));
        OreConfiguration scaled = size == config.size ? config : new OreConfiguration(config.targetStates, size, config.discardChanceOnAirExposure);

        boolean placed = false;
        PLACING.set(true);
        try {
            for (int i = 0; i < attempts; i++) {
                BlockPos pos = origin;
                if (i > 0) {
                    pos = new BlockPos((origin.getX() & ~15) + random.nextInt(16), origin.getY(), (origin.getZ() & ~15) + random.nextInt(16));
                }
                if (rule.hasHeightRange()) {
                    int sampled = rule.sampleY(random, settings.enabled(ORE_UNIFORM));
                    pos = pos.atY(sampled);
                    if (!settings.enabled(ORE_UNIFORM)) pos = intoRock(context.level(), pos, size);
                    pos = pos.atY(Mth.clamp(pos.getY(), rule.minY(), rule.maxY()));
                }
                if (!overworld) pos = intoRock(context.level(), pos, size);
                placed |= feature.place(new FeaturePlaceContext<>(Optional.empty(), context.level(), context.chunkGenerator(), random, pos, scaled));
            }
        } finally {
            PLACING.set(false);
        }
        return placed;
    }

    /**
     * Moves a vein that starts in rock away from the rock's upper and lower faces, so it is not cut off by the sky.
     * A vein starting in the air stays where it is and fails as usual, so the chance to hit rock still follows how
     * much rock there is, while thin far islands keep whole veins.
     */
    private static BlockPos intoRock(WorldGenLevel level, BlockPos pos, int size) {
        if (!level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
            return pos;
        }
        int margin = Mth.ceil(size / 16.0f) + 2;
        int top = pos.getY();
        while (top - pos.getY() < ROCK_SEARCH && level.getBlockState(pos.atY(top + 1)).is(BlockTags.BASE_STONE_OVERWORLD)) {
            top++;
        }
        int bottom = pos.getY();
        while (pos.getY() - bottom < ROCK_SEARCH && level.getBlockState(pos.atY(bottom - 1)).is(BlockTags.BASE_STONE_OVERWORLD)) {
            bottom--;
        }
        if (top - bottom < 2 * margin) {
            return pos.atY((top + bottom) / 2);
        }
        return pos.atY(Mth.clamp(pos.getY(), bottom + margin, top - margin));
    }

    /** Vein count multiplier at a horizontal distance from the world origin, capped by the maximum multiplier. */
    public static double distanceMultiplier(FrontierSettings settings, double distance) {
        if (!settings.enabled(ORE_DISTANCE)) {
            return 1;
        }
        double start = settings.get(ORE_START);
        double max = Math.max(start, settings.get(ORE_MAX));
        double progress = Mth.clamp(distance / settings.get(ORE_MAX_DISTANCE), 0, 1);
        return start + (max - start) * Math.pow(progress, 1 / settings.fraction(ORE_GROWTH));
    }

    /**
     * Vein count multiplier in the Nether: from 1 at its origin up to the maximum at the full distance. Ancient debris
     * gets only part of that growth, so it stays rare.
     */
    public static double netherMultiplier(FrontierSettings settings, double distance, boolean debris) {
        double growth = settings.get(NETHER_ORE_MAX) - 1;
        if (debris) {
            growth *= settings.fraction(NETHER_DEBRIS_GROWTH);
        }
        return 1 + growth * Mth.clamp(distance / settings.get(NETHER_ORE_DISTANCE), 0, 1);
    }

    /** Frequency, vein size and height range of one ore block. */
    record OreRule(double frequency, double size, int minY, int maxY) {
        /** The ore's own frequency, size and height. */
        static final OreRule UNCHANGED = new OreRule(1, 1, 0, -1);

        static OreRule of(FrontierSettings settings, Block block) {
            return forId(settings, BuiltInRegistries.BLOCK.getKey(block));
        }

        static OreRule forId(FrontierSettings settings, ResourceLocation id) {
            Optional<FrontierParams.OreParams> vanilla = id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                    ? FrontierParams.vanillaOre(vanillaOreName(id.getPath())) : Optional.empty();
            if (vanilla.isPresent()) {
                FrontierParams.OreParams params = vanilla.get();
                if (!settings.enabled(params.customY()))
                    return new OreRule(settings.fraction(params.frequency()), settings.fraction(params.size()), 0, -1);
                int low = (int) settings.get(params.minY());
                int high = (int) settings.get(params.maxY());
                return new OreRule(settings.fraction(params.frequency()), settings.fraction(params.size()), Math.min(low, high), Math.max(low, high));
            }
            String key = id.toString();
            FrontierParam frequency = FrontierParams.modOreParam(FrontierParams.modOreId(key, "frequency"));
            FrontierParam size = FrontierParams.modOreParam(FrontierParams.modOreId(key, "size"));
            if (!settings.enabled(modOreParam(modOreId(key, "custom_y"))))
                return new OreRule(settings.fraction(frequency), settings.fraction(size), 0, -1);
            int low = (int) settings.get(modOreParam(modOreId(key, "min_y")));
            int high = (int) settings.get(modOreParam(modOreId(key, "max_y")));
            return new OreRule(settings.fraction(frequency), settings.fraction(size), Math.min(low, high), Math.max(low, high));
        }

        boolean hasHeightRange() {
            return maxY >= minY;
        }

        /** A height in the range, more likely towards its middle, like the vanilla trapezoid ore spreads. */
        int sampleY(RandomSource random, boolean uniform) {
            if (uniform) return minY + random.nextInt(maxY - minY + 1);
            int span = maxY - minY;
            return minY + Math.round((random.nextInt(span + 1) + random.nextInt(span + 1)) / 2.0f);
        }

        private static String vanillaOreName(String path) {
            String name = path.startsWith("deepslate_") ? path.substring("deepslate_".length()) : path;
            return name.endsWith("_ore") ? name.substring(0, name.length() - "_ore".length()) : name;
        }
    }
}
