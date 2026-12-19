package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.mixin.NoiseBasedChunkGeneratorAccessor;
import com.google.common.base.Suppliers;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.Set;

/**
 * Puts the island terrain into the overworld while leaving its biome source alone, so whichever biome list the data
 * packs define (vanilla, Terralith and similar packs, plus TerraBlender regions) is what the islands are covered with.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class FrontierDimension {
    public static final ResourceKey<NoiseGeneratorSettings> ISLAND_SETTINGS =
            ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(StratosphericalExpansion.MODID, "overworld"));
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

    /** Runs before TerraBlender, which reads the terrain to pick the surface rules of the dimension. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        LevelStem overworld = event.getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        if (overworld == null || !(overworld.generator() instanceof NoiseBasedChunkGenerator generator)) {
            return;
        }
        Holder<NoiseGeneratorSettings> current = generator.generatorSettings();
        Holder<NoiseGeneratorSettings> islands = islandSettings(current,
                event.getServer().registryAccess().lookupOrThrow(Registries.NOISE_SETTINGS));
        if (islands == current) {
            return;
        }
        NoiseBasedChunkGeneratorAccessor accessor = (NoiseBasedChunkGeneratorAccessor) generator;
        accessor.strato$setSettings(islands);
        accessor.strato$setGlobalFluidPicker(Suppliers.memoize(() -> NoiseBasedChunkGeneratorAccessor.strato$createFluidPicker(islands.value())));
    }
}
