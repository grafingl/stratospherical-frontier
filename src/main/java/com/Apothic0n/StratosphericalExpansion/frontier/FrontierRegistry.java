package com.Apothic0n.StratosphericalExpansion.frontier;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.bedrock.DeepslateBedrockRule;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.FrontierTerrainFunction;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherTerrainFunction;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the island terrain density functions and the bedrock surface rule. */
public final class FrontierRegistry {
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, StratosphericalExpansion.MODID);
    private static final DeferredRegister<MapCodec<? extends SurfaceRules.RuleSource>> SURFACE_RULES =
            DeferredRegister.create(Registries.MATERIAL_RULE, StratosphericalExpansion.MODID);

    static {
        DENSITY_FUNCTIONS.register("frontier_terrain", () -> FrontierTerrainFunction.CODEC);
        DENSITY_FUNCTIONS.register("nether_terrain", () -> NetherTerrainFunction.CODEC);
        SURFACE_RULES.register("island_bedrock", () -> DeepslateBedrockRule.MAP_CODEC);
    }

    private FrontierRegistry() {}

    public static void register(IEventBus modBus) {
        DENSITY_FUNCTIONS.register(modBus);
        SURFACE_RULES.register(modBus);
    }
}
