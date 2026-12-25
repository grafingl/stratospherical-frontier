package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static java.lang.Math.*;

/** All offsets are local to a seeded cell. Half-open regions share no block columns. */
public final class Landforms {
    public enum Kind { INVERTED, MAZE, VOLCANO, CRYSTAL, TWINS, SPIRE, ABYSS, BETA, PANORAMA }
    private static final Kind[] kinds=Kind.values();
    private final int[] weights=new int[6];
    private final FrontierSettings s;
    private final SkyWaters waters;
    private final double protect;
    private final int frequency;
    private final long seed;
    public Landforms(FrontierSettings s,long seed,double protect,SkyWaters waters) {
        this.s=s;
        this.seed=seed;
        this.protect=protect;
        this.waters=waters;
        frequency=s.enabled(F_ENABLED)?(int)s.get(F_FREQUENCY):0;
        int n=0,total=0;
        for(var p:new FrontierParam[]{F_INVERTED,F_MAZE,F_VOLCANO,F_CRYSTAL,F_TWINS,F_SPIRE})
            weights[n++]=total+=(int)s.get(p);
    }
    public static long mix(long x) {
        x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;
        x=(x^(x>>>27))*0x94d049bb133111ebL;
        return x^(x>>>31);
    }
    public static boolean chance(FrontierSettings settings,FrontierParam p,long key) {
        return floorMod(mix(key+p.id().hashCode()),100)<settings.get(p);
    }
    public record Shape(Kind kind,long key,int u,int v,int radius,int level,double edge,
                        int top,int bottom,int floor,int roof,boolean mine,boolean vent,int crater) {
        public boolean land() { return edge>0; }
        public boolean tunnel(){return roof>floor;}
        public boolean classic(){return kind==Kind.BETA || kind==Kind.PANORAMA;}
        public boolean lake(){return classic() && land() && top<level;}
        public boolean lava(){return kind==Kind.VOLCANO && (vent || hypot(u,v)<crater);}
        public int color(){return switch(kind){
            case BETA, PANORAMA -> lake()?0xff327ddb:top<=level+1?0xffead591:top>level+29?0xff888888:0xff7ac349;
            case ABYSS -> 0xff344450;
            case CRYSTAL -> 0xffaa8ade;
            case VOLCANO -> lava()?0xffff7026:0xff513e40;
            case SPIRE -> 0xffabaea0;
            case INVERTED -> 0xff937d64;
            default -> 0xff669744;
        };}
    }
    // A 448-block cell boundary always falls on a chunk boundary.
    // Reuse the immutable plan across all 256 columns of a surface pass.
    public record Cell(Kind kind,long key,int cx,int cz,int radius) {}

    public Shape sample(double x,double z) {
        return sample(cellAt(x,z),x,z);
    }

    public Cell cellAt(double x,double z) {
        if(frequency==0) return null;
        int a=(int)floor(x/448+.5),b=(int)floor(z/448+.5);
        long h=mix(seed+0x529e1L+a*318692353L+b*17465177L);
        if(floorMod(h,100)>=frequency || waters.reserved(a,b)) return null;
        Kind k=Kind.ABYSS;
        int oneIn=(int)s.get(F_PANORAMA);
        if(oneIn>0 && floorMod(mix(h+501),oneIn)==0) k=Kind.PANORAMA;
        else if(chance(s,F_ABYSS,h)) k=Kind.ABYSS;
        else if(chance(s,F_BETA,h)) k=Kind.BETA;
        else {
            if(weights[5]==0) return null;
            int roll=floorMod(mix(h+1),weights[5]),i=0;
            while(roll>=weights[i]) i++;
            k=kinds[i];
        }
        int radius=(int)s.get(k==Kind.SPIRE?F_SPIRE_WIDTH:k==Kind.ABYSS?F_ABYSS_SIZE:F_SIZE);
        if(k==Kind.TWINS) radius=max(radius,(int)s.get(F_GAP)/2+38);
        if(k==Kind.BETA) radius=(int)s.get(F_BETA_RADIUS);
        if(k==Kind.PANORAMA) radius=114;
        int jitter=178-radius;
        int cx=a*448+floorMod(mix(h+2),2*jitter+1)-jitter;
        int cz=b*448+floorMod(mix(h+3),2*jitter+1)-jitter;
        if(cx*(double)cx+cz*(double)cz<(protect+radius+46)*(protect+radius+46)) return null;
        return new Cell(k,h,cx,cz,radius);
    }

