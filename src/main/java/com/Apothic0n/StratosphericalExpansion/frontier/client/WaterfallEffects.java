package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.Apothic0n.StratosphericalExpansion.frontier.world.VoidFloor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Random;
import java.util.Map;

/** Find visible columns on the client, including old, settled falls with no scheduled fluid ticks. */
@EventBusSubscriber(modid="strato",value=Dist.CLIENT)
public final class WaterfallEffects {
    private WaterfallEffects() {}
    private record Offset(int x,int y,int z) {}
    private static final ArrayList<Offset> SECTIONS=new ArrayList<>();
    private static final LinkedHashMap<BlockPos,Integer> sites=new LinkedHashMap<>();
    private static final Direction[] SIDES={Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST};
    private static final Random random=new Random();
    private static final ArrayList<Map.Entry<BlockPos,Integer>> active=new ArrayList<>(384);
    private static int cursor,tick;
    private static LocalEffects.Quality quality;
    private static final ArrayList<Offset> nearby=new ArrayList<>(729);
    private static BlockPos origin;

    static {
        for(int x=-4;x<=4;x++) for(int y=-4;y<=4;y++) for(int z=-4;z<=4;z++)
            SECTIONS.add(new Offset(x,y,z));
        SECTIONS.sort(Comparator.comparingInt(o->o.x*o.x+o.y*o.y+o.z*o.z));
    }

    private static void clear() {
        sites.clear();
        active.clear();
        origin=null;
        cursor=0;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }

    private static boolean falling(FluidState f) {
        return f.is(Fluids.FLOWING_WATER) && f.getValue(FlowingFluid.FALLING);
    }

    enum Part { LIP, STREAM, IMPACT, MIST }

    // Only columns at least three blocks tall. A draining void stream continues visually
    // below the build limit, so it must not splash against an invisible surface.
    static Part classify(boolean up,boolean up2,boolean down,boolean down2,
                         boolean air,boolean atFloor,boolean pool,int y) {
        if (!up) return down && down2 ? Part.LIP : null;
        if (!down) {
            if (!up2 || atFloor && !pool) return null;
            return air && !atFloor ? Part.MIST : Part.IMPACT;
        }
        return (y & 7)==0 && up2 && down2 ? Part.STREAM : null;
    }

    private static Part part(ClientLevel level,BlockPos p) {
        if (!falling(level.getFluidState(p))) return null;
        boolean floor=p.getY()==level.getMinBuildHeight();
        boolean up=falling(level.getFluidState(p.above()));
        var below=p.below();
        boolean down=falling(level.getFluidState(below));
        // Mid-column particles are only sampled every eight blocks.
        if(up && down && (p.getY()&7)!=0) return null;
        var mode=ScannerMode.current();
        return classify(up,up && falling(level.getFluidState(p.above(2))),
                down,down && falling(level.getFluidState(p.below(2))),
                !down && level.isEmptyBlock(below),floor,
                floor && VoidFloor.pools(mode.salt(),p.getX(),p.getZ(),mode.percent()),p.getY());
    }

    private static LevelChunk loaded(ClientLevel level,int x,int z) {
        return level.getChunkSource().getChunk(x>>4,z>>4,ChunkStatus.FULL,false);
    }

    private static Direction exposed(ClientLevel level,BlockPos p,int start) {
        for(int i=0;i<4;i++) {
            var side=SIDES[(start+i)&3];
            var q=p.relative(side);
            if (loaded(level,q.getX(),q.getZ())==null) continue;
            if (level.isEmptyBlock(q) || level.getFluidState(q).is(Fluids.FLOWING_WATER)
                    && !falling(level.getFluidState(q)) && level.isEmptyBlock(q.above())) return side;
        }
        return null;
    }

    private static void discover(ClientLevel level,Vec3 eye) {
        if(quality!=LocalEffects.quality()) {
            clear();
            quality=LocalEffects.quality();
            nearby.clear();
            // Minimum distance between the camera section and the candidate box.
            for(var d:SECTIONS) {
                int dx=Math.max(0,Math.abs(d.x)-1)*16;
                int dy=Math.max(0,Math.abs(d.y)-1)*16;
                int dz=Math.max(0,Math.abs(d.z)-1)*16;
                if(dx*dx+dy*dy+dz*dz<quality.range*quality.range) nearby.add(d);
            }
        }
        var center=BlockPos.containing(eye);
        if (origin==null || origin.distSqr(center)>32*32) {
            cursor=0;
            origin=center;
        }
        // Bounded work per tick. No chunk loads or whole-world queries.
        for(int n=0,wet=0;n<quality.sections && wet<quality.wet;n++) {
            Offset d=nearby.get(cursor);
            cursor=(cursor+1)%nearby.size();
            int x=((center.getX()>>4)+d.x)<<4, y=((center.getY()>>4)+d.y)<<4, z=((center.getZ()>>4)+d.z)<<4;
            if (y<level.getMinBuildHeight() || y>=level.getMaxBuildHeight()) continue;
            double dx=Math.max(0,Math.abs(eye.x-(x+8))-8);
            double dy=Math.max(0,Math.abs(eye.y-(y+8))-8);
            double dz=Math.max(0,Math.abs(eye.z-(z+8))-8);
            if(dx*dx+dy*dy+dz*dz>quality.range*quality.range) continue;
            var chunk=loaded(level,x,z);
            if (chunk==null) continue;
            var section=chunk.getSection(level.getSectionIndex(y));
            if (section.hasOnlyAir() || !section.maybeHas(s->falling(s.getFluidState()))) continue;
            wet++;
            // One sample per vertical run plus its endpoints within this section.
            for(int i=0;i<16;i++) for(int k=0;k<16;k++) {
                double cx=x+i+.5-eye.x,cz=z+k+.5-eye.z;
                if(cx*cx+cz*cz+dy*dy>quality.range*quality.range) continue;
                int first=-1;
                for(int j=0;j<=16;j++) {
                    if (j<16 && falling(section.getFluidState(i,j,k))) {
                        if (first<0) first=j;
                        if ((j&7)==0 && j!=first) remember(level,eye,new BlockPos(x+i,y+j,z+k));
                    } else if (first>=0) {
                        remember(level,eye,new BlockPos(x+i,y+first,z+k));
                        if (j-1!=first) remember(level,eye,new BlockPos(x+i,y+j-1,z+k));
                        first=-1;
                    }
                }
            }
        }
    }

