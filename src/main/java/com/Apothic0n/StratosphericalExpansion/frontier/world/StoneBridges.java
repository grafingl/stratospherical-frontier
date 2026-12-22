package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Search for actual opposite banks in world space, independently of loaded chunks. */
public final class StoneBridges {
    private StoneBridges() {}
    record Arch(int start, int end, int left, int right) {
        double top(double t) { return left + (right-left)*t + 16*t*(1-t); }
    }

    static Arch find(IslandTerrain terrain, int center, int row, boolean swap) {
        int left = Integer.MIN_VALUE, y0 = 0, gap = 0;
        var col = new IslandTerrain.Column();
        for (int s=center-64; s<=center+64; s+=4) {
            terrain.fill(col, swap ? row : s, swap ? s : row);
            if (!col.isLand()) { gap++; continue; }
            if (col.top-col.bottom < 13 || terrain.density(col,col.top-6) <= 0) continue;
            int right = (int)col.top-5;
            if (left != Integer.MIN_VALUE && gap >= 3 && gap <= 17 && s-left <= 88
                    && Math.abs(y0-right) <= 10) {
                return new Arch(left,s,y0,right);
            }
            left = s;
            y0 = right;
            gap = 0;
        }
        return null;
    }

    public static void generate(ChunkAccess chunk, IslandTerrain terrain, long seed) {
        var pos = chunk.getPos();
        for (boolean swap : new boolean[]{false,true}) {
            int a = swap ? pos.getMinBlockZ() : pos.getMinBlockX();
            int b = swap ? pos.getMinBlockX() : pos.getMinBlockZ();
            int center = Math.floorDiv(a,128)*128+64;
            int stripe = Math.floorDiv(b,96)*96;
            var random = new java.util.Random(seed ^ center*341873128712L ^ stripe*132897987541L ^ (swap ? 75931 : 0));
            int row = stripe+12+random.nextInt(72);
            if (row < b-8 || row > b+23 || random.nextInt(100) >= ActiveSettings.get().get(BRIDGES)) continue;
            var arch = find(terrain,center,row,swap);
            if (arch == null) continue;
            for (int s=Math.max(a,arch.start); s<=Math.min(a+15,arch.end); s++) {
                double t = (double)(s-arch.start)/(arch.end-arch.start);
                double bow = Math.sin(t*Math.PI);
                double centerline = row+2.6*Math.sin(t*Math.TAU)*bow;
                double width = 5.3-2.8*bow+.45*Math.sin(s*.38);
                for (int v=b; v<b+16; v++) {
                    double d = Math.abs(v-centerline)/width;
                    if (d>=1) continue;
                    int top = (int)Math.round(arch.top(t)-1.4*d*d);
                    int base = top-(int)Math.ceil((10-7*bow)*(1-d*d));
                    for (int y=base; y<=top; y++) {
                        var p = new BlockPos(swap?v:s,y,swap?s:v);
                        if (!chunk.isOutsideBuildHeight(p) && chunk.getBlockState(p).isAir())
                            chunk.setBlockState(p, Blocks.STONE.defaultBlockState(),false);
                    }
                }
            }
        }
    }
}
