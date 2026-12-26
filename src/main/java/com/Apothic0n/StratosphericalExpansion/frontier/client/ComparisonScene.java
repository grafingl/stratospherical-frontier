package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

import java.util.Arrays;

/** Small, deterministic cutaways. Both panels share the viewpoint and terrain seed. */
final class ComparisonScene {
    static final int W = 144, H = 96;
    private final int[] pixels = new int[W*H];
    private final boolean nether;
    private final FrontierParam p;
    private final boolean high;

    ComparisonScene(FrontierParam p, boolean high) {
        this.p = p;
        this.high = high;
        nether = p.category() == FrontierParam.Category.NETHER;
    }

    private void box(int x,int y,int w,int h,int color) {
        int left = Math.max(0,x), right = Math.min(W,x+w);
        if (right <= left) return;
        for (int j=Math.max(0,y);j<Math.min(H,y+h);j++)
            Arrays.fill(pixels,j*W+left,j*W+right,0xff000000|color);
    }

    private void land(int x,int y,int r,int depth,boolean soil) {
        for (int i=-r;i<=r;i++) {
            double u=(double)i/r;
            int d=(int)(depth*(1-u*u)*(.9+.07*Math.sin(i*.4)))+3;
            int top=y+(int)(4*u*u+Math.sin(i*.25));
            if (p==NETHER_ROUGHNESS && high) top+=(int)(7*Math.sin(i*.4));
            int shade=(Math.floorMod(i/3,4)*6)*0x10101;
            box(x+i,top,1,d,(nether?0x702d2b:0x505568)+shade);
            box(x+i,top,1,d/2,(nether?0x923c31:0x787e85)+shade);
            if (soil && !nether) {
                box(x+i,top,1,6,0x956642+shade);
                box(x+i,top,1,3,0x679633+shade);
            }
        }
    }

    private void tree(int x,int y) {
        box(x-2,y-14,4,17,0x64472c);
        box(x-9,y-20,18,11,0x285e36);
        box(x-6,y-24,12,10,0x45833e);
        box(x-8,y-20,10,5,0x639f45);
    }

    private void house(int x,int y) {
        box(x-10,y-14,20,16,0xd7ae72);
        box(x-7,y-9,5,6,0x598092);
        box(x+2,y-9,5,10,0x774827);
        for (int i=0;i<5;i++) box(x-13+i*2,y-14-i*2,26-4*i,3,0x973e29+i*0x070402);
    }

    private void stream(int x,boolean lava,boolean effect) {
        int bottom=lava && effect?64:96;
        box(x,33,9,bottom-33,lava?0xe64b19:0x3379cf);
        box(x+2,33,3,bottom-33,lava?0xffba24:0x74cffa);
        if (!effect) return;
        if (lava) {
            for(int i=0;i<6;i++) box(x-3+i,58+i*4,15-i*2,5,0x474351-i*0x030304);
        } else {
            for(int i=0;i<44;i++) {
                int spread=4+i/2;
                box(x+4+(i*37)%(2*spread)-spread,60+i/2,3,3,i%2==0?0xf3ffff:0xc2ecff);
            }
        }
    }

    static boolean usesIllustration(FrontierParam p) {
        return p.illustration()!=null && !p.illustration().equals("distance_size")
                && p.category()!=FrontierParam.Category.BEDROCK && p.category()!=FrontierParam.Category.ORES
                && p!=MODE;
    }

    int[] draw() { return draw(false); }

    int[] draw(boolean mixed) { return draw(mixed,high?p.max():p.min()); }

