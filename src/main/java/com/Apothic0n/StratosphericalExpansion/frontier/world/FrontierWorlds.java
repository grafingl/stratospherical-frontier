package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.FrontierTerrainFunction;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherIslands;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherTerrainFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Finds the island terrains inside a world's random state, telling the island dimensions apart from other levels. */
public final class FrontierWorlds {
    private static final Map<RandomState, Optional<IslandTerrain>> TERRAIN = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<RandomState, Optional<NetherIslands>> NETHER = Collections.synchronizedMap(new WeakHashMap<>());

    private FrontierWorlds() {}

    /** The island terrain this random state generates, or null for the original generation and other dimensions. */
    @Nullable
    public static IslandTerrain terrainOf(RandomState randomState) {
        return TERRAIN.computeIfAbsent(randomState, state -> Optional.ofNullable(find(state.router().finalDensity()))).orElse(null);
    }

    /** The floating Nether islands this random state generates, or null for any other terrain. */
    @Nullable
    public static NetherIslands netherIslandsOf(RandomState randomState) {
        return NETHER.computeIfAbsent(randomState, state -> Optional.ofNullable(findNether(state.router().finalDensity()))).orElse(null);
    }

    @Nullable
    private static NetherIslands findNether(DensityFunction root) {
        NetherIslands[] found = new NetherIslands[1];
        root.mapAll(function -> {
            if (function instanceof NetherTerrainFunction nether && nether.islands() != null) {
                found[0] = nether.islands();
            }
            return function;
        });
        return found[0];
    }

    @Nullable
    private static IslandTerrain find(DensityFunction root) {
        IslandTerrain[] found = new IslandTerrain[1];
        root.mapAll(function -> {
            if (function instanceof FrontierTerrainFunction frontier && frontier.terrain() != null) {
                found[0] = frontier.terrain();
            }
            return function;
        });
        return found[0];
    }
}
