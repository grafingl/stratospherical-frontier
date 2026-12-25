package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

/** Finish the exact shores after interpolation and carvers, before normal biome decoration. */
public final class WaterIslands {
    private WaterIslands() {}

    public static void generate(WorldGenRegion region,RandomState random,ChunkAccess chunk,SkyWaters waters) {
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        var cell=waters.cellAt(x0,z0);
        if(cell==null) return;
        Site[] sites=null;
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        int low=256,high=-64;
        for(int x=x0;x<x0+16;x++) for(int z=z0;z<z0+16;z++) {
            Site site=waters.sample(cell,x,z);
            if(site==null) continue;
            if(site.hole()) {
                for(int i=0;i<chunk.getSectionsCount();i++) {
                    if(chunk.getSection(i).hasOnlyAir()) continue;
                    int start=chunk.getSectionYFromSectionIndex(i)<<4;
                    for(int y=start;y<start+16;y++)
                        if(!chunk.getBlockState(pos.set(x,y,z)).isAir()) chunk.setBlockState(pos,AIR.defaultBlockState(),false);
                }
                continue;
            }
            if(site.upper()==null && site.lower()==null) continue;
            if(sites==null) sites=new Site[256];
            sites[(x-x0)*16+z-z0]=site;
            if(site.lower()!=null) {
                Pool p=site.lower();
                paint(chunk,pos,x,z,p,site.upper()==null?p.level()+10:site.upper().bottom()-1);
                low=min(low,p.floor()); high=max(high,p.surface());
            }
            if(site.upper()!=null) {
                Pool p=site.upper();
                paint(chunk,pos,x,z,p,p.surface()+10);
                if(waters.settings().enabled(com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.F_ENABLED))
                    ShoreSites.place(region,chunk,x,z,site,waters.settings());
                low=min(low,p.floor()); high=max(high,p.surface());
            }
        }
        if(sites==null) return;
        // Rewrite only the 4x4x4 biome samples in the actual pool, keeping the data pack
        // biome in the surrounding sky, neighbouring islands and beneath the floor.
        var registry=region.registryAccess().registryOrThrow(Registries.BIOME);
        Site[] plan=sites;
        for(int sectionY=(low-4)>>4;sectionY<=(high+4)>>4;sectionY++) {
            var section=chunk.getSection(chunk.getSectionIndexFromSectionY(sectionY));
            var original=section.getBiomes();
            section.fillBiomesFromNoise((qx,qy,qz,sampler)->{
                Site site=plan[((qx&3)*4+2)*16+(qz&3)*4+2];
                int y=qy*4+2;
                if(site!=null) {
                    var key=biome(site.upper(),y);
                    if(key==null) key=biome(site.lower(),y);
                    if(key!=null) return registry.getHolderOrThrow(key);
                }
                return original.get(qx&3,qy&3,qz&3);
            },random.sampler(),x0>>2,sectionY*4,z0>>2);
        }
    }

    private static ResourceKey<Biome> biome(Pool p,int y) {
        if(p==null || y<p.floor()-4 || y>p.surface()+4) return null;
        return switch(p.kind()) {
            case OCEAN,SEA -> !p.wet()?Biomes.BEACH:p.level()-p.floor()>16?Biomes.DEEP_OCEAN:Biomes.LUKEWARM_OCEAN;
            case ATOLL -> p.wet()?Biomes.WARM_OCEAN:Biomes.BEACH;
            case SWAMP -> Biomes.SWAMP;
            case POND -> Biomes.FOREST;
            case GLACIER -> Biomes.ICE_SPIKES;
            case FROZEN -> Biomes.FROZEN_RIVER;
            case MOUNTAIN -> Biomes.STONY_PEAKS;
            case VOLCANO -> Biomes.BADLANDS;
            case CAVE_RIVER -> y>p.level()+4?null:Biomes.RIVER;
            default -> p.wet()?Biomes.RIVER:null;
        };
    }

