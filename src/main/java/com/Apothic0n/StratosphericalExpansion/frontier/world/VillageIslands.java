package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import java.util.List;

/** Detach an outlying group of rigid buildings before the village places its paths. */
public final class VillageIslands {
    private VillageIslands() {}

    public static boolean village(StructureManager manager, Structure structure) {
        return manager.registryAccess().registryOrThrow(Registries.STRUCTURE).wrapAsHolder(structure).is(StructureTags.VILLAGE);
    }

    static double distance(BoundingBox b, int x, int z) {
        return Math.hypot(Math.max(0, Math.max(x-b.maxX(),b.minX()-x)),
                Math.max(0, Math.max(z-b.maxZ(),b.minZ()-z)));
    }

    static boolean channel(List<BoundingBox> homes, BoundingBox outpost, int x, int z) {
        double d = distance(outpost,x,z) + 1.6*Math.sin(.28*x+.13*z) + Math.cos(z*.32);
        if (d < 7 || d > 16) return false;
        for (var home : homes) if (distance(home,x,z) < 4) return false;
        return true;
    }

    public static void generate(StructureManager manager, ChunkAccess chunk, long seed) {
        var pos = chunk.getPos();
        for (var start : manager.startsForStructure(pos,s -> village(manager,s))) {
            var origin = start.getChunkPos();
            if (Math.floorMod(seed ^ origin.x*341873128712L ^ origin.z*132897987541L, 100) >= ActiveSettings.get().get(VILLAGES)) continue;
            var homes = start.getPieces().stream().filter(p -> p instanceof PoolElementStructurePiece pool
                    && pool.getElement().getProjection() == StructureTemplatePool.Projection.RIGID)
                    .map(StructurePiece::getBoundingBox).filter(b -> b.getXSpan() >= 5 && b.getZSpan() >= 5).toList();
            if (homes.size() < 3) continue;
            var outpost = homes.stream().max(java.util.Comparator.comparingDouble(b ->
                    distance(b,origin.getMiddleBlockX(),origin.getMiddleBlockZ()))).orElseThrow();
            int y = outpost.minY();
            if (y < chunk.getMinBuildHeight()+22) continue;
            for (int x=pos.getMinBlockX(); x<=pos.getMaxBlockX(); x++) {
                for (int z=pos.getMinBlockZ(); z<=pos.getMaxBlockZ(); z++) {
                    double d = distance(outpost,x,z);
                    if (d < 6) {
                        int depth = (int)((22+4*Math.sin(x*.29)*Math.cos(z*.22))*Math.sqrt(1-d/6));
                        for (int h=y-depth; h<=y; h++) {
                            var p = new BlockPos(x,h,z);
                            if (chunk.getBlockState(p).isAir())
                                chunk.setBlockState(p,Blocks.STONE.defaultBlockState(),false);
                        }
                    } else if (channel(homes,outpost,x,z)) {
                        int air = 0;
                        for (int h=Math.min(chunk.getMaxBuildHeight()-1,y+25); h>=Math.max(chunk.getMinBuildHeight(),y-140); h--) {
                            var p = new BlockPos(x,h,z);
                            if (IslandLife.rock(chunk.getBlockState(p))) {
                                chunk.setBlockState(p,Blocks.AIR.defaultBlockState(),false);
                                air = 0;
                            } else if (h < y-10 && ++air > 10) break;
                        }
                    }
                }
            }
        }
    }
}