    int[] draw(boolean mixed,double value) {
        for(int y=0;y<H;y++) box(0,y,W,1,nether?0x411626+y/3*0x010000:0x649bef+y*0x010100);
        if (!nether) {
            box(9,15,37,4,0xe1eeff);
            box(16,12,17,4,0xe1eeff);
            box(108,23,26,3,0xe1eeff);
        }
        if (p.category()==FrontierParam.Category.FORMS) {
            new FormComparison(pixels).draw(p,high,value);
        } else if (p.category()==FrontierParam.Category.WATER) {
            WaterComparison.draw(pixels,p,high,value);
        } else if (p==CLEAR_SKY) {
            if (!high) box(0,47,W,H,0x020306);
            land(24,22,30,30,true);
            land(122,38,33,38,true);
        } else if (p==PLANT_SUPPORT) {
            land(72,58,51,28,true);
            for (int i=0;i<6;i++) {
                int y=i%2==0?52:26;
                if (y==26 && high) continue;
                box(35+i*14,y,4,8,0x4c8836);
                box(36+i*14,y-3,3,3,0xffcb45);
            }
        } else if (p.id().startsWith("sphere.")) {
            land(72,14,71,86,true);
            String key = p.id();
            int count = key.endsWith("spacing") ? (high?1:3)
                    : key.endsWith("chance") || key.endsWith("_weight") ? (high?3:0)
                    : key.endsWith("enabled") && !high ? 0 : 1;
            int y = key.endsWith("_depth") ? (high?66:34) : 50;
            int radius = key.endsWith("_diameter") ? (high?27:9) : 17;
            int shell = key.endsWith("_layers") && high ? 9 : 4;
            for (int n=0;n<count;n++) {
                int center = count==1 ? 72 : 32+40*n;
                for (int x=-radius;x<=radius;x++) for (int dy=-radius;dy<=radius;dy++) {
                    int d=x*x+dy*dy;
                    if (d>radius*radius) continue;
                    boolean liquid = d<(radius-shell)*(radius-shell) && (!key.endsWith("fill") || high || dy>5);
                    box(center+x,y+dy,1,1,liquid?0x120f22:0x373645);
                }
                box(center-3,y-3,7,7,0xb9975a);
                if (key.endsWith("reserves") || key.endsWith("file")) box(center-10,y+6,high?20:5,3,0xffc257);
            }
        } else if (p.id().startsWith("oil.")) {
            land(72,20,68,76,true);
            int y = p.unit()==FrontierParam.Unit.HEIGHT ? (high?37:65) : 61;
            box(32,y,80,6,0x353544);
            for (int i=0;i<5;i++) {
                int x=39+i*15;
                if (p==OIL_RADIUS ? high && i>0 && i<4 :
                        !high && p!=OIL_COLUMN && p!=OIL_WELL_SHARE && p.unit()!=FrontierParam.Unit.HEIGHT) continue;
                box(x,y,7,5,0x13101b);
                box(x+1,y+1,4,2,0xd79942);
                if (p==OIL_WELL || (high && (p==OIL_WELL_SHARE || p==OIL_COLUMN))) {
                    box(x+1,y-22,5,22,0x17121c);
                    box(x+2,y-21,1,18,0x806389);
                }
            }
        } else if (p==ORE_UNIFORM || p.id().endsWith(".custom_y")) {
            land(72,20,68,76,true);
            for(int i=0;i<22;i++) {
                int y=p==ORE_UNIFORM ? (high?28+i*17%38:40+i*17%14) : (high?32:53)+i*17%13;
                box(34+i*29%75,y,4,4,0x26dfdb);
            }
        } else if (p==ISLAND_OIL) {
            land(72,24,61,64,true);
            box(46,60,52,7,0x353544);
            if (high) {
                box(65,41,14,25,0x16141f);
                box(57,55,30,10,0x16141f);
                box(69,44,3,14,0x695a82);
            }
        } else if (p==HIDDEN_ROOMS) {
            land(72,23,52,65,true);
            int x=high?53:99;
            box(x,45,38,25,0x363845);
            box(x+3,48,32,19,0x191927);
            box(x+13,56,11,11,0x485267);
            box(x+16,59,5,5,0xff9538);
        } else if (p==BRIDGES || p==VILLAGES || p==LOW_ISLANDS || p==STACKS) {
            boolean low=p==LOW_ISLANDS, stack=p==STACKS;
            land(stack?62:31,low||stack?22:43,31,26,true);
            tree(stack?55:24,low||stack?24:43);
            if ((!low && !stack)||high) land(stack?78:113,low||stack?70:43,31,23,true);
            if (p==VILLAGES) { house(46,43); if(high) house(108,43); }
            if (p==BRIDGES && high) for(int x=49;x<=95;x++){
                int drop=(x-72)*(x-72)/56;
                box(x,42+drop,1,6+drop,0x626371);
                box(x,42+drop,1,3,0x9a9c96);
            }
        } else if (p==MIST || p==COOLING || p==WATERFALLS || p==VOID_POOLS) {
            land(72,29,44,21,true);
            tree(73,29);
            if(p!=WATERFALLS || high) stream(27,p==COOLING,high && (p==MIST || p==COOLING));
            if(p==VOID_POOLS) {
                stream(110,true,false);
                if(high) {
                    box(1,90,62,6,0x366ed1);
                    if (!mixed) box(94,90,42,6,0xee671b);
                }
            }
        } else if (p==RINGS || p==SPLITS) {
            for(int y=75;y>=16;y--) for(int x=10;x<134;x++){
                double r=Math.hypot((x-72)/60.,(y-42)/24.);
                if(r>1 || high && (p==RINGS?r<.45:Math.abs(x-72+(y-42)*.65+3*Math.sin(y*.34))<7)) continue;
                box(x,y,1,15,0x535868);
                box(x,y,1,6,0x93603e);
                box(x,y,1,2,(x/6+y/4)%3==0?0x71a44a:0x699947);
            }
        } else if(p==Y_FLOOR) {
            land(72,20,61,65,true);
            for(int i=-24;i<=24;i++) {
                int bottom=high?76-(int)value*3-i*i/60:92;
                box(72+i,36+i*i/80,1,bottom-36-i*i/80,0x252336);
                box(72+i,bottom-7,1,7,0xec661e);
            }
        } else if(p==Y_SURFACE) {
            land(36,43,33,39,true);
            if(high) land(87,43,42,37,false);
            for(int i=0;i<5;i++) box(42+i*6,39-i*5,78-i*12,6,0xc49550+i*0x050505);
            box(74,31,12,13,0x483633);
        } else if(p==Y_MINES || p==Y_STRONGHOLDS || p==Y_DUNGEONS) {
            if(high) {land(72,26,65,68,true); tree(36,29);}
            if(p==Y_MINES) {
                box(27,42,90,16,0x28212a);
                box(27,58,90,3,0xb09261);
                for(int x=30;x<115;x+=18) {box(x,42,3,16,0x995831);box(x,42,15,3,0xb38148);}
            } else {
                box(45,40,54,23,0x545059);box(49,44,46,15,0x282633);
                if(p==Y_STRONGHOLDS) {
                    box(55,53,34,6,0x318e82);box(59,53,26,3,0x16112c);
                } else {box(56,52,10,7,0xe29d3f);box(78,49,10,10,0x445372);box(81,52,4,4,0xff8424);}
            }
        } else if (p==DUNGEON_COVER || p==DUNGEON_TREES || p==DUNGEON_SOIL) {
            if(p!=DUNGEON_COVER || high) land(72,36,61,53,p!=DUNGEON_SOIL || high);
            if(high && p!=DUNGEON_SOIL) { tree(42,37); tree(90,36); }
            box(49,48,46,22,0x42404b);
            box(53,52,38,14,0x231e2b);
            box(58,59,9,7,0xd69537);
            box(77,55,3,8,0xffbf5b);
        } else if (p==HOLLOWS || p==CAVE_LAKES || p==CAVE_GARDENS || p==NETHER_CAVES) {
            land(72,25,61,67,true);
            if(high || p==CAVE_LAKES || p==CAVE_GARDENS) {
                for(int i=-34;i<=34;i++) box(72+i,37+i*i/80,1,30-i*i/58,0x252336);
                if(high && p==CAVE_LAKES) box(48,59,48,7,0x329ee0);
                if(high && p==CAVE_GARDENS) {
                    for(int i=0;i<7;i++) box(48+i*8,40,3,6+i%3*5,0x699c42);
                    box(49,60,46,6,0x549334);
                    tree(72,60);
                }
            }
        } else if (p.category()==FrontierParam.Category.BEDROCK || p.category()==FrontierParam.Category.ORES
                || p==NETHER_ORE_DISTANCE || p==NETHER_ORE_MAX || p==NETHER_DEBRIS_GROWTH) {
            boolean bed=p.category()==FrontierParam.Category.BEDROCK;
            land(72,22,68,72,true);
            boolean inverse=p==BEDROCK_INTERVAL_MIN || p==BEDROCK_INTERVAL_MAX || p==ORE_MAX_DISTANCE || p==NETHER_ORE_DISTANCE;
            boolean position=p.unit()==FrontierParam.Unit.HEIGHT || p==BEDROCK_POSITION || p==BEDROCK_UNDERSIDE;
            boolean size=p==BEDROCK_CLUSTER || p.id().endsWith(".size");
            int count=position || size?7:high!=inverse?13:p.kind()==FrontierParam.Kind.TOGGLE || p.min()==0?0:3;
            for(int i=0;i<count;i++){
                int x=28+i*29%85, y=position?(high!=(p==BEDROCK_UNDERSIDE)?33:63):33+i*17%32;
                int side=size && high?11:5;
                box(x,y,side,side,bed?0x252530:0x26dfdb);
                box(x+1,y+1,2,2,bed?0x56545a:0xbffffb);
            }
        } else if (nether) {
            boolean small=p==NETHER_ISLAND_SIZE || p==NETHER_START_SIZE || p==NETHER_FAR_SIZE || p==NETHER_SHRINK_DISTANCE;
            int h=p==NETHER_MEAN_HEIGHT?(high?22:60):37;
            land(72,h,small?(high?65:24):40,p==NETHER_THICKNESS?(high?57:10):33,false);
            if (p==NETHER_ENABLED && !high) { box(0,0,W,16,0x753130); box(0,64,W,32,0x753130); }
            if (p==NETHER_HEIGHT_SPREAD || high && (p==NETHER_COVERAGE || p==NETHER_FAR_COVERAGE)) {
                land(13,high?18:37,14,15,false);
                land(130,high?62:37,14,15,false);
            }
            if(high && p==NETHER_CEILING) box(0,0,W,11,0x632626);
            if(high && p==NETHER_FLOOR) box(0,83,W,13,0x513039);
            if(p==NETHER_LAVA_LEVEL || high && p==NETHER_LAVA_OCEAN) box(0,high?64:87,W,32,0xff6611);
        } else if (p==SPAWN_SAFETY) {
            land(72,38,53,41,true);
            int x=high?72:120;
            box(x,22,2,18,0x523c2a);
            box(x,22,12,7,0xf5c342);
        } else if ("distance_size".equals(p.illustration())) {
            boolean wide=high!=(p==SHRINK_SPEED);
            for(int i=0;i<3;i++) land(23+48*i,44,wide?23-i*2:23-i*9,27,true);
            tree(22,44);
        } else {
            land(72,37,43,38,true);
            if(high && p==FRAGMENTS) for(int i=0;i<6;i++) land(i%2==0?14:130,32+i*10,5+i%3,6,false);
            if(high && p==STRUCTURES) house(72,37);
            if(high && p==TREES) for(int x=46;x<105;x+=23) tree(x,38);
            if(high && p==VEGETATION) for(int x=38;x<110;x+=5) box(x,31+x%3,2,7,0x51842c);
            if(high && p==LUSH) for(int i=-34;i<=34;i+=4) box(72+i,63-i*i/50,3,14+i*i%15,0x668e2b);
            if(high && (p==DEPTH_FOG || p==FOG_HEIGHT || p==FOG_SPEED || p==FOG_QUALITY))
                for(int i=0;i<W;i++) box(i,65+(int)(6*Math.sin(i*.1)),1,40,0xdde8fa);
        }
        return pixels;
    }
}
