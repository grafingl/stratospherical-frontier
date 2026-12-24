package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Match registry keys: many unrelated structures share the yungsapi:yung_jigsaw type. */
public final class YungTerrain {
    private YungTerrain() {}
    public enum Style { OTHER, MINE, DUNGEON, STRONGHOLD, SURFACE }

    static Style classify(String ns) {
        return switch(ns) {
            case "bettermineshafts" -> Style.MINE;
            case "betterdungeons" -> Style.DUNGEON;
            case "betterstrongholds" -> Style.STRONGHOLD;
            case "betterdeserttemples","betterjungletemples","betterwitchhuts","betteroceanmonuments" -> Style.SURFACE;
            default -> Style.OTHER;
        };
    }

    public static Style style(StructureManager manager, Structure s) {
        var key=manager.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(s);
        return key==null?Style.OTHER:classify(key.getNamespace());
    }

    static boolean cover(Style style, FrontierSettings settings, boolean vanilla) {
        return switch(style) {
            case MINE -> settings.enabled(Y_MINES);
            case DUNGEON -> settings.enabled(Y_DUNGEONS);
            case STRONGHOLD -> settings.enabled(Y_STRONGHOLDS);
            case SURFACE -> false;
            default -> vanilla;
        };
    }

    // VerticalEntrance reserves a 49x49 search volume up to maxBuildHeight.
    // Its actual shaft is placed by YUNG after the surface has been generated.
    static BoundingBox envelope(Style style, BoundingBox b, int ceiling) {
        if(style!=Style.MINE || b.maxY()<ceiling-1 || b.getYSpan()<48) return b;
        var center=b.getCenter();
        int x=center.getX(),z=center.getZ();
        return new BoundingBox(x-5,b.minY(),z-5,x+5,b.minY()+9,z+5);
    }

    static int supportDepth(BoundingBox b,int x,int z) {
        double d=VillageIslands.distance(b,x,z);
        if(d>=9) return 0;
        return (int)Math.round((16+3*Math.sin(x*.31)*Math.cos(z*.24))*(1-d/9));
    }

    static void foundations(StructureManager manager,ChunkAccess chunk) {
        var pos=chunk.getPos();
        var cursor=new BlockPos.MutableBlockPos();
        int[] bases=null;
        for(var start:manager.startsForStructure(pos,s->style(manager,s)==Style.SURFACE)) {
            if(bases==null){bases=new int[256];java.util.Arrays.fill(bases,Integer.MAX_VALUE);}
            for(var piece:start.getPieces()) {
                var b=piece.getBoundingBox();
                for(int x=Math.max(pos.getMinBlockX(),b.minX());x<=Math.min(pos.getMaxBlockX(),b.maxX());x++)
                    for(int z=Math.max(pos.getMinBlockZ(),b.minZ());z<=Math.min(pos.getMaxBlockZ(),b.maxZ());z++){
                        int i=(x&15)+16*(z&15);
                        bases[i]=Math.min(bases[i],b.minY());
                    }
            }
            for(var piece:start.getPieces()) {
                var b=piece.getBoundingBox();
                if(b.minY()<=chunk.getMinBuildHeight()+1 || b.minY()>=chunk.getMaxBuildHeight()) continue;
                for(int x=Math.max(pos.getMinBlockX(),b.minX()-8);x<=Math.min(pos.getMaxBlockX(),b.maxX()+8);x++)
                    for(int z=Math.max(pos.getMinBlockZ(),b.minZ()-8);z<=Math.min(pos.getMaxBlockZ(),b.maxZ()+8);z++){
                        if(b.minY()>bases[(x&15)+16*(z&15)]) continue;
                        int depth=supportDepth(b,x,z);
                        for(int y=b.minY()-1;y>=Math.max(chunk.getMinBuildHeight(),b.minY()-depth);y--){
                            cursor.set(x,y,z);
                            if(!chunk.getBlockState(cursor).isAir()) break;
                            chunk.setBlockState(cursor,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),false);
                        }
                    }
            }
        }
    }

    // Cache the pre-carve column once. A previously dug block must not become
    // the "bottom" for the next operation in the same cave.
    private static final ThreadLocal<Shell> SHELL=new ThreadLocal<>();
    private record Shell(int depth,java.util.BitSet[] floors) {}
    public static void begin(int blocks){if(blocks>0) SHELL.set(new Shell(blocks,new java.util.BitSet[256]));}
    public static void end(){SHELL.remove();}

    static java.util.BitSet protectedBlocks(int height,int depth,java.util.function.IntPredicate solid) {
        var result=new java.util.BitSet(height);
        int run=0;
        for(int i=0;i<height;i++) {
            if(!solid.test(i)) run=0;
            else if(++run<=depth) result.set(i);
        }
        return result;
    }
    public static boolean thinFloor(ChunkAccess c,BlockPos p) {
        Shell shell=SHELL.get();
        if(shell==null || c.isOutsideBuildHeight(p.getY())) return false;
        int idx=(p.getX()&15)+16*(p.getZ()&15);
        var floors=shell.floors();
        if(floors[idx]==null) {
            var cursor=new BlockPos.MutableBlockPos();
            floors[idx]=protectedBlocks(c.getHeight(),shell.depth(),i->{
                var below=c.getBlockState(cursor.set(p.getX(),c.getMinBuildHeight()+i,p.getZ()));
                return !below.isAir() && below.getFluidState().isEmpty();
            });
        }
        return floors[idx].get(p.getY()-c.getMinBuildHeight());
    }
}
