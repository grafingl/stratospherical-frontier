package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkAccess;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.chance;
import static com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.mix;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

final class ShoreSites {
    private ShoreSites() {}
    static void place(WorldGenRegion region,ChunkAccess c,int x,int z,Site site,FrontierSettings s) {
        Pool p=site.upper();
        int u=site.x(),v=site.z(),y=p.level(),r=site.radius();
        var pos=new BlockPos.MutableBlockPos();
        if(site.dam() && abs(v)<=5 && u>=r+3 && u<=r+7) {
            if(p.floor()==y+1 && abs(v)<5) {
                for(int dy=-2;dy<=1;dy++) c.setBlockState(pos.set(x,y+dy,z),STONE.defaultBlockState(),false);
            }
        }
        if(site.grotto() && u>=r+3 && abs(v)<=7) {
            int w=u-r;
            for(int dy=-18;dy<=-6;dy++) {
                boolean inside=abs(v)<=5 && w>=5 && dy>=-16 && dy<=-10-abs(v)/3;
                Block b=inside?AIR:dy==-17?MOSS_BLOCK:STONE;
                if(dy==-16 && w==6 && abs(v)==4) b=SHROOMLIGHT;
                c.setBlockState(pos.set(x,y+dy,z),b.defaultBlockState(),false);
            }
        }
        if(p.kind()==Kind.GLACIER && abs(u)<=12 && abs(v)<=11 && chance(s,F_ICE,p.seed())) {
            int base=y-2;
            for(int i=0;i<13;i++) {
                Block b=IslandLandmarks.ruinBlock(u,v,i,mix(p.seed()+u+v*87L));
                if(b==null) b=i==0 || i>=11?BLUE_ICE:AIR;
                if(i==1 && abs(u)==8 && abs(v)==7) b=SEA_LANTERN;
                c.setBlockState(pos.set(x,base+i,z),b.defaultBlockState(),false);
            }
        }
        if(!p.kind().marine() || !chance(s,F_STILT,p.seed())) return;
        // An alternating row of houses on a common pier well away from the shrine and ship.
        int n=(int)s.get(F_HOUSES),row=(n+1)/2;
        int a=u+(row-1)*6,b=v-(int)round(r*.46),j=floorDiv(a+6,12);
        int du=a-j*12,dv=abs(b)-8;
        boolean house=j>=0 && j<row && (2*j+(b<0?1:0))<n && abs(du)<=4 && abs(dv)<=4;
        boolean path=(abs(b)<=1 && a>=-3 && a<=12*(row-1)+3)
                || (abs(du)<=1 && j>=0 && j<row && abs(b)<=5 && (2*j+(b<0?1:0))<n);
        if(!house && !path) return;
        int deck=y+4;
        boolean post=house && abs(du)==3 && abs(dv)==3 || path && abs(b)==1 && du==0;
        if(post) for(int h=p.floor();h<deck;h++) c.setBlockState(pos.set(x,h,z),SPRUCE_LOG.defaultBlockState(),false);
        if(path || abs(du)<=3 && abs(dv)<=3) c.setBlockState(pos.set(x,deck,z),SPRUCE_PLANKS.defaultBlockState(),false);
        if(!house) return;
        if(abs(du)<=3 && abs(dv)<=3) {
            for(int i=1;i<=4;i++) {
                Block block=AIR;
                if(abs(du)==3 && abs(dv)==3) block=DARK_OAK_LOG;
                else if(abs(du)==3 || abs(dv)==3) {
                    block=i==2 && (du==0 || dv==0)?GLASS:OAK_PLANKS;
                    if(dv==-3 && du==0 && i<4) block=AIR;
                }
                if(du==-2 && dv==1 && i==1) block=FLETCHING_TABLE;
                if(du==0 && dv==0 && i==4) block=GLOWSTONE;
                c.setBlockState(pos.set(x,deck+i,z),block.defaultBlockState(),false);
            }
            if(du==2 && (dv==0 || dv==1)) {
                Direction toward=(p.seed()&1)==0?Direction.EAST:Direction.SOUTH;
                if(b<0) toward=toward.getOpposite();
                var bed=RED_BED.defaultBlockState().setValue(BedBlock.FACING,toward)
                        .setValue(BedBlock.PART,dv==0?BedPart.FOOT:BedPart.HEAD);
                c.setBlockState(pos.set(x,deck+1,z),bed,false);
            }
            if(du==0 && dv==0) {
                var villager=EntityType.VILLAGER.create(region.getLevel());
                if(villager!=null) {
                    villager.moveTo(x+.5,deck+1,z+.5,0,0);
                    villager.setPersistenceRequired();
                    c.addEntity(villager);
                }
            }
        }
        int peak=4+(4-abs(du))/2;
        for(int i=4;i<=peak;i++)
            if(i==peak || abs(dv)==3) c.setBlockState(pos.set(x,deck+i,z),DARK_OAK_PLANKS.defaultBlockState(),false);
    }
}
