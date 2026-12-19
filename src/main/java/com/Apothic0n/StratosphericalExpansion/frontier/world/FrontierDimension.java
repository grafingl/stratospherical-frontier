package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.mixin.NoiseBasedChunkGeneratorAccessor;
import com.google.common.base.Suppliers;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.Set;

/**
 * Puts the island terrain into the overworld and, when floating islands are on there, the Nether, while leaving the
 * biome sources alone, so whichever biome lists the data packs define (vanilla, Terralith and similar packs, plus
 * TerraBlender regions) are what the islands are covered with.
 */
public final class FrontierDimension {
    public static final ResourceKey<NoiseGeneratorSettings> ISLAND_SETTINGS =
            ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "overworld"));
    public static final ResourceKey<NoiseGeneratorSettings> NETHER_ISLAND_SETTINGS =
            ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "nether"));
    /** A lava level below the bottom of the Nether: no lava ocean. */
    private static final int NO_LAVA = -64;
    /** Terrain of the overworld presets the islands take the place of. */
    private static final Set<ResourceKey<NoiseGeneratorSettings>> REPLACED = Set.of(
            NoiseGeneratorSettings.OVERWORLD, NoiseGeneratorSettings.LARGE_BIOMES, NoiseGeneratorSettings.AMPLIFIED);

    private FrontierDimension() {}

    /** The island terrain in place of an overworld terrain, or the given terrain when it is not one. */
    public static Holder<NoiseGeneratorSettings> islandSettings(Holder<NoiseGeneratorSettings> settings,
                                                                HolderGetter<NoiseGeneratorSettings> lookup) {
        for (ResourceKey<NoiseGeneratorSettings> key : REPLACED) {
            if (settings.is(key)) {
                return lookup.getOrThrow(ISLAND_SETTINGS);
            }
        }
        return settings;
    }

    /**
     * Swaps the terrain of the server's dimensions for the given world settings. Runs before the levels are created
     * and before TerraBlender reads the terrain to pick the surface rules of each dimension.
     */
    public static void apply(MinecraftServer server, FrontierSettings settings) {
        RegistryAccess registries = server.registryAccess();
        Registry<LevelStem> stems = registries.registryOrThrow(Registries.LEVEL_STEM);
        HolderGetter<NoiseGeneratorSettings> lookup = registries.lookupOrThrow(Registries.NOISE_SETTINGS);
        if (stems.get(LevelStem.OVERWORLD) instanceof LevelStem overworld && overworld.generator() instanceof NoiseBasedChunkGenerator generator) {
            Holder<NoiseGeneratorSettings> islands = islandSettings(generator.generatorSettings(), lookup);
            if (islands != generator.generatorSettings()) {
                replaceSettings(generator, islands);
            }
        }
        if (settings.enabled(FrontierParams.NETHER_ENABLED) && stems.get(LevelStem.NETHER) instanceof LevelStem nether
                && nether.generator() instanceof NoiseBasedChunkGenerator generator && generator.generatorSettings().is(NoiseGeneratorSettings.NETHER)) {
            replaceSettings(generator, Holder.direct(withLavaLevel(lookup.getOrThrow(NETHER_ISLAND_SETTINGS).value(),
                    settings.enabled(FrontierParams.NETHER_LAVA_OCEAN) ? (int) settings.get(FrontierParams.NETHER_LAVA_LEVEL) : NO_LAVA)));
        }
    }

    private static void replaceSettings(NoiseBasedChunkGenerator generator, Holder<NoiseGeneratorSettings> settings) {
        NoiseBasedChunkGeneratorAccessor accessor = (NoiseBasedChunkGeneratorAccessor) generator;
        accessor.strato$setSettings(settings);
        accessor.strato$setGlobalFluidPicker(Suppliers.memoize(() -> NoiseBasedChunkGeneratorAccessor.strato$createFluidPicker(settings.value())));
    }

    /** The lava ocean of the Nether is its sea: everything open below the sea level fills with lava. */
    private static NoiseGeneratorSettings withLavaLevel(NoiseGeneratorSettings base, int lavaLevel) {
        return new NoiseGeneratorSettings(base.noiseSettings(), base.defaultBlock(), base.defaultFluid(), base.noiseRouter(),
                base.surfaceRule(), base.spawnTarget(), lavaLevel, base.disableMobGeneration(), base.aquifersEnabled(),
                base.oreVeinsEnabled(), base.useLegacyRandomSource());
    }
}
