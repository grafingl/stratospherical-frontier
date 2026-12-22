package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.ticks.ScheduledTick;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** A virtual floor only for fluid routing, never for entities or block placement. */
public final class VoidFloor {
    private static final net.minecraft.resources.ResourceLocation SALT =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("strato", "void_pools");

    private VoidFloor() {}

    public static int percent() {
        return (int) ActiveSettings.get().get(FrontierParams.VOID_POOLS);
    }

    // Sample one seeded patch per four blocks so adjacent columns of a wide fall stay together.
    public static boolean pools(int salt, int x, int z, int percent) {
        if (percent <= 0) return false;
        if (percent >= 100) return true;
        long key = ((long) (x >> 2) * 341873128712L + (z >> 2) * 132897987541L) ^ salt;
        key = (key ^ (key >>> 30)) * 0xbf58476d1ce4e5b9L;
        key = (key ^ (key >>> 27)) * 0x94d049bb133111ebL;
        return Math.floorMod(key ^ (key >>> 31), 100) < percent;
    }

    public static boolean active(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD
                && FrontierWorlds.terrainOf(level.getChunkSource().randomState()) != null;
    }

    public static int salt(ServerLevel level) {
        return level.getChunkSource().randomState().getOrCreateRandomFactory(SALT).at(0, 0, 0).nextInt();
    }

    // Old waterfalls have no pending tick. Wake only the bottom of an existing fall.
    public static void onLoad(ChunkEvent.Load event) {
        if (percent() == 0 || event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof LevelChunk chunk) || chunk.getSection(0).hasOnlyAir()
                || !active(level)) return;
        var pos = chunk.getPos();
        int salt = salt(level);
        int y = level.getMinBuildHeight();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                var state = chunk.getFluidState(x, y, z);
                if (state.getType() instanceof FlowingFluid && (state.isSource() || state.getValue(FlowingFluid.FALLING))
                        && pools(salt, x, z, percent())) {
                    chunk.getFluidTicks().schedule(new ScheduledTick<>(state.getType(), new BlockPos(x, y, z),
                            level.getGameTime() + 1, level.nextSubTickCount()));
                }
            }
        }
    }
}
