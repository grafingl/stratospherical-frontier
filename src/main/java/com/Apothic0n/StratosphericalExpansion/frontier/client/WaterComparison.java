package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.SkyWaters.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.ComparisonScene.*;
import static java.lang.Math.*;

/** Oblique section of a single seeded basin. Probability controls show the two outcomes. */
final class WaterComparison {
    private final int[] pixels;
    private WaterComparison(int[] pixels) {this.pixels=pixels;}

    static void draw(int[] pixels,FrontierParam p,boolean high,double value) {
        new WaterComparison(pixels).scene(p,high,value);
    }

    private void bar(int x,int a,int b,int color) {
        if(x<0 || x>=W) return;
        for(int y=max(0,a);y<=min(H-1,b);y++) pixels[y*W+x]=0xff000000|color;
    }

    private void scene(FrontierParam p,boolean high,double value) {
        Kind k=Kind.OCEAN;
        boolean type=false;
        for(int i=0;i<SkyWaters.TYPES.length;i++) if(SkyWaters.TYPES[i]==p) {
            k=Kind.values()[i];type=true;
        }
        if(p==W_RIVER_WIDTH || p==W_RIVER_DEPTH || p==W_BENDS || p==W_CASCADES) k=Kind.RIVER;
        if(p==W_LAKE_SIZE || p==W_LAKE_DEPTH || p==W_BREACH) k=Kind.LAKE;
        if(p==W_CRACKS) k=Kind.FROZEN;
        if(p==W_REEFS) k=Kind.ATOLL;
        if(p==W_TIERS || p==W_DROP) k=Kind.SEA;
        if(p==W_FREQUENCY) {
            for(int i=0;i<5;i++) {
                int x=22+i*25,y=26+i%2*34;
                for(int j=-19;j<=19;j++) {
                    int d=19-abs(j);
                    bar(x+j,y,y+3+d/2,0x645345);
                    bar(x+j,y-2,y+1,0x88af50);
                    if(high && d>5) bar(x+j,y-2,y+d/3,0x27a6dd);
                }
            }
            return;
        }
        if(!high && (type || p==W_WATERS)) {
            for(int x=11;x<W-11;x++) {
                int t=(int)(43+sin(x*.14)*3);
                bar(x,t,55+min(x-11,W-11-x)/3,0x605a5b);
                bar(x,t,t+5,0x8c5a36);
                bar(x,t-2,t,0x86b845);
            }
            return;
        }
        var config=FrontierSettings.DEFAULTS;
        for(var field:new FrontierParam[]{W_CASCADES,W_TIERS,W_BREACH,W_DRAINS,W_TRENCHES,W_WRECKS,W_TEMPLES,W_ISLETS,W_REEFS})
            config=config.with(field,0);
        if(k.river()) config=config.with(W_RIVER_WIDTH,21);
        if(k==Kind.ATOLL) config=config.with(W_REEFS,100);
        if(p==W_DROP) config=config.with(W_TIERS,100);
        config=config.with(p,value);
        var water=new SkyWaters(config,0,0);
        boolean tiers=p==W_DROP || p==W_CASCADES || p==W_TIERS;
        boolean overhead=k.river() && !tiers && k!=Kind.CAVE_RIVER && p!=W_RIVER_DEPTH || p==W_CRACKS || p==W_REEFS || p==W_ISLETS || k==Kind.SWAMP;
        double scale=tiers?3.05:k.marine()?2.92:k.river()?2.25:p==W_LAKE_SIZE?1.8:k==Kind.POND?.82:1.55;
        double height=overhead?.18:tiers?.48:k.marine()?.68:1.05;
        int plane=tiers?26:44;
        for(int z=-40;z<=(overhead?40:0);z++) for(int x=0;x<W;x++) {
            double u=(x-72)*scale,v=z*scale*(overhead?1.65:1.2);
            if(p==W_DRAINS) v+=28;
            if(p==W_RIVER_DEPTH || k==Kind.CAVE_RIVER) v+=24*Math.sin(u*.043+.02454*123)+8*Math.sin(u*.097+.02454*123);
            Site site=water.example(k,u,v);
            if(site==null) continue;
            int y=plane+(int)(z*(overhead?.81:.5));
            if(site.hole()) { bar(x,y,H,0x48ade3);continue; }
            if(site.lower()!=null) column(site.lower(),x,y+(int)(config.get(W_DROP)*height),height,z);
            if(site.upper()!=null) column(site.upper(),x,y,height,z);
        }
        if(high && (tiers || p==W_BREACH)) {
            int lip=p==W_BREACH?117:p==W_CASCADES?106:101;
            int end=tiers?plane+(int)(config.get(W_DROP)*height):H;
            for(int i=0;i<4;i++) bar(lip+i,plane-1,end,i==0?0xabf5ff:0x3a9eed);
        }
        if(high && (p==W_TEMPLES || p==W_WRECKS)) {
            boolean temple=p==W_TEMPLES;
            for(int i=-18;i<=18;i++) {
                int x=72+i;
                if(temple) {
                    bar(x,56,60,0x42a59d);
                    if(abs(i)<=14 && i%6==0) bar(x,46,55,0x99dbbd);
                    bar(x,44+abs(i)/6,47,0x55bdb2);
                } else {
                    bar(x,52,60-abs(i)/3,0x784124);
                    if(i==2 || i==3) bar(x,38,53,0x57321d);
                    if(abs(i)<9) bar(x,42,43,0xcf9a61);
                }
            }
        }
    }

    private void column(Pool p,int x,int y,double h,int z) {
        int floor=y+(int)round((p.level()-p.floor())*h);
        int under=y+(int)round((p.level()-p.bottom())*h);
        int shade=floorMod(x/3,4)*0x040404;
        boolean glacier=p.kind()==Kind.GLACIER;
        bar(x,floor,under,glacier?0x599ac6:0x514f58+shade);
        bar(x,floor,(under+floor)/2,glacier?0x98d6fa:0x807979+shade);
        bar(x,floor-1,floor+1,p.wet()?0xd5b776:p.color());
        if(p.wet()) {
            int color=p.vault()?0x2074bc:p.color();
            bar(x,y,floor-1,color);
            bar(x,y-1,y,p.ice()?0xbcecff:color);
            if(!p.ice() && floorMod(31*x+17*z,83)==0) bar(x,y,y,0xa0def4);
            if(p.coral()) bar(x,floor-4,floor-1,x%2==0?0xff7963:0xf39ec5);

        }
        if(p.vault()) {
            int roof=y+(int)((p.level()-p.top())*h);
            bar(x,roof,y+(int)((p.level()-p.roof())*h),glacier?0x91cefa:0x685855);
            bar(x,roof-2,roof,p.color());
        }
        if(!p.wet() && z==0 && p.kind()==Kind.POND && x%11==0) {
            bar(x,floor-12,floor-1,0x77412c);
            for(int i=-4;i<=4;i++) bar(x+i,floor-16+abs(i)/2,floor-8,0x39754a);
        }
    }
}
