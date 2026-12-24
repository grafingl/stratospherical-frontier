package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import java.util.concurrent.ConcurrentHashMap;
import static java.lang.Math.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.*;

public final class ClassicTerrain {
    private ClassicTerrain() {}
    private static final BetaNoise MENU=new BetaNoise(BetaNoise.MENU);
    private static final ConcurrentHashMap<Long,BetaNoise> cache=new ConcurrentHashMap<>();
    private static BetaNoise sampler(long key){
        var old=cache.get(key);
        if(old!=null)return old;
        if(cache.size()>=8) {var it=cache.keySet().iterator();if(it.hasNext()) cache.remove(it.next());}
        return cache.computeIfAbsent(key,BetaNoise::new);
    }
    public static Shape profile(Kind k,long key,int u,int v,int r,int y,int relief,int arches,boolean lake) {
        boolean rare=k==Kind.PANORAMA;
        long h=rare?BetaNoise.MENU:key;
        double d=hypot(u,v);
        double edge=r-d+min(1,d/r)*(4*sin(u*.091)*cos(v*.11)+2*sin(v*.21+u*.14));
        if(edge< -26)return null;
        double inner=clamp(edge/18,0,1);
        int bottom=y-5-(int)(inner*(25+5*sin(u*.09)*cos(v*.11)+10*max(0,1-d/r)));
        if(edge<=0)return new Shape(k,h,u,v,r,y,edge,y,bottom,0,0,false,false,0);
        var col=rare?MENU.at(60+u,-67+v):sampler(key).at(u,v);
        double scale=rare?1:relief/46.;
        int offset=col.top()-63;
        int height=offset<0?(lake?max(-18,offset):1):min(65,(int)round(offset*scale));
        int top=y+(int)round(2+(height-2)*inner);
        if(edge<6)top=max(y+1,top);
        int floor=0,roof=0;
        if(col.roof()>col.floor() && inner==1 && arches>0){
            int ceiling=y+(int)round((col.roof()-63)*scale);
            int depth=(int)round((col.roof()-col.floor())*scale*arches/100);
            if(depth>1 && ceiling<=top && ceiling-depth>bottom+3 && ceiling>y){
                floor=ceiling-depth;roof=ceiling;
            }
        }
        return new Shape(k,h,u,v,r,y,edge,top,min(bottom,top-5),floor,roof,false,false,0);
    }
}
