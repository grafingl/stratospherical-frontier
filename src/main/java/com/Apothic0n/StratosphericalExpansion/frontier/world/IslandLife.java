package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.state.BlockState;

/** Local vegetation for terraces that the surface heightmap cannot see. */
final class IslandLife {
    private IslandLife() {}

    static boolean rock(BlockState s) {
        return s.is(Blocks.STONE) || s.is(Blocks.DEEPSLATE) || s.is(Blocks.ANDESITE)
                || s.is(Blocks.DIORITE) || s.is(Blocks.GRANITE) || s.is(Blocks.TUFF);
    }

    static void soil(ChunkAccess chunk, int x, int y, int z, long seed, boolean cave) {
        var p = new BlockPos(x,y,z);
        if (!rock(chunk.getBlockState(p)) || y + 1 >= chunk.getMaxBuildHeight()) return;
        for (int i=1; i<=3; i++) {
            if (!rock(chunk.getBlockState(p.below(i)))) break;
            chunk.setBlockState(p.below(i), Blocks.DIRT.defaultBlockState(), false);
        }
        chunk.setBlockState(p, (cave ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState(), false);
        if (!chunk.getBlockState(p.above()).isAir()) return;
        long hash = Mth.getSeed(x, y, z) ^ seed;
        int chance = Math.floorMod(hash, 1000);
        var settings = ActiveSettings.get();
        if (!cave && chance < 14 * settings.fraction(FrontierParams.TREES) * settings.fraction(FrontierParams.DUNGEON_TREES)
                && (x & 15) >= 2 && (x & 15) <= 13 && (z & 15) >= 2 && (z & 15) <= 13) {
            tree(chunk, p, hash);
        } else if (chance < 235 * settings.fraction(FrontierParams.VEGETATION)) {
            var plant = cave ? (chance < 50 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA)
                    : (chance < 40 ? Blocks.DANDELION : Blocks.SHORT_GRASS);
            chunk.setBlockState(p.above(), plant.defaultBlockState(), false);
        }
    }

    private static void tree(ChunkAccess chunk, BlockPos p, long hash) {
        int h = 4 + Math.floorMod(hash >> 12, 3);
        if (p.getY()+h+1 >= chunk.getMaxBuildHeight()) return;
        for (int i=1; i<=h+1; i++) if (!chunk.getBlockState(p.above(i)).isAir()) return;
        boolean birch = (hash & 4) == 0;
        var trunk = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        var leaves = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState();
        for (int i=1; i<=h; i++) chunk.setBlockState(p.above(i), trunk, false);
        for (int i=-2; i<=1; i++) {
            int radius = i < 0 ? 2 : 1;
            for (int dx=-radius; dx<=radius; dx++) for (int dz=-radius; dz<=radius; dz++) {
                if (Math.abs(dx)+Math.abs(dz) > radius + (i == 1 ? 0 : 1)) continue;
                var q = p.offset(dx,h+i,dz);
                if (chunk.getBlockState(q).isAir()) chunk.setBlockState(q, leaves.setValue(LeavesBlock.DISTANCE,
                        Math.max(1,Math.abs(dx)+Math.abs(dz)+Math.max(0,i))), false);
            }
        }
    }

    static void gardens(ChunkAccess chunk, IslandTerrain terrain, long seed) {
        boolean gardens = ActiveSettings.get().enabled(FrontierParams.CAVE_GARDENS);
        boolean lakes = ActiveSettings.get().enabled(FrontierParams.CAVE_LAKES);
        if (!gardens && !lakes) return;
        var pos = chunk.getPos();
        var col = new IslandTerrain.Column();
        // Hollow interiors sit well inside their elevation cells. Skip distant cells.
        boolean nearby = false;
        for (int x : new int[]{pos.getMinBlockX(),pos.getMaxBlockX()}) {
            for (int z : new int[]{pos.getMinBlockZ(),pos.getMaxBlockZ()}) {
                terrain.fill(col,x,z);
                nearby |= col.form == IslandTerrain.Form.HOLLOW;
            }
        }
        if (!nearby) return;
        for (int x=pos.getMinBlockX(); x<=pos.getMaxBlockX(); x++) {
            for (int z=pos.getMinBlockZ(); z<=pos.getMaxBlockZ(); z++) {
                terrain.fill(col,x,z);
                if (col.water!=null || col.shape!=null || !col.cavern()) continue;
                int water = (int)Math.floor(col.lake);
                int ceiling = (int)Math.floor(col.caveRoof);
                int floor = (int)Math.floor(col.caveFloor);
                if (floor < chunk.getMinBuildHeight()+5 || ceiling-floor < 6) continue;
                // Locate actual stone after noise interpolation and carvers.
                int y = floor+4;
                while (y >= floor-4 && chunk.getBlockState(new BlockPos(x,y,z)).isAir()) y--;
                var p = new BlockPos(x,y,z);
                if (y < floor-4 || !rock(chunk.getBlockState(p))) continue;
                if (lakes && y < water && ceiling > water+2) {
                    chunk.setBlockState(p, Blocks.CLAY.defaultBlockState(), false);
                    for (int a=y+1; a<=water; a++) {
                        var q = new BlockPos(x,a,z);
                        if (!chunk.getBlockState(q).isAir()) break;
                        chunk.setBlockState(q, Blocks.WATER.defaultBlockState(), false);
                        chunk.markPosForPostprocessing(q);
                    }
                } else if (gardens) soil(chunk,x,y,z,seed,true);
                if (gardens && Math.floorMod(Mth.getSeed(x,ceiling,z) ^ seed, 29) == 0) {
                    for (int h=ceiling-3; h<=ceiling+4; h++) {
                        var q = new BlockPos(x,h,z);
                        if (!rock(chunk.getBlockState(q))) continue;
                        chunk.setBlockState(q, Blocks.SHROOMLIGHT.defaultBlockState(), false);
                        if (chunk.getBlockState(q.below()).isAir())
                            chunk.setBlockState(q.below(), Blocks.SPORE_BLOSSOM.defaultBlockState(), false);
                        break;
                    }
                }
            }
        }
    }
}
