package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static java.lang.Math.*;

/** Each region owns its shoreline, elevation and outlets. No neighbour chunk access or shared RNG. */
public final class SkyWaters {
    public enum Kind {
        OCEAN, SEA, RIVER, LAKE, MOUNTAIN, VOLCANO, LAGOON, FROZEN, POND, SWAMP, GLACIER, ATOLL, CAVE_RIVER;
        public boolean marine() { return this==OCEAN || this==SEA; }
        public boolean river() { return this==RIVER || this==CAVE_RIVER; }
    }
    public static final FrontierParam[] TYPES={W_OCEAN,W_SEA,W_RIVER,W_LAKE,W_MOUNTAIN,W_VOLCANO,
            W_LAGOON,W_FROZEN,W_POND,W_SWAMP,W_GLACIER,W_ATOLL,W_CAVE_RIVER};
    private static final Kind[] KINDS=Kind.values();
    private final FrontierSettings s;
    private final int[] weights=new int[TYPES.length];
    private final long seed;
    private final double protection;
    private final int frequency;
    private static final int GRID=448;

    public SkyWaters(FrontierSettings settings,long seed,double protection) {
        this.seed=seed;
        this.protection=protection;
        s=settings;
        int sum=0;
        for(int i=0;i<TYPES.length;i++) weights[i]=sum+=(int)s.get(TYPES[i]);
        frequency=s.enabled(W_WATERS) && sum>0?(int)s.get(W_FREQUENCY):0;
    }

    public FrontierSettings settings() {return s;}

    private static long hash(long n) {
        n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;
        n=(n^(n>>>27))*0x94d049bb133111ebL;
        return n^(n>>>31);
    }
    private boolean chance(long h,int salt,FrontierParam p) {
        return floorMod(hash(h+salt),100)<s.get(p);
    }

    public record Pool(Kind kind,int level,int floor,int bottom,int roof,int top,
                       boolean spill,boolean ice,boolean coral,int landmark,int u,int v,long seed) {
        public boolean wet(){return floor<level;}
        public boolean vault(){return roof>level;}
        public int surface(){return vault()?top:max(level,floor);}
        public int color(){
            if(kind==Kind.GLACIER || ice) return 0xffacf0ff;
            if(!wet() || vault()) return switch(kind) {
                case VOLCANO -> 0xff52444a;
                case MOUNTAIN,LAGOON -> 0xff898885;
                case OCEAN,SEA,ATOLL -> 0xffebd491;
                default -> 0xff548e46;
            };
            return switch(kind) {
                case VOLCANO -> 0xffff6416;
                case SWAMP -> 0xff508775;
                case ATOLL -> 0xff25c6c7;
                default -> coral?0xff59c7b5:level-floor>16?0xff21479e:0xff338cce;
            };
        }
    }
    public record Site(Pool upper,Pool lower,boolean hole,double edge,int x,int z,int radius,boolean dam,boolean grotto) {
        Site(Pool upper,Pool lower,boolean hole,double edge){ this(upper,lower,hole,edge,0,0,0,false,false); }
    }

    boolean reserved(int a,int b) {
        return frequency>0 && floorMod(hash(seed+341873128712L*a+132897987541L*b+0x615d),100)<frequency;
    }

    // A 448-block cell boundary always falls on a chunk boundary.
    // Reuse the immutable plan across all 256 columns of a surface pass.
    public record Cell(Kind kind,long key,int cx,int cz,double radius,boolean tier) {}

    public Site sample(double x,double z) {
        return sample(cellAt(x,z),x,z);
    }

    public Cell cellAt(double x,double z) {
        if(frequency==0) return null;
        int a=(int)floor(x/GRID+.5),b=(int)floor(z/GRID+.5);
        long h=hash(seed+341873128712L*a+132897987541L*b+0x615d);
        if(floorMod(h,100)>=frequency) return null;
        int index=0, pick=floorMod(hash(h+1),weights[weights.length-1]);
        while(pick>=weights[index]) index++;
        Kind k=KINDS[index];
        boolean river=k.river(), sea=k.marine();
        double radius=radius(k);
        boolean tier=river?chance(h,2,W_CASCADES):sea && chance(h,2,W_TIERS);
        tier &= s.get(MAX_HEIGHT)-s.get(MIN_HEIGHT)>=s.get(W_DROP);
        if(tier) radius=min(radius,118);
        int jitter=(int)max(4,GRID/2-radius-(tier?98:57));
        int cx=a*GRID+floorMod(hash(h+3),2*jitter+1)-jitter;
        int cz=b*GRID+floorMod(hash(h+4),2*jitter+1)-jitter;
        if(cx*(double)cx+cz*(double)cz<pow(protection+radius+65,2)) return null;
        return new Cell(k,h,cx,cz,radius,tier);
    }

