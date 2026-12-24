package com.Apothic0n.StratosphericalExpansion.frontier.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

/** Worldgen and saved chunks can contain liquid blocks without a pending fluid tick.
 * Never request a neighbour while a chunk is being promoted to FULL. */
public final class ExposedFluids {
    private ExposedFluids() {}
    private static final Map<ServerLevel,ArrayDeque<ChunkPos>> loads=new WeakHashMap<>();

    public static void onLoad(ChunkEvent.Load event) {
        if(event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk
                && VoidFloor.active(level)) {
            loads.computeIfAbsent(level,k->new ArrayDeque<>()).addLast(chunk.getPos());
        }
    }

    public static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level)) return;
        var pending=loads.get(level);
        if(pending==null) return;
        int scheduled=0;
        for(int count=0;count<12 && scheduled<256 && !pending.isEmpty();count++) {
            var pos=pending.removeFirst();
            var chunk=level.getChunkSource().getChunkNow(pos.x,pos.z);
            if(chunk==null) continue;
            scheduled+=scan(level,chunk,null,null);
            // The opposite side may have been loaded before this chunk existed.
            for(Direction d:Direction.Plane.HORIZONTAL) {
                var other=level.getChunkSource().getChunkNow(pos.x+d.getStepX(),pos.z+d.getStepZ());
                if(other!=null) scheduled+=scan(level,other,d.getOpposite(),chunk);
            }
        }
    }

    // A null face scans the interior including downward flow on all boundaries.
    // Otherwise inspect just one face, towards the newly available neighbour.
    private static int scan(ServerLevel level,LevelChunk chunk,Direction face,LevelChunk neighbour) {
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        int minX=face==Direction.EAST?15:0,maxX=face==Direction.WEST?0:15;
        int minZ=face==Direction.SOUTH?15:0,maxZ=face==Direction.NORTH?0:15;
        var cursor=new BlockPos.MutableBlockPos();
        int count=0;
        for(int i=0;i<chunk.getSectionsCount();i++) {
            var section=chunk.getSection(i);
            if(section.hasOnlyAir() || !section.maybeHas(s->s.getBlock() instanceof LiquidBlock)) continue;
            int base=chunk.getSectionYFromSectionIndex(i)<<4;
            for(int j=0;j<16;j++) for(int dx=minX;dx<=maxX;dx++) for(int dz=minZ;dz<=maxZ;dz++) {
                var block=section.getBlockState(dx,j,dz);
                if(!(block.getBlock() instanceof LiquidBlock)) continue;
                var state=block.getFluidState();
                if(!(state.getType() instanceof FlowingFluid fluid)) continue;
                int x=x0+dx,y=base+j,z=z0+dz;
                if(y<=level.getMinBuildHeight()) continue; // VoidFloor owns the last layer.
                if(face!=null) {
                    if(!neighbour.getBlockState(cursor.set(x+face.getStepX(),y,z+face.getStepZ())).isAir()) continue;
                } else if(!chunk.getBlockState(cursor.set(x,y-1,z)).isAir()) {
                    if(!state.isSource() && !state.getValue(FlowingFluid.FALLING)) continue;
                    boolean opening=false;
                    for(Direction d:Direction.Plane.HORIZONTAL) {
                        int nx=x+d.getStepX(),nz=z+d.getStepZ();
                        var target=(nx>>4)==(x>>4) && (nz>>4)==(z>>4)?chunk:
                                level.getChunkSource().getChunkNow(nx>>4,nz>>4);
                        if(target!=null && target.getBlockState(cursor.set(nx,y,nz)).isAir()) {
                            opening=true;
                            break;
                        }
                    }
                    if(!opening) continue;
                }
                cursor.set(x,y,z);
                if(!level.getFluidTicks().hasScheduledTick(cursor,fluid)) {
                    level.scheduleTick(cursor.immutable(),fluid,fluid.getTickDelay(level));
                    count++;
                }
            }
        }
        return count;
    }
}
