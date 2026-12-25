package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import com.drmangotea.tfmg.content.world.resevoir.FluidReservoir;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkEvent;
import java.util.ArrayList;
import java.util.List;
import static com.drmangotea.tfmg.registry.TFMGDataAttachments.FLUID_RESERVOIR;

/** Only linked from the 1.3.3a compatibility path. Never resolve a chunk through Level during load. */
public final class CommunityOil {
    private CommunityOil() {}

    public static void load(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel server && event.getChunk() instanceof LevelChunk chunk)
            reconcile(chunk, server.getRandom());
    }

    public static void reconcile(ChunkAccess chunk, RandomSource random) {
        var old = chunk.getExistingDataOrNull(FLUID_RESERVOIR);
        List<BlockPos> actual = new ArrayList<>();
        var origin = chunk.getPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            var section = chunk.getSection(i);
            if (!section.maybeHas(state -> state.is(IslandOil.DEPOSIT))) continue;
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int index = 0; index < 4096; index++) {
                int x = index & 15, z = (index >> 4) & 15, y = index >> 8;
                if (section.getBlockState(x, y, z).is(IslandOil.DEPOSIT))
                    actual.add(new BlockPos(origin.getMinBlockX() + x, bottom + y, origin.getMinBlockZ() + z));
            }
        }
        if (actual.isEmpty()) {
            if (old == null) return;
            chunk.removeData(FLUID_RESERVOIR);
        } else if (old == null) {
            FluidReservoir.createReservoir(chunk, actual.getFirst(), random);
            for (int i = 1; i < actual.size(); i++) FluidReservoir.addToReservoir(chunk, actual.get(i));
        } else {
            if (actual.equals(old.getDeposits())) return;
            // Replace instead of mutating the list being iterated during TFMG depletion.
            chunk.setData(FLUID_RESERVOIR, new FluidReservoir(old.getReserves(), actual));
        }
        chunk.setUnsaved(true);
    }

    public static int reserves(ChunkAccess chunk) {
        var data = chunk.getExistingDataOrNull(FLUID_RESERVOIR);
        if (data == null || data.isEmpty()) return 0;
        for (BlockPos pos : data.getDeposits())
            if (chunk.getPos().equals(new net.minecraft.world.level.ChunkPos(pos))
                    && chunk.getBlockState(pos).is(IslandOil.DEPOSIT)) return data.getReserves();
        return 0;
    }
}
