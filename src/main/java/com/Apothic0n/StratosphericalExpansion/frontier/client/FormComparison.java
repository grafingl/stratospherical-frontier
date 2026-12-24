package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.ComparisonScene.*;
import static java.lang.Math.*;

/** Fixed camera, one changed control per pair. Chance sliders compare absent and present. */
final class FormComparison {
    private final int[] pixels;
    private static final int ROCK=0x5c5760,SOIL=0x835338,GRASS=0x86bd44,WOOD=0x874624,
            WATER=0x339ce5,LAVA=0xff7225,ICE=0x94dafa;
    FormComparison(int[] pixels){this.pixels=pixels;}
    private void box(int x,int y,int w,int h,int color) {
        for(int j=max(0,y);j<min(H,y+h);j++) for(int i=max(0,x);i<min(W,x+w);i++)
            pixels[j*W+i]=0xff000000|color;
    }
    private void rock(int x,int y,int r,int depth,int cap) {
        for(int i=-r;i<=r;i++){
            int length=(int)(depth*(1-pow(abs(i)/(double)r,1.3)))+3;
            int shade=floorMod(i/3,5)*0x070707;
            box(x+i,y,1,length,ROCK+shade);
            box(x+i,y,1,length/2,0x726f76+shade);
            box(x+i,y,1,6,cap==GRASS?SOIL:cap);
            box(x+i,y-1,1,3,cap);
        }
    }
    private void ruins(int y) {
        for(int a:new int[]{43,75}) {
            box(a,y-20,6,20,0x3e454b);box(a+17,y-20,6,20,0x52646c);
            box(a+3,y-24,17,5,0x647379);box(a+5,y-20,3,5,0x435655);
            box(a+8,y-25,7,3,0x86ac99);
        }
    }
    private void house(int x,int y){
        for(int dx:new int[]{-6,5})box(x+dx,y,2,18,0x643a26);
        box(x-8,y-11,16,12,0xcf9455);box(x-5,y-8,4,4,0xffe684);
        box(x+2,y-7,4,8,WOOD);
        for(int i=0;i<5;i++)box(x-10+i*2,y-12-i*2,20-i*4,2,0x602f21+0x090604*i);
    }
    void draw(FrontierParam p,boolean high,double value) {
        int n=(int)value;
        if(p==F_PANORAMA || p==F_BETA || p==F_BETA_RADIUS || p==F_BETA_RELIEF || p==F_BETA_ARCH || p==F_BETA_LAKE || p==F_BETA_TREES){
            if(!high && (p==F_PANORAMA || p==F_BETA)){rock(72,40,52,36,GRASS);return;}
            int width=p==F_BETA_RADIUS?22+n/4:60;
            int rise=p==F_BETA_RELIEF?n/2:24;
            boolean lake=p!=F_BETA_LAKE || high;
            for(int i=-width;i<=width;i++){
                double v=i/(double)width;
                int top=48-(int)(rise*(.5+.45*cos(8*v))*(.9+.1*sin(i*.31)));
                if(abs(v)<.39)top=lake?54:44;
                int bottom=53+(int)(32*(1-v*v));
                box(72+i,top,1,bottom-top,0x64636a+(i&3)*0x040404);
                box(72+i,top,1,6,SOIL);
                box(72+i,top,1,2,abs(v)>.38 && abs(v)<.44?0xeed999:GRASS);
                if(top==54)box(72+i,44,1,10,0x305bc4);
                if(p==F_BETA_ARCH && high && i>18 && i<41)box(72+i,37,1,2+n/12,0x30303a);
            }
            if(p==F_PANORAMA){box(64,43,11,4,GRASS);box(84,42,6,3,GRASS);box(68,35,3,9,WOOD);box(63,29,13,9,0x40752a);}
            if(p!=F_BETA_TREES || high)for(int i:new int[]{-52,-44,-34,41,49}){
                if(abs(i)>=width)continue;
                int y=48-(int)(rise*(.5+.45*cos(8*i/(double)width))*(.9+.1*sin(i*.31)));
                box(71+i,y-9,3,9,WOOD);box(66+i,y-15,12,10,0x39712c);
            }
            return;
        }
        boolean type=p==F_INVERTED || p==F_MAZE || p==F_VOLCANO || p==F_CRYSTAL || p==F_TWINS || p==F_SPIRE || p==F_ENABLED;
        if(!high && type){rock(72,40,52,36,GRASS);return;}
        if(p==F_FREQUENCY) {
            for(int i=0;i<5;i++){
                int x=18+27*i,y=26+i%2*34;
                rock(x,y,16,15,high?0xac88d7:GRASS);
                if(high)box(x-3,y-14,6,14,0x845add);
            }
        } else if(p==F_INVERTED || p==F_TREES || p==F_FUNGI || p==F_VINES) {
            for(int i=-55;i<=55;i++){
                int h=(int)(32*pow(1-abs(i)/55.,1.4));
                box(72+i,42-h,1,h+3,0x665967+floorMod(i/3,4)*0x090909);
            }
            box(16,44,112,4,GRASS);
            for(int i=23;i<126;i+=12) {
                if(high || p!=F_VINES)box(i,48,1,11+i%17,0x3b8138);
                if((high && p==F_FUNGI) || p==F_INVERTED && i%5==0) {
                    box(i-2,48,4,13,0xecc890);box(i-6,60,12,5,0xd64631);box(i-1,62,2,2,0xffffff);
                } else if((high && p==F_TREES) || p==F_INVERTED) {
                    box(i,48,3,16,WOOD);box(i-6,61,14,10,0x35702f);box(i-4,69,10,5,0x619c38);
                }
            }
        } else if(p==F_MAZE || p==F_PASSAGE || p==F_SPACING || p==F_MINES) {
            rock(72,28,61,59,GRASS);
            int step=p==F_SPACING?n:21, width=p==F_PASSAGE?n:6;
            for(int x=24;x<116;x+=step) {
                int y=43+(x/step%2)*14;
                box(x,37,width,27,0x222029);box(x,y,min(step+width,119-x),width,0x222029);
            }
            if(p==F_MINES && high){
                box(12,40,120,14,0x201b1a);
                for(int x=16;x<129;x+=14){ box(x,40,3,14,WOOD);box(x,40,14,2,0xa26b39);box(x+4,42,2,3,0xffbd4a); }
                box(11,53,122,2,0xc0ad8e);
            }
        } else if(p==F_VOLCANO || p==F_CONE || p==F_CRATER || p==F_STREAMS || p==F_SMOKE) {
            int height=p==F_CONE?n/2:30,r=p==F_CRATER?n:14;
            rock(72,63,59,25,0x443938);
            for(int i=-58;i<=58;i++) {
                int t=63-height+height*max(0,abs(i)-r)/(58-r);
                box(72+i,t,1,65-t,0x39343b+floorMod(i/4,4)*0x0b0908);
                if(abs(i)<r || i>=r && (p!=F_STREAMS || high))box(72+i,t,1,4,LAVA);
            }
            if(p!=F_SMOKE || high)for(int i=0;i<5;i++)box(68+i*3,56-height-i*5,7+i,5,0x706776+0x090909*i);
        } else if(p==F_CRYSTAL || p==F_SHARDS || p==F_SHARD_HEIGHT || p==F_ENABLED) {
            rock(72,57,58,27,0xe6dcec);
            if(high || p!=F_SHARDS)for(int x=24;x<125;x+=13) {
                int h=max(5,(p==F_SHARD_HEIGHT?n:40)*(7+x*13%9)/15);
                for(int j=0;j<h;j++){
                    int r=min(6,h-j);
                    int drift=(x%3-1)*j/6;
                    box(x+drift-r,56-j,r*2,1,0x8752cd);box(x+drift,56-j,r,1,0xd6acff);
                }
            }
        } else if(p==F_TWINS || p==F_GAP || p==F_ROPE || p==F_CABLE || p==F_BROKEN) {
            int gap=p==F_GAP?n:54;
            for(int sign:new int[]{-1,1})rock(72+sign*(18+gap/2),45,19,33,GRASS);
            boolean rail=p==F_CABLE;
            if(rail && !high || p==F_ROPE && !high) return;
            int half=gap/2+6;
            for(int i=-half;i<=half;i++){
                int y=(rail?19:42)+(int)(7*(1-i*i/(double)(half*half)));
                if(abs(i)==half)box(71+i,y-7,3,50-y,WOOD);
                box(72+i,rail?y:y-6,1,1,0x443639);
                if(!rail && !(p==F_BROKEN && high && abs(i)<half-6))box(72+i,y,1,3,WOOD);
                if(!rail && i%5==0) box(72+i,y-6,1,6,0x493333);
            }
            if(rail){box(71,26,2,4,ROCK);box(64,29,16,12,WOOD);box(66,31,12,6,0xabc8e2);}
        } else if(p==F_SPIRE || p==F_SPIRE_WIDTH || p==F_SPIRE_HEIGHT) {
            int r=p==F_SPIRE_WIDTH?n/2:13,h=p==F_SPIRE_HEIGHT?n*2/5:73;
            for(int i=-r;i<=r;i++)box(72+i,10+abs(i)/2,1,h-abs(i)*h/(2*r),ROCK+floorMod(i,4)*0x101010);
            box(72-r,10,2*r,3,GRASS);
        } else if(p==F_ABYSS || p==F_ABYSS_SIZE || p==F_ABYSS_Y || p==F_RUINS || p==F_VEINS) {
            for(int i=0;i<H;i++)box(0,i,W,1,0x526987-i/3*0x010101);
            if(!high && p==F_ABYSS)return;
            int y=p==F_ABYSS_Y?28-n:52;
            rock(72,y,p==F_ABYSS_SIZE?n/2:52,30,0x2d3e48);
            if(p!=F_RUINS || high)ruins(y);
            if(p==F_VEINS && high)for(int i=0;i<38;i++)box(42+i*13%60,y+5+i*19%14,3,2,i%2==0?0xffba39:0x41ecf7);
        } else if(p==F_STILT || p==F_HOUSES) {
            rock(72,59,69,23,0xe5cc8a);box(7,51,130,13,WATER);
            if(p==F_STILT && !high)return;
            int count=p==F_HOUSES?n:5;
            box(71-count*9,45,count*18,3,WOOD);
            for(int i=0;i<count;i++)house(72+(2*i-count+1)*9,44);
        } else if(p==F_ICE) {
            rock(72,35,55,50,ICE);box(27,30,90,35,0x91d9ff);
            box(39,36,66,29,0x397daa);if(high)ruins(65);
        } else if(p==F_DAM) {
            rock(70,49,60,26,GRASS);box(22,39,95,13,WATER);
            if(high){box(106,33,14,21,ROCK);box(110,31,6,6,0x81787b);}
            else box(114,39,8,57,WATER);
        } else if(p==F_GROTTO) {
            rock(52,30,49,52,GRASS);
            box(60,26,50,5,WATER);
            if(high){box(48,40,51,16,0x292533);box(49,50,5,6,0xffb956);box(48,56,48,3,GRASS);}
            box(94,26,12,70,WATER);box(95,26,3,70,0x79ddef);
        } else rock(72,42,n*2/5,35,GRASS);
    }
}
