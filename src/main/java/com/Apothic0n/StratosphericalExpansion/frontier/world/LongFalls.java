package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

/** Only free-falling vanilla liquids over open void. Never intercept a pool or a source. */
public final class LongFalls {
    private LongFalls() {}

    static int limit(int salt, int x, int z, boolean lava, int pools) {
        if (VoidFloor.pools(salt,x,z,pools)) return 0;
        long key = ((x >> 2)*341873128712L + (z >> 2)*132897987541L) ^ salt;
        key = (key ^ (key >>> 30))*0xbf58476d1ce4e5b9L;
        if (Math.floorMod(key >>> 9, 100) >= ActiveSettings.get().get(lava ? COOLING : MIST)) return 0;
        return (lava ? 44 : 60) + Math.floorMod(key >>> 24, 33);
    }

    private record Tip(BlockPos base, int length, int grown, long next) {}
    private static final Map<ServerLevel, ArrayDeque<Tip>> TIPS = new WeakHashMap<>();

    public static boolean stop(ServerLevel level, BlockPos pos, FluidState fluid) {
        boolean lava = fluid.is(Fluids.FLOWING_LAVA);
        if ((!lava && !fluid.is(Fluids.FLOWING_WATER)) || !fluid.getValue(FlowingFluid.FALLING)
                || pos.getY() < level.getMinBuildHeight()+10 || !VoidFloor.active(level)) return false;
        boolean cooled = lava && level.getBlockState(pos.below()).is(Blocks.BASALT);
        if (!cooled && !level.isEmptyBlock(pos.below())) return false;
        int length = limit(VoidFloor.salt(level),pos.getX(),pos.getZ(),lava,VoidFloor.percent());
        if (length == 0) return false;
        // Don't let the new basalt divert the same column into an ever-widening lava curtain.
        if (cooled) length--;
        if (pos.getY()+length > level.getMaxBuildHeight()) return false;
        var cursor = pos.mutable();
        for (int i=1; i<length; i++) {
            var above = level.getFluidState(cursor.move(Direction.UP));
            if (!above.is(fluid.getType()) || !above.getValue(FlowingFluid.FALLING)) return false;
        }
        if (cooled) return level.getBlockState(cursor.move(Direction.UP)).getFluidState().isSource()
                || !level.getFluidState(cursor).is(Fluids.FLOWING_LAVA)
                || !level.getFluidState(cursor).getValue(FlowingFluid.FALLING);
        // Emit mist only as the leading edge crosses the threshold. Older saves
        // may already have a longer suspended column; let it resume as well.
        if (!lava && level.getFluidState(cursor.move(Direction.UP)).is(Fluids.FLOWING_WATER)
                && level.getFluidState(cursor).getValue(FlowingFluid.FALLING)) return false;
        // Keep streams that would feed a lower island or an existing build.
        cursor.set(pos);
        while (cursor.getY() > level.getMinBuildHeight()) {
            if (!level.isEmptyBlock(cursor.move(Direction.DOWN))) return false;
        }
        if (!lava) {
            boolean nearby = level.hasNearbyAlivePlayer(pos.getX(),pos.getY(),pos.getZ(),48);
            if (nearby) {
                FallBurst.SPRAY.send(level,pos,ParticleTypes.CLOUD);
                FallBurst.SPLASH.send(level,pos,ParticleTypes.SPLASH);
            }
            return false; // Spray must never cancel vanilla spread.
        } else {
            if (!level.getBlockState(pos).is(Blocks.LAVA)) return false;
            level.setBlock(pos,Blocks.BASALT.defaultBlockState(),3);
            FallBurst.COOLING.send(level,pos,ParticleTypes.LARGE_SMOKE);
            TIPS.computeIfAbsent(level,k -> new ArrayDeque<>()).addLast(
                    new Tip(pos.immutable(),4+length%5,0,level.getGameTime()+20));
        }
        return true;
    }

    public static void cool(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var queue = TIPS.get(level);
        if (queue == null) return;
        long now = level.getGameTime();
        for (int budget=64; budget>0 && !queue.isEmpty() && queue.peek().next <= now; budget--) {
            var tip = queue.removeFirst();
            if (!level.hasChunkAt(tip.base) || !level.getBlockState(tip.base).is(Blocks.BASALT)) continue;
            var p = tip.base.below(tip.grown+1);
            if (!level.isEmptyBlock(p)) continue;
            if (tip.grown < 2) {
                if (!level.getBlockState(p.above()).is(Blocks.BASALT)) continue;
                level.setBlock(p,Blocks.BASALT.defaultBlockState(),3);
            } else {
                if (!level.getBlockState(p.above()).is(tip.grown == 2 ? Blocks.BASALT : Blocks.POINTED_DRIPSTONE)) continue;
                var point = Blocks.POINTED_DRIPSTONE.defaultBlockState()
                        .setValue(PointedDripstoneBlock.TIP_DIRECTION,Direction.DOWN)
                        .setValue(PointedDripstoneBlock.THICKNESS,DripstoneThickness.TIP);
                level.setBlock(p,point,3);
            }
            FallBurst.TIP.send(level,p,ParticleTypes.SMOKE);
            if (tip.grown+1 < tip.length) queue.addLast(new Tip(tip.base,tip.length,tip.grown+1,now+20));
        }
    }
}
