package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;
import java.util.*;

final class LandformReport {
    private final ServerLevel level;
    private final StringBuilder output;
    private final Set<String> missing=new LinkedHashSet<>(List.of("forest","maze","volcano","crystal","bridge",
            "gondola","mine","spire","abyss","stilt","dam","ice","grotto","panorama","islet","oak","beta"));
    LandformReport(ServerLevel level,StringBuilder out){this.level=level;this.output=out;}

    void verify(IslandTerrain terrain,List<String> failures) {
        for(int ring=2;ring<=20 && !missing.isEmpty();ring++)
            for(int i=-ring;i<=ring;i++) for(int j=-ring;j<=ring;j++) {
                if(Math.max(Math.abs(i),Math.abs(j))!=ring)continue;
                cell(terrain,i*448,j*448);
            }
        if(!missing.isEmpty()) failures.add("unverified "+missing);
    }

    private void cell(IslandTerrain t,int cx,int cz) {
        for(int x=cx-176;x<=cx+176;x+=16) for(int z=cz-176;z<=cz+176;z+=16) {
            var a=t.forms.sample(x,z);
            if(a!=null) {
                int y=a.level();
                long key=a.key();
                int ox=x-((key&1)==0?a.v():a.u()),oz=z-((key&1)==0?a.u():a.v());
                switch(a.kind()){
                    case PANORAMA -> {
                        test("panorama",ox,oz,key,0,74,0,AIR,SHORT_GRASS);
                        test("islet",ox,oz,key,18,63,11,GRASS_BLOCK);
                        test("oak",ox,oz,key,28,64,14,OAK_LOG);
                    }
                    case BETA -> {
                        var center=t.forms.sample(ox,oz);
                        test("beta",ox,oz,key,0,center.top(),0,GRASS_BLOCK,SAND,GRAVEL,DIRT);
                    }
                    case INVERTED -> test("forest",ox,oz,key,0,y-16,0,OAK_LOG);
                    case MAZE -> test("maze",ox,oz,key,0,y-13,0,AIR);
                    case VOLCANO -> test("volcano",ox,oz,key,0,y,0,LAVA);
                    case CRYSTAL -> test("crystal",ox,oz,key,0,y+3,0,AMETHYST_BLOCK);
                    case TWINS -> {
                        test("bridge",ox,oz,key,0,y-3,-9,SPRUCE_PLANKS);
                        test("gondola",ox,oz,key,0,y+4,9,SPRUCE_PLANKS);
                    }
                    case SPIRE -> {
                        test("mine",ox,oz,key,0,y-28,0,RAIL);
                        test("spire",ox,oz,key,0,y-199,0,STONE);
                    }
                    case ABYSS -> test("abyss",ox,oz,key,0,y+9,0,STONE_BRICKS,MOSSY_STONE_BRICKS);
                }
                return;
            }
            var site=t.waters.sample(x,z);
            if(site==null || site.upper()==null) continue;
            var p=site.upper();
            long key=p.seed();
            int u=(key&2)==0?-site.x():site.x(),v=site.z(),r=site.radius(),y=p.level();
            int ox=x-((key&1)==0?v:u),oz=z-((key&1)==0?u:v);
            int sign=(key&2)==0?-1:1;
            if(p.kind().marine()){
                test("stilt",ox,oz,key,0,y+4,(int)Math.round(.46*r)+8,SPRUCE_PLANKS);
                if(site.grotto())test("grotto",ox,oz,key,sign*(r+6),y-16,4,SHROOMLIGHT);
            }
            if(site.dam()) test("dam",ox,oz,key,sign*(r+5),y+1,0,STONE);
            if(p.kind()==SkyWaters.Kind.GLACIER) test("ice",ox,oz,key,8,y-1,7,SEA_LANTERN);
            return;
        }
    }

    private void test(String id,int ox,int oz,long key,int u,int y,int v,Block... expected){
        if(!missing.contains(id)) return;
        var pos=new BlockPos(ox+((key&1)==0?v:u),y,oz+((key&1)==0?u:v));
        var state=level.getBlockState(pos);
        for(Block block:expected) if(state.is(block)){
            output.append("landcheck ").append(id).append(" ").append(pos).append(" ").append(state).append("\n");
            missing.remove(id);
            break;
        }
    }
}
