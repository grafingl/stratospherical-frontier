package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import com.Apothic0n.StratosphericalExpansion.frontier.bedrock.BedrockPattern;
import com.Apothic0n.StratosphericalExpansion.frontier.bedrock.DeepslateBedrockRule;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.TerrainNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierDimension;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

import javax.annotation.Nullable;

/**
 * Everything the preview needs to draw one seed with one set of settings: the same seeded noises, biome source and
 * bedrock pattern a world created from the screen gets, without generating any chunks.
 */
public final class PreviewWorld {
    private final RandomState randomState;
    private final BiomeSource biomeSource;
    private final FrontierSettings settings;
    @Nullable
    private final IslandTerrain terrain;
    @Nullable
    private final BedrockPattern bedrock;

    private PreviewWorld(RandomState randomState, BiomeSource biomeSource, FrontierSettings settings) {
        this.randomState = randomState;
        this.biomeSource = biomeSource;
        this.settings = settings;
        this.terrain = settings.isFrontier()
                ? new IslandTerrain(settings, new TerrainNoises(key -> randomState.getOrCreateNoise(key.resourceKey)))
                : null;
        this.bedrock = settings.isFrontier()
                ? BedrockPattern.of(settings, randomState.getOrCreateRandomFactory(DeepslateBedrockRule.RANDOM_NAME).at(0, 0, 0).nextLong())
                : null;
    }

    /** The preview of the overworld the creation screen would create, or null if it is not a noise overworld. */
    @Nullable
    public static PreviewWorld create(WorldCreationContext context, long seed, FrontierSettings settings) {
        LevelStem overworld = context.datapackDimensions().get(LevelStem.OVERWORLD);
        if (overworld == null) {
            overworld = context.selectedDimensions().dimensions().get(LevelStem.OVERWORLD);
        }
        if (overworld == null || !(overworld.generator() instanceof NoiseBasedChunkGenerator generator)) {
            return null;
        }
        Holder<NoiseGeneratorSettings> terrain = FrontierDimension.islandSettings(generator.generatorSettings(),
                context.worldgenLoadContext().lookupOrThrow(Registries.NOISE_SETTINGS));
        RandomState randomState = RandomState.create(terrain.value(),
                context.worldgenLoadContext().lookupOrThrow(Registries.NOISE), seed);
        return new PreviewWorld(randomState, generator.getBiomeSource(), settings);
    }

    public FrontierSettings settings() {
        return settings;
    }

    /** The island terrain, or null when the settings ask for the original generation, which has no preview. */
    @Nullable
    public IslandTerrain terrain() {
        return terrain;
    }

    @Nullable
    public BedrockPattern bedrock() {
        return bedrock;
    }

    public Holder<Biome> biome(int x, int y, int z) {
        return biomeSource.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), randomState.sampler());
    }
}