    public Shape sample(Cell cell,double x,double z) {
        if(cell==null) return null;
        Kind k=cell.kind;
        long h=cell.key;
        var radius=cell.radius;
        double u=x-cell.cx,v=z-cell.cz;
        if(abs(u)>radius+40 || abs(v)>radius+40) return null;
        if(k!=Kind.PANORAMA && (h&1)==0){double t=u;u=v;v=t;}
        return profile(k,h,u,v,radius);
    }
    private Shape profile(Kind k,long h,double x,double z,int r) {
        int u=(int)round(x),v=(int)round(z);
        if(k==Kind.PANORAMA) return ClassicTerrain.profile(k,h,u,v,r,63,46,100,true);
        if(k==Kind.BETA) {
            int base=(int)clamp(s.get(MEAN_HEIGHT)+s.get(NEIGHBOR_DIFF)*.55*sin((h>>>24&255)*.02454)+s.get(SPREAD)*cos(h&255),14,166);
            return ClassicTerrain.profile(k,h,u,v,r,base,(int)s.get(F_BETA_RELIEF),(int)s.get(F_BETA_ARCH),chance(s,F_BETA_LAKE,h));
        }
        double phase=(h>>>24&255)*.02454;
        double rough=sin(x*.132+phase)*cos(z*.091)+.5*sin(z*.216-x*.123)+.24*sin(x*.53+z*.37);
        double dist=hypot(x,z);
        double d=dist+min(1,dist/r)*rough*min(6,r*.12);
        double edge=r-d;
        if(edge< -26) return null;
        int level=(int)clamp(s.get(MEAN_HEIGHT)+s.get(NEIGHBOR_DIFF)*.55*sin(phase)+s.get(SPREAD)*cos(h&255),
                14,166);
        int floor=0,roof=0;
        boolean vent=false;
        if(k==Kind.TWINS) edge=min(edge,abs(x)-s.get(F_GAP)*.5-2*sin(z*.12));
        if(k==Kind.ABYSS) level=(int)s.get(F_ABYSS_Y);
        if(k==Kind.SPIRE) level=max(level,(int)s.get(F_SPIRE_HEIGHT)-48);
        double inner=clamp(edge/18,0,1);
        int top=level+(int)round(rough*3*inner);
        int bottom=level-4-(int)(inner*(30+rough*4+10*max(0,1-d/r)));
        boolean mine=(k==Kind.SPIRE || k==Kind.MAZE) && chance(s,F_MINES,h);
        switch(k) {
            case INVERTED -> {
                bottom=level-14;
                top=level-10+(int)(63*pow(max(0,1-d/r),1.45)+inner*rough*4);
            }
            case MAZE -> {
                double step=s.get(F_SPACING),width=s.get(F_PASSAGE)/2;
                double a=x+4*sin(z*.09+phase), b=z+4*sin(x*.09);
                double lane=min(abs(a-step*round(a/step)),abs(b-step*round(b/step)));
                if(lane<=width) {
                    floor=level-15;
                    roof=floor+5+(int)round(2*(1-lane/width));
                }
                bottom=min(bottom,level-21);
            }
            case VOLCANO -> {
                double crater=s.get(F_CRATER);
                level+= (int)s.get(F_CONE)-6;
                double slope=clamp((d-crater)/(r-crater),0,1);
                int lip=level+5-(int)(slope*s.get(F_CONE));
                if(dist<=crater+3) lip=max(lip,level+4);
                vent=chance(s,F_STREAMS,h) && x>0 && abs(z)<=2;
                top=dist<crater?level-5:vent?level-1-(int)(max(0,dist-crater)*s.get(F_CONE)/(r-crater)):lip+(int)(rough*2);
                // Beyond the rim only the first lip is a source. The rest is flowing lava.
                if(vent && dist>=crater) vent=dist<crater+1;
                bottom=min(bottom,top-5);
            }
            case TWINS -> {
                if(abs(v)<23) top=level;
                bottom=min(bottom,level-10);
            }
            case SPIRE -> {
                top=level-(int)(pow(clamp(d/r,0,1),4)*17);
                bottom=level-(int)s.get(F_SPIRE_HEIGHT)+1+(int)(pow(clamp(d/r,0,1),2)*s.get(F_SPIRE_HEIGHT)*.39);
            }
            case ABYSS -> {
                top=level+(int)(rough*min(3,dist/6));
                if(dist<15) top=level;
                bottom=max(-55,level-4-(int)(inner*21));
            }
            default -> {}
        }
        if(mine && abs(v)<=2) {
            floor=level-(k==Kind.SPIRE?29:15);
            roof=floor+6;
        }
        return new Shape(k,h,u,v,r,level,edge,top,bottom,floor,roof,mine,vent,(int)s.get(F_CRATER));
    }
}
