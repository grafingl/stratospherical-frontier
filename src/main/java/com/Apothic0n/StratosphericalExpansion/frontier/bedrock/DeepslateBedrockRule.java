package com.Apothic0n.StratosphericalExpansion.frontier.bedrock;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules;

import java.util.List;
import java.util.Set;

/**
 * Wraps the overworld surface rules and turns a few deepslate blocks inside very low islands into bedrock, and
 * with the underside option also on their underside.
 * The placement only depends on the column shape and the world seed, so it is the same whatever order the
 * chunks generate in.
 */
public final class DeepslateBedrockRule implements SurfaceRules.RuleSource {
    public static final ResourceLocation RANDOM_NAME = ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "island_bedrock");
    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();

    /** Below this height the overworld rules always make deepslate. */
    private static final int ALWAYS_DEEPSLATE_Y = 0;
    /** Blocks between bedrock and air above it, and below it inside the island, so it never shows on the top surface. */
    private static final int SURFACE_MARGIN = 3;

    private final SurfaceRules.RuleSource inner;
    private final Set<ResourceKey<Biome>> highDeepslateBiomes;
    private final int highDeepslateTop;

    /**
     * @param highDeepslateBiomes biomes whose rules keep making deepslate up to {@code highDeepslateTop};
     *                            elsewhere deepslate ends at about y 0
     */
    public DeepslateBedrockRule(SurfaceRules.RuleSource inner, Set<ResourceKey<Biome>> highDeepslateBiomes, int highDeepslateTop) {
        this.inner = inner;
        this.highDeepslateBiomes = Set.copyOf(highDeepslateBiomes);
        this.highDeepslateTop = highDeepslateTop;
    }

    @Override
    public SurfaceRules.SurfaceRule apply(SurfaceRules.Context context) {
        SurfaceRules.SurfaceRule innerRule = inner.apply(context);
        FrontierSettings settings = ActiveSettings.get();
        if (!settings.isFrontier()) {
            return innerRule;
        }
        BedrockPattern pattern = BedrockPattern.of(settings, context.randomState.getOrCreateRandomFactory(RANDOM_NAME).at(0, 0, 0).nextLong());
        if (pattern == null) {
            return innerRule;
        }
        return (x, y, z) -> {
            BlockState state = innerRule.tryApply(x, y, z);
            boolean deepslate = state == null ? y <= ALWAYS_DEEPSLATE_Y : state.is(Blocks.DEEPSLATE);
            if (deepslate && canHoldBedrock(context, pattern, y) && pattern.isBedrock(x, y, z)) {
                return BEDROCK;
            }
            return state;
        };
    }

    private boolean canHoldBedrock(SurfaceRules.Context context, BedrockPattern pattern, int y) {
        int runTop = y + context.stoneDepthAbove - 1;
        if (runTop > pattern.maxIslandTop() || context.stoneDepthAbove <= SURFACE_MARGIN) {
            return false;
        }
        if (pattern.onUnderside(context.stoneDepthBelow)) {
            return true;
        }
        if (context.stoneDepthBelow <= SURFACE_MARGIN) {
            return false;
        }
        int runBottom = y - context.stoneDepthBelow + 1;
        Holder<Biome> biome = context.biome.get();
        int deepslateLine = biome.unwrapKey().filter(highDeepslateBiomes::contains).isPresent() ? highDeepslateTop : ALWAYS_DEEPSLATE_Y;
        int deepslateTop = Math.min(runTop - SURFACE_MARGIN, deepslateLine);
        return pattern.inBand(runBottom, deepslateTop, y);
    }

    @Override
    public KeyDispatchDataCodec<? extends SurfaceRules.RuleSource> codec() {
        return CODEC;
    }

    public static final MapCodec<DeepslateBedrockRule> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SurfaceRules.RuleSource.CODEC.fieldOf("rules").forGetter(rule -> rule.inner),
            ResourceKey.codec(Registries.BIOME).listOf().xmap(Set::copyOf, List::copyOf).fieldOf("high_deepslate_biomes").forGetter(rule -> rule.highDeepslateBiomes),
            Codec.INT.fieldOf("high_deepslate_top").forGetter(rule -> rule.highDeepslateTop)
    ).apply(instance, DeepslateBedrockRule::new));

    private static final KeyDispatchDataCodec<DeepslateBedrockRule> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
}