    public Site sample(Cell cell,double x,double z) {
        if(cell==null) return null;
        Kind k=cell.kind;
        long h=cell.key;
        var radius=cell.radius;
        double u=x-cell.cx,v=z-cell.cz;
        if((h&1)==0){double t=u;u=v;v=t;}
        if((h&2)==0) u=-u;
        return profile(k,h,u,v,radius,cell.tier);
    }

    private double radius(Kind k) {
        return switch(k) {
            case OCEAN -> s.get(W_OCEAN_SIZE)*.5;
            case SEA -> s.get(W_OCEAN_SIZE)*.36;
            case RIVER,CAVE_RIVER -> 114;
            case POND -> s.get(W_LAKE_SIZE)*.14;
            case SWAMP,ATOLL,GLACIER -> s.get(W_LAKE_SIZE)*.72;
            default -> s.get(W_LAKE_SIZE)*.5;
        };
    }

    /** Fixed viewpoint for the settings comparison. Uses the same shoreline equations as worldgen. */
    public Site example(Kind k,double u,double v) {
        long h=123;
        boolean tier=k.river()?chance(h,2,W_CASCADES):k.marine() && chance(h,2,W_TIERS);
        return profile(k,h,u,v,min(radius(k),tier?118:200),tier);
    }

    private Site profile(Kind k,long h,double u,double v,double radius,boolean tier) {
        boolean river=k.river(), sea=k.marine();
        if(tier) u+=28;
        if(abs(v)>radius+54 || abs(u)>radius+100) return null;
        double phase=(h>>>12&255)*.02454;
        double ripple=sin(u*.093+phase)*cos(v*.076)+.52*sin(v*.19+u*.14)+.23*cos(v*.47-u*.31);
        double r=hypot(u,v*(river?1.38:1.04))+ripple*3+sin(v*.055+phase)*min(6,radius*.07);
        double margin=switch(k){
            case ATOLL -> 11;
            case POND,MOUNTAIN,VOLCANO -> 32;
            default -> 21;
        };
        double edge=radius+margin-r;
        double bend=s.fraction(W_BENDS)*(24*sin(u*.043+phase)+8*sin(u*.097+phase))*
                max(0,min(1,(radius-abs(u))/40));
        double lateral=abs(v-bend);
        double lip=radius+margin;
        if(tier || river) edge=min(edge,lip-u);
        int drop=(int)s.get(W_DROP);
        int minimum=max(sea?48:18,(int)s.get(MIN_HEIGHT)) ;
        if(tier) minimum=max(minimum,drop+max(-8,(int)s.get(MIN_HEIGHT)));
        int level=(int)clamp(s.get(MEAN_HEIGHT)+s.get(SPREAD)*sin(phase)+s.get(NEIGHBOR_DIFF)*.55*cos(h&255)
                +(k==Kind.MOUNTAIN?53:0),minimum,max(minimum,min(194,(int)s.get(MAX_HEIGHT))));
        double below=tier?hypot(u-lip-12,v*1.12)+ripple*2:999;
        if(edge< -24 && below>82) return null;
        Pool lower=null;
        if(below<61) {
            int y=level-drop;
            double d=river?max(abs(v-6*sin((u-lip)*.08))-s.get(W_RIVER_WIDTH)*.5,below-47):below-46;
            int bed=y+(int)clamp(floor(d*.6),-min(14,river?s.get(W_RIVER_DEPTH):s.get(W_DEPTH)),4);
            lower=new Pool(river?Kind.RIVER:Kind.SEA,y,bed,min(y-1,bed-1)-(int)min(23,(61-below)*1.3),
                    0,bed,false,false,false,0,0,0,h);
        }
        boolean drain=sea && chance(h,5,W_DRAINS);
        double shaft=hypot(u+radius*.24,v-radius*.21)+ripple;
        if(drain && shaft<8) return new Site(null,null,true,10);

        boolean dam=k==Kind.LAKE && s.enabled(F_ENABLED) && chance(h,60,F_DAM);
        boolean grotto=tier && sea && s.enabled(F_ENABLED) && chance(h,61,F_GROTTO);
        if(grotto && abs(v)<11 && u>lip-27) edge=lip-u;
        if(edge<=0) return new Site(null,lower,false,max(edge,61-below));
        boolean open=dam || tier || k!=Kind.GLACIER && k!=Kind.FROZEN && k!=Kind.VOLCANO && chance(h,6,W_BREACH);
        double delta=river?max(lateral-s.get(W_RIVER_WIDTH)*.5,-u-radius):r-radius;
        if(river && !open) delta=max(delta,u-radius);
        double depth=sea?s.get(W_DEPTH)*(k==Kind.SEA?.64:1):river?s.get(W_RIVER_DEPTH):s.get(W_LAKE_DEPTH);
        if(k==Kind.POND) depth=min(depth,4);
        if(k==Kind.ATOLL) depth=min(depth,12);
        double offset=delta<0?-depth*min(1,-delta/(river?s.get(W_RIVER_WIDTH)*.45:radius*.68)):
                min(5,delta*.38)+ripple*min(1,delta/6);
        if(k==Kind.MOUNTAIN || k==Kind.VOLCANO || k==Kind.LAGOON)
            offset+=max(0,sin(PI*clamp(delta/margin,0,1)))*(k==Kind.MOUNTAIN?23:11)*(1+.3*ripple);
        if(k==Kind.SWAMP) offset=max(offset,1.7*ripple-1);
        if(k==Kind.OCEAN && chance(h,7,W_TRENCHES))
            offset-=14*max(0,1-abs(v-9*sin(u*.05))/10)*clamp(-delta/32,0,1);
        if(sea && delta<0) {
            long cluster=hash(h+31*round(u/65)+137*round(v/65));
            if(chance(cluster,8,W_ISLETS)) {
                double dx=u-65*round(u/65)-floorMod(cluster,25)+12;
                double dz=v-65*round(v/65)-floorMod(cluster>>10,25)+12;
                double peak=2+floorMod(cluster>>19,6)+2*ripple;
                offset=max(offset,peak-hypot(dx,dz)*.82);
            }
        }
        if(drain && shaft<22) offset=min(offset,-depth-(22-shaft)*.65);
        double width=river?s.get(W_RIVER_WIDTH)*.5:5;
        boolean outlet=open && u>radius-12 && abs(v)<width;
        if(outlet) offset=min(offset,-2);
        if(dam && u>radius-12 && abs(v)<5) {
            offset=u<radius+5?-2:u<radius+6?1:-3;
            outlet=false;
        }
        int mark=0,du=0,dv=0;
        // Flat submerged shelves, with independent footprints and loot seeds.
        if(sea) {
            du=(int)round(u);dv=(int)round(v+round(radius*.38));
            if(abs(du)<=10 && abs(dv)<=8 && chance(h,9,W_TEMPLES) && depth>=10) mark=1;
            else {
                du=(int)round(u-round(radius*.44));dv=(int)round(v);
                if(abs(du)<=11 && abs(dv)<=6 && chance(h,10,W_WRECKS)) mark=2;
            }
            if(mark!=0) offset=-max(7,round(depth*.71));
        }
        int floorY=level+(int)floor(offset);
        boolean ice=k==Kind.FROZEN && floorY<level && !(chance(h+round(u/22),11,W_CRACKS)
                && abs(u-22*round(u/22)-4*sin(v*.16+phase)-ripple)<1.25);
        boolean coral=(sea || k==Kind.ATOLL) && mark==0 && offset< -2 && offset>=-13
                && chance(h+23*round(u/11)+round(v/11),12,W_REEFS) && ripple>.2;
        int roof=0,top=floorY;
        if(k==Kind.GLACIER || k==Kind.CAVE_RIVER && edge>8 && lateral<width+12+ripple*4) {
            if(k==Kind.GLACIER) floorY=level-5;
            roof=level+9+(int)(ripple*3);
            top=roof+8+(int)(4*cos(u*.09)+3*sin(v*.13));
            if(k==Kind.GLACIER && (edge<10 || ripple>1.05)) {
                floorY=top;
                roof=0;
            }
        }
        int bottom=max(-54,min(floorY-2,level-3)-(int)min(19+4*ripple+10*max(0,1-r/radius),edge*1.65));
        if(lower!=null) {
            bottom=max(bottom,lower.surface()+26);
            if(floorY<bottom+4) {
                floorY=bottom+4;
                if(roof==0) top=floorY;
            }
        }
        if(grotto && u>=lip-19 && abs(v)<=8) bottom=min(bottom,level-22);
        boolean spill=outlet && edge<4 || drain && shaft<11;
        if(dam && u>=radius+6 && abs(v)<5) level=floorY;
        return new Site(new Pool(k,level,floorY,bottom,roof,top,spill,ice,coral,mark,du,dv,h),lower,false,edge,
                (int)round(u),(int)round(v),(int)round(radius),dam,grotto);
    }
}