    private static void paint(ChunkAccess c,BlockPos.MutableBlockPos b,int x,int z,Pool p,int clearTo) {
        int floor=p.floor(),level=p.level();
        Kind kind=p.kind();
        boolean lava=kind==Kind.VOLCANO,glacier=kind==Kind.GLACIER;
        long hash=net.minecraft.util.Mth.getSeed(x,level,z)^p.seed();
        Block bed=switch(kind) {
            case VOLCANO -> floorMod(hash,5)==0?OBSIDIAN:BASALT;
            case GLACIER -> PACKED_ICE;
            case MOUNTAIN,LAGOON -> STONE;
            case OCEAN,SEA,ATOLL -> level-floor>16?GRAVEL:SAND;
            case FROZEN -> p.wet()?CLAY:SNOW_BLOCK;
            case SWAMP -> MUD;
            default -> p.wet()?CLAY:GRASS_BLOCK;
        };
        // Continuous stone lining. Do not pave over existing ore or bedrock.
        for(int y=p.bottom();y<floor;y++) {
            var state=c.getBlockState(b.set(x,y,z));
            if(glacier || state.isAir() || !state.getFluidState().isEmpty() || y>=floor-2 && IslandLife.rock(state)) {
                Block rock=glacier?(floorMod(hash+y,7)==0?BLUE_ICE:PACKED_ICE):
                        y>=floor-2 && bed==GRASS_BLOCK?DIRT:lava?BLACKSTONE:y<0?DEEPSLATE:STONE;
                c.setBlockState(b,rock.defaultBlockState(),false);
            }
        }
        c.setBlockState(b.set(x,floor,z),bed.defaultBlockState(),false);
        for(int y=floor+1;y<=clearTo;y++) {
            Block block=y<=level?(p.ice() && y==level?ICE:lava?LAVA:WATER):
                    p.vault() && y>=p.roof() && y<=p.top()?
                    (glacier?PACKED_ICE:y==p.top()?GRASS_BLOCK:STONE):AIR;
            b.set(x,y,z);
            if(block!=AIR || !c.getBlockState(b).isAir()) c.setBlockState(b,block.defaultBlockState(),false);
            if(p.spill() && y<=level) c.markPosForPostprocessing(b.immutable());
        }
        if(p.landmark()!=0) landmark(c,x,z,p);
        else if(p.coral()) {
            Block coral=switch(floorMod(hash,4)) {
                case 0 -> BRAIN_CORAL_BLOCK;
                case 1 -> TUBE_CORAL_BLOCK;
                case 2 -> FIRE_CORAL_BLOCK;
                default -> HORN_CORAL_BLOCK;
            };
            for(int i=1;i<=1+floorMod(hash>>5,2);i++)
                c.setBlockState(b.set(x,floor+i,z),coral.defaultBlockState(),false);
        } else if(kind==Kind.SWAMP && p.wet() && floorMod(hash,9)==0)
            c.setBlockState(b.set(x,level+1,z),LILY_PAD.defaultBlockState(),false);
        else if(p.wet() && !lava && !glacier && !p.ice() && level-floor>=3 && floorMod(hash,19)==0)
            c.setBlockState(b.set(x,floor+1,z),SEAGRASS.defaultBlockState(),false);
    }

    /** Local coordinates cross chunk boundaries. Every chunk builds only its own slice. */
    private static void landmark(ChunkAccess c,int x,int z,Pool p) {
        int u=p.u(),v=p.v(),a=abs(u),b=abs(v),r=max(a,b);
        boolean shrine=p.landmark()==1;
        for(int y=1;y<=min(8,p.level()-p.floor()-1);y++) {
            Block block=null;
            if(shrine) {
                if(r<=8 && y==1 || r<=6 && y==2) block=PRISMARINE_BRICKS;
                if(r==5 && (a==5 && b==5 || min(a,b)==2) && y>=3 && y<=6)
                    block=y==5?SEA_LANTERN:DARK_PRISMARINE;
                if(y==7 && r<=6 || y==8 && r<=4) block=r==0?SEA_LANTERN:PRISMARINE;
                if(y==3 && r==1) block=GOLD_BLOCK;
                if(y==3 && r==0) block=CHEST;
            } else {
                int beam=4-max(0,a-5)/2;
                if(a>9 || beam<1) continue;
                if(y==1 && b<=beam-1 || y<=4 && b==beam || a==9 && b<=beam && y<=4)
                    block=DARK_OAK_PLANKS;
                if(y==3 && b<beam && u< -3) block=SPRUCE_PLANKS;
                if(u==1 && b==0 && y>=2) block=SPRUCE_LOG;
                if(u==1 && y==6 && b<=3) block=OAK_LOG;
                if(y==2 && u==4 && v==0) block=CHEST;
                if(u>5 && v>0 && y>=3) block=null;
            }
            if(block==null) continue;
            var at=new BlockPos(x,p.floor()+y,z);
            var state=block.defaultBlockState();
            if(block==CHEST) state=state.setValue(ChestBlock.WATERLOGGED,true);
            c.setBlockState(at,state,false);
            if(block==CHEST) {
                var chest=new ChestBlockEntity(at,state);
                chest.setLootTable(shrine?BuiltInLootTables.UNDERWATER_RUIN_BIG:BuiltInLootTables.SHIPWRECK_TREASURE);
                chest.setLootTableSeed(p.seed()^p.landmark());
                c.setBlockEntity(chest);
            }
        }
    }
}