    private static void remember(ClientLevel level,Vec3 eye,BlockPos p) {
        if (p.distToCenterSqr(eye)>quality.range*quality.range || part(level,p)==null || exposed(level,p,0)==null) return;
        if (sites.size()<quality.sites || sites.containsKey(p)) sites.put(p,tick);
    }

    @SubscribeEvent public static void update(ClientTickEvent.Post event) {
        Minecraft mc=Minecraft.getInstance();
        ClientLevel level=mc.level;
        if (level==null || level.dimension()!=Level.OVERWORLD || !ScannerMode.enabled()
                || !LocalEffects.SPLASH.visible() && !LocalEffects.SPRAY.visible()) {
            if (origin!=null) clear();
            return;
        }
        if (mc.isPaused()) return;
        tick++;
        Vec3 eye=mc.gameRenderer.getMainCamera().getPosition();
        discover(level,eye);
        int rate=switch(mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 2;
            case MINIMAL -> 4;
        };
        int budget=Math.max(4,quality.particles/rate);
        // Rotate the starting point so wide curtains cannot starve the next waterfall.
        active.clear();
        var it=sites.entrySet().iterator();
        while (it.hasNext()) {
            var entry=it.next();
            var p=entry.getKey();
            if (tick-entry.getValue()>180 || p.distToCenterSqr(eye)>quality.range*quality.range || loaded(level,p.getX(),p.getZ())==null) {
                it.remove();
                continue;
            }
            if (Math.floorMod(tick+p.hashCode(),rate)==0) active.add(entry);
        }
        int size=active.size();
        for (int i=0;i<size && budget>=4;i++) {
            var p=active.get(Math.floorMod(tick/rate+i,size)).getKey();
            // Most remembered points are mid-stream. Bound revalidation on wide curtains.
            if(i>=quality.sites/2) break;
            Part part=part(level,p);
            if (part==null) { sites.remove(p); continue; }
            boolean end=part==Part.IMPACT || part==Part.MIST;
            if (!end && random.nextInt(part==Part.LIP?3:6)!=0) continue;
            var side=exposed(level,p,random.nextInt(4));
            if (side==null) continue;
            budget-=emit(mc,p,side,part,end,rate);
        }
    }

    private static int emit(Minecraft mc,BlockPos p,Direction side,Part part,boolean end,int rate) {
        int count=0;
        double dx=side.getStepX(),dz=side.getStepZ();
        double x=p.getX()+.5+dx*.56,z=p.getZ()+.5+dz*.56;
        var adjacent=p.relative(side);
        var water=mc.level.getFluidState(adjacent);
        double surface=water.isEmpty()?0:water.getHeight(mc.level,adjacent);
        double y=p.getY()+Math.max(end ? .15 : .7,surface+.08);
        boolean impact=part==Part.IMPACT;
        if (LocalEffects.SPLASH.visible()) {
            for(int i=0;i<(end?3:1);i++) {
                double lateral=random.nextDouble()*.24-.12, speed=.045+random.nextDouble()*.13;
                double vy=impact?.12+random.nextDouble()*.18:part==Part.LIP?.06:-.11;
                var drop=mc.particleEngine.createParticle(ParticleTypes.SPLASH,x,y,z,0,0,0);
                if (drop!=null) {
                    drop.setParticleSpeed(dx*speed+dz*lateral,vy,dz*speed-dx*lateral);
                    drop.scale(end?1.8f:1.35f);
                    drop.setLifetime(14);
                    count++;
                }
            }
        }
        if (LocalEffects.SPRAY.visible() && (!end || random.nextBoolean())) {
            var puff=mc.particleEngine.createParticle(ParticleTypes.CLOUD,x,y,z,dx*.06,impact?.055:-.045,dz*.06);
            if (puff!=null) {
                puff.setColor(.76f,.9f,1f);
                puff.scale(end?1.25f:.58f);
                puff.setLifetime(end?24:12);
                count++;
            }
        }
        return count;
    }
}
