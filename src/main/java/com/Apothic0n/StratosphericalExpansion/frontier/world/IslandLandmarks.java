package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.*;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

/** Local column painter. No feature writes to a neighbouring chunk. */
public final class IslandLandmarks {
    private final ChunkAccess chunk;
    private final FrontierSettings s;
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
    private int x,z;
    private IslandLandmarks(ChunkAccess c,FrontierSettings s){chunk=c;this.s=s;}

    public static void generate(ChunkAccess chunk,Landforms forms,FrontierSettings settings) {
        if(!settings.enabled(F_ENABLED)) return;
        var painter=new IslandLandmarks(chunk,settings);
        var cp=chunk.getPos();
        for(int x=cp.getMinBlockX();x<=cp.getMaxBlockX();x++)
            for(int z=cp.getMinBlockZ();z<=cp.getMaxBlockZ();z++) {
                Shape a=forms.sample(x,z);
                if(a==null || a.edge()<=-10 && a.kind()!=Kind.TWINS) continue;
                painter.x=x;painter.z=z;
                painter.paint(a);
            }
    }
    private void put(int y,Block block) { put(y,block.defaultBlockState()); }
    private void put(int y,BlockState state) {
        if(chunk.isOutsideBuildHeight(y)) return;
        pos.set(x,y,z);
        if(chunk.getBlockState(pos)!=state) chunk.setBlockState(pos,state,false);
    }
    private void span(int first,int last,Block block){for(int y=first;y<=last;y++) put(y,block);}
    private void paint(Shape a) {
        int u=a.u(),v=a.v(),y=a.level(),top=a.top(),bottom=a.bottom();
        long h=mix(a.key()+u*341873128712L+v*132897987541L);
        if(a.land()) {
            Block skin=switch(a.kind()){
                case VOLCANO -> floorMod(h,6)==0?BLACKSTONE:BASALT;
                case ABYSS -> floorMod(h,7)==0?TUFF:DEEPSLATE;
                case CRYSTAL -> CALCITE;
                case INVERTED -> STONE;
                default -> GRASS_BLOCK;
            };
            // Restore the rim after density interpolation. Preserve natural cave and ore interiors.
            span(top+1,top+8,AIR);
            span(top-2,top-1,skin==GRASS_BLOCK?DIRT:skin);
            put(top,skin);
            span(bottom,bottom+1,a.kind()==Kind.INVERTED?MOSS_BLOCK:a.kind()==Kind.ABYSS?DEEPSLATE:STONE);
            if(a.tunnel()){
                span(a.floor()+1,a.roof()-1,AIR);
                put(a.floor(),STONE); put(a.roof(),STONE);
                if(a.mine() && abs(v)<=2) {
                    int floor=a.floor();
                    put(floor,SPRUCE_PLANKS);
                    if(u%6==0) {
                        if(abs(v)==2) span(floor+1,floor+4,SPRUCE_LOG);
                        put(floor+4,STRIPPED_SPRUCE_LOG);
                        if(v==1) put(floor+3,LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
                    }
                    if(v==0 && floorMod(u,17)!=5) put(floor+1,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
                            (a.key()&1)==0?net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH:
                                    net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
                }
            }
            switch(a.kind()) {
                case VOLCANO -> {
                    if(a.lava()) {
                        span(top+1,y,LAVA);
                        chunk.markPosForPostprocessing(new BlockPos(x,y,z));
                    } else if(abs(u)==a.crater()+2 && abs(v)==4 && chance(s,F_SMOKE,h)) {
                        put(top+1,CAMPFIRE);
                        put(top+2,MAGMA_BLOCK);
                    }
                }
                case INVERTED -> hanging(a,h);
                case CRYSTAL -> crystal(a);
                case ABYSS -> {
                    if(chance(s,F_RUINS,a.key())) ruins(y,u,v,h);
                    int du=floorMod(u+6,12)-6,dv=floorMod(v+6,12)-6;
                    long key=a.key()+31L*(u-du)+97L*(v-dv);
                    if(top-bottom>11 && du*du+dv*dv<=3 && chance(s,F_VEINS,key)) {
                        Block ore=switch(floorMod(mix(key),12)){
                            case 0 -> DEEPSLATE_DIAMOND_ORE;
                            case 1,2 -> DEEPSLATE_GOLD_ORE;
                            case 3,4 -> DEEPSLATE_REDSTONE_ORE;
                            default -> DEEPSLATE_IRON_ORE;
                        };
                        int at=y-7-floorMod(key,4);
                        if(at>bottom+2 && chunk.getBlockState(pos.set(x,at,z)).isSolidRender(chunk,pos)) put(at,ore);
                    }
                }
                default -> {}
            }
        }
        if(a.kind()==Kind.TWINS) twins(a);
    }

    private void hanging(Shape a,long h) {
        int u=a.u(),v=a.v(),base=a.bottom();
        int dx=floorMod(u+6,12)-6,dz=floorMod(v+6,12)-6;
        int r=max(abs(dx),abs(dz));
        long key=a.key()+1543L*(u-dx)+997L*(v-dz);
        int height=7+floorMod(mix(key),5);
        if(r<=3 && hypot(u-dx,v-dz)<a.radius()-10 && chance(s,F_TREES,key)) {
            for(int i=height-4;i<=height;i++)
                if(r<=(i==height?1:i==height-1?2:3) && dx*dx+dz*dz<14)
                    put(base-i,OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
            if(r==0) span(base-height+2,base-1,OAK_LOG);
            return;
        }
        // Offset mushrooms into the clearings between trees so both sliders are independent.
        dx=floorMod(u,12)-6;
        dz=floorMod(v,12)-6;
        r=max(abs(dx),abs(dz));
        key=a.key()+1543L*(u-dx)+997L*(v-dz);
        if(r<=2 && hypot(u-dx,v-dz)<a.radius()-10 && chance(s,F_FUNGI,key)) {
            if(r==0) span(base-5,base-1,MUSHROOM_STEM);
            if(abs(dx)+abs(dz)<4) put(base-(r==2?5:6),RED_MUSHROOM_BLOCK);
        } else if(floorMod(h,5)==0 && chance(s,F_VINES,h)){
            int length=2+floorMod(h>>9,8);
            for(int i=1;i<length;i++) put(base-i,CAVE_VINES_PLANT);
            put(base-length,CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES,true));
        }
    }

    private void crystal(Shape a) {
        int u=a.u(),v=a.v();
        int dx=floorMod(u+6,12)-6,dz=floorMod(v+6,12)-6;
        long key=a.key()+163L*(u-dx)+131L*(v-dz);
        if(!chance(s,F_SHARDS,key) || hypot(u-dx,v-dz)>a.radius()-8) return;
        int height=(int)s.get(F_SHARD_HEIGHT);
        height=height/2+floorMod(mix(key),height/2+1);
        for(int i=-5;i<=height;i++){
            int r=max(1,(int)(3.8*(1-pow(max(0,i)/(double)height,4))));
            int off=dx-(int)(i*.14*signum((key&1)-.5));
            if(abs(off)+abs(dz)<=r && a.level()+i>a.top())
                put(a.level()+i,i==height?AMETHYST_CLUSTER:AMETHYST_BLOCK);
        }
    }

    private void twins(Shape a) {
        int u=a.u(),v=a.v(),y=a.level(),gap=(int)s.get(F_GAP)/2;
        int end=gap+7;
        if(abs(u)>end+4) return;
        double sag=max(0,1-pow(u/(double)end,2));
        if(abs(v+9)<=2 && chance(s,F_ROPE,a.key())) {
            int deck=y+1-(int)round(4*sag);
            if(abs(u)<gap-3) span(deck-2,y+5,AIR);
            if(abs(u)>gap-5 || !chance(s,F_BROKEN,a.key()+u)) put(deck,SPRUCE_PLANKS);
            if(abs(v+9)==2) {
                if(abs(u)==end) span(y-2,y+5,STRIPPED_OAK_LOG);
                else if(u%4==0) span(deck+1,deck+2,OAK_FENCE);
                put(deck+3,CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS,
                        (a.key()&1)==0?Direction.Axis.Z:Direction.Axis.X));
            }
        }
        if(abs(v-9)<=4 && chance(s,F_CABLE,a.key())) {
            int line=y+14-(int)round(4*sag);
            int side=abs(v-9);
            if(abs(abs(u)-end)<=4) {
                put(y+1,DARK_OAK_PLANKS);
                if(abs(u)==end && side==3) span(y+2,y+14,SPRUCE_LOG);
                if(abs(u)==end && side<=3) put(y+14,STRIPPED_SPRUCE_LOG);
            }
            if(side==0) put(line,CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS,
                    (a.key()&1)==0?Direction.Axis.Z:Direction.Axis.X));
            if(abs(u)<=2 && side<=2) {
                put(y+4,SPRUCE_PLANKS);put(y+8,DARK_OAK_PLANKS);
                if(side==2 && abs(u)==2) span(y+5,y+7,STRIPPED_OAK_LOG);
                else if(side==2 || abs(u)==2) put(y+5,SPRUCE_FENCE);
                if(u==0 && side==0) put(y+9,CHAIN);
            }
        }
    }

    static Block ruinBlock(int u,int v,int dy,long h) {
        int a=abs(u),b=abs(v);
        if(a>10 || b>9) return null;
        if(dy==0) return floorMod(h,4)==0?CRACKED_STONE_BRICKS:STONE_BRICKS;
        if(b%7==0 && (a==5 && dy<=7 || a<5 && dy==9-(a*a)/8 || a==4 && dy==6))
            return floorMod(h+dy,4)==0?MOSSY_STONE_BRICKS:STONE_BRICKS;
        if(a==9 && b%3==0 && dy<=1+floorMod(h,5)) return CHISELED_STONE_BRICKS;
        return null;
    }
    private void ruins(int y,int u,int v,long h) {
        for(int i=0;i<10;i++) {
            Block b=ruinBlock(u,v,i,h);
            if(b!=null) put(y+i,b);
        }
    }
}
