package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Add terrain before the underground pieces carve their rooms. Never write into a neighbour. */
public final class DungeonCover {
    private static final int MARGIN = 10;
    private DungeonCover() {}

    public static boolean underground(StructureManager manager,Structure structure) {
        return YungTerrain.cover(YungTerrain.style(manager,structure),ActiveSettings.get(),underground(structure));
    }

    public static boolean underground(Structure structure) {
        return structure.step() == GenerationStep.Decoration.UNDERGROUND_STRUCTURES
                || structure.step() == GenerationStep.Decoration.UNDERGROUND_DECORATION
                || structure.type() == StructureType.STRONGHOLD;
    }

    public static void fill(StructureManager manager, ChunkAccess chunk, IslandTerrain terrain, long seed) {
        IslandLife.gardens(chunk, terrain, seed);
        if (!ActiveSettings.get().enabled(DUNGEON_COVER)) return;
        var pos = chunk.getPos();
        var column = new IslandTerrain.Column();
        column.x = Double.NaN;
        for (var start : manager.startsForStructure(pos, s -> DungeonCover.underground(manager,s))) {
            for (var piece : start.getPieces()) {
                var box = YungTerrain.envelope(YungTerrain.style(manager,start.getStructure()),piece.getBoundingBox(),chunk.getMaxBuildHeight());
                if (!box.intersects(pos.getMinBlockX() - MARGIN, pos.getMinBlockZ() - MARGIN,
                        pos.getMaxBlockX() + MARGIN, pos.getMaxBlockZ() + MARGIN)) continue;
                cover(box, pos.getMinBlockX(), pos.getMinBlockZ(), chunk.getMinBuildHeight(),
                        chunk.getMaxBuildHeight(), cursor -> {
                            if (!chunk.getBlockState(cursor).isAir()) return;
                            if (column.x != cursor.getX() || column.z != cursor.getZ())
                                terrain.fill(column, cursor.getX(), cursor.getZ());
                            // Repair cuts inside terrain only. Never extrude a piece into open sky.
                            if (terrain.density(column, cursor.getY()) > 0) {
                                chunk.setBlockState(cursor, (cursor.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE)
                                        .defaultBlockState(), false);
                            }
                        });
            }
        }
    }

    // Round each piece separately so an L-shaped corridor doesn't create a giant square slab.
    static void cover(BoundingBox box, int x0, int z0, int minY, int maxY,
                      java.util.function.Consumer<BlockPos.MutableBlockPos> write) {
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = Math.max(x0, box.minX() - MARGIN); x <= Math.min(x0 + 15, box.maxX() + MARGIN); x++) {
            int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
            for (int z = Math.max(z0, box.minZ() - MARGIN); z <= Math.min(z0 + 15, box.maxZ() + MARGIN); z++) {
                int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
                double radius = 8 + Math.sin(x * 0.21 + z * 0.13) + Math.cos(z * 0.34 - x * 0.09);
                double remaining = radius * radius - dx * dx - dz * dz;
                if (remaining < 0) continue;
                int depth = (int) Math.sqrt(remaining);
                int top = Math.min(maxY - 1, box.maxY() + depth);
                for (int y = Math.max(minY, box.minY() - depth); y <= top; y++) {
                    write.accept(cursor.set(x, y, z));
                }
            }
        }
    }
}
