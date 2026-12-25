package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.nio.file.Files;
import java.io.IOException;

@EventBusSubscriber(modid=StratosphericalExpansion.MODID)
public final class FluidRestartTest {
    private static final String mode=System.getenv("STRATO_FLOW_TEST");
    private static int elapsed=-1;
    private static final int Y=231;
    private static final BlockPos water=new BlockPos(4,Y,4), lava=new BlockPos(10,Y,11), edge=new BlockPos(15,Y+6,6);
    private static final BlockPos saved=new BlockPos(5,Y+13,5);

    private static final BlockPos high=new BlockPos(12,310,13);

    @SubscribeEvent
    public static void fixture(ChunkEvent.Load event) {
        if(!"create".equals(mode) || !event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)
                || level.dimension()!=net.minecraft.world.level.Level.OVERWORLD || !(event.getChunk() instanceof LevelChunk chunk)
                || chunk.getPos().x!=0 || chunk.getPos().z!=0) return;
        // Direct palette writes deliberately skip LiquidBlock.onPlace and all neighbour updates.
        if (System.getenv("STRATO_MIST_TEST")!=null) {
            // A waterfall hanging over uninterrupted air, beyond every mist threshold.
            for(int y=level.getMinBuildHeight();y<high.getY();y++)
                place(chunk,new BlockPos(high.getX(),y,high.getZ()),Blocks.AIR);
            place(chunk,high,Blocks.WATER);
            var falling=Fluids.FLOWING_WATER.getFlowing(8,true).createLegacyBlock();
            for(int i=1;i<=96;i++) {
                var p=high.below(i);
                chunk.getSection(chunk.getSectionIndex(p.getY())).setBlockState(12,p.getY()&15,13,falling);
            }
        }
        place(chunk,water,Blocks.WATER);
        place(chunk,lava,Blocks.LAVA);
        place(chunk,edge.below(),Blocks.STONE);
        place(chunk,edge,Blocks.WATER);
    }

    private static void place(LevelChunk chunk,BlockPos p,net.minecraft.world.level.block.Block block) {
        chunk.getSection(chunk.getSectionIndex(p.getY())).setBlockState(p.getX()&15,p.getY()&15,p.getZ()&15,block.defaultBlockState());
        chunk.setUnsaved(true);
    }

    @SubscribeEvent
    public static void start(ServerStartedEvent event) {
        if(mode==null) return;
        var level=event.getServer().overworld();
        level.setChunkForced(0,0,true);
        level.setChunkForced(1,0,true);
        level.getChunk(0,0);
        level.getChunk(1,0);
        elapsed=0;
    }

    @SubscribeEvent
    public static void check(LevelTickEvent.Post event) throws IOException {
        if(elapsed<0 || !(event.getLevel() instanceof ServerLevel level) || level.dimension()!=net.minecraft.world.level.Level.OVERWORLD) return;
        if(++elapsed<160) return;
        elapsed=-1;
        boolean down=level.getFluidState(water.below(3)).is(Fluids.FLOWING_WATER);
        boolean hot=level.getFluidState(lava.below(2)).is(Fluids.FLOWING_LAVA);
        boolean cross=level.getFluidState(edge.east().below()).is(Fluids.FLOWING_WATER);
        boolean restart="reload".equals(mode);
        boolean old=level.getFluidState(saved.below(2)).is(Fluids.FLOWING_LAVA);
        String report="flowcheck "+mode+" water="+down+" lava="+hot+" border="+cross+" savedLava="+old;
        boolean continued=System.getenv("STRATO_MIST_TEST")==null ||
                level.getFluidState(high.below(restart?125:105)).is(Fluids.FLOWING_WATER);
        report+=" continued="+continued;
        if(!restart) place(level.getChunk(0,0),saved,Blocks.LAVA);
        boolean ok=continued && down && hot && cross && old==restart;
        Files.writeString(level.getServer().getServerDirectory().resolve("flow-"+mode+".txt"),report+"\nRESULT: "+(ok?"PASS":"FAIL")+"\n");
        level.getServer().halt(false);
    }
}
