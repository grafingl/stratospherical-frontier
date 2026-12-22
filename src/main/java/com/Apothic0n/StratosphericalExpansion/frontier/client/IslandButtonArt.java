package com.Apothic0n.StratosphericalExpansion.frontier.client;

/** Pixel artwork in GUI units. The centre stays clear for translated text. */
final class IslandButtonArt {
    @FunctionalInterface interface Canvas {
        void rect(int x,int y,int width,int height,int argb);
    }

    private static int mix(int a,int b,double t) {
        int r=(int)((a>>16&255)*(1-t)+(b>>16&255)*t);
        int g=(int)((a>>8&255)*(1-t)+(b>>8&255)*t);
        int blue=(int)((a&255)*(1-t)+(b&255)*t);
        return 0xff000000 | r<<16 | g<<8 | blue;
    }

    static void draw(Canvas c,int w,int textWidth,double time,double hover) {
        double wave=.5+.5*Math.sin(time*Math.PI/2);
        int glow=(int)(28+wave*21+hover*46);
        for(int i=3;i>0;i--) {
            int color=(glow/i)<<24 | 0x54ddff;
            c.rect(1-i,-i,w+2*i-2,20+2*i,color);
        }
        c.rect(1,0,w-2,20,0xff061023);
        c.rect(0,1,w,18,0xff061023);
        // A dark band behind the text, turquoise and violet towards the ends.
        for(int i=0;i<50;i++) {
            double u=(i+.5)/50;
            double edge=Math.pow(Math.abs(2*u-1),2);
            int base=mix(0x102651,0x293d7f,hover);
            int tint=mix(0x047983,0x8739ba,u);
            c.rect(2+i*(w-4)/50,2,(i+1)*(w-4)/50-i*(w-4)/50,16,mix(base,tint,edge));
            double distance=Math.abs(u-((time/4)%1)*1.5+.25);
            double shine=Math.max(0,1-distance*9);
            int rim=mix(mix(0x4af9e6,0xc793ff,u),0xffffff,.25*wave+.4*hover+.32*shine);
            int x=2+i*(w-4)/50, width=2+(i+1)*(w-4)/50-x;
            c.rect(x,1,width,1,rim);
            c.rect(x,18,width,1,mix(rim,0x18265e,.34*(1-hover)));
            if (shine>0) c.rect(x,2,width,16,((int)(shine*30)<<24)|0xeaffff);
        }
        c.rect(1,2,1,16,0xff78f8e9);
        c.rect(w-2,2,1,16,0xffd9b7ff);
        c.rect(26,4,1,12,0x7055ebe9);
        c.rect(w-24,4,1,12,0x709a95ff);
        int y=10+(int)Math.round(Math.sin(time*Math.PI/2));
        // A tree above a tapered rock with a thin waterfall.
        c.rect(12,y-5,2,6,0xffb87543);
        c.rect(9,y-6,9,3,0xff16845a);
        c.rect(10,y-7,6,3,0xff67dc61);
        c.rect(10,y-7,4,2,0xffceff77);
        c.rect(6,y,15,2,0xff9eff60);
        c.rect(7,y+2,13,1,0xffb67644);
        c.rect(9,y+3,9,2,0xffa4afce);
        c.rect(12,y+5,4,1,0xff707598);
        c.rect(15,y+3,4,1,0xff57557d);
        c.rect(8,y,2,6,0xff39caff);
        c.rect(8,y+(int)(time*5%4),1,2,0xffceffff);
        for(int i=0;i<8;i++) {
            int x=(i%2==0?32+(i*7)%18:w-32-(i*7)%18);
            if (Math.abs(x-w/2)<textWidth/2+4) continue;
            double phase=(time*.5+i*.381966)%1;
            int sy=16-(int)(phase*13);
            double intensity=Math.sin(phase*Math.PI);
            int col=(int)(intensity*225)<<24 | 0xd7ffff;
            c.rect(x,sy,1,1,col);
            if (i%3==0 && intensity>.88) {
                c.rect(x-1,sy,3,1,col);
                c.rect(x,sy-1,1,3,col);
            }
        }
        int arrow=w-16+(int)Math.round(hover*2);
        for(int j=-3;j<=3;j++) c.rect(arrow+3-Math.abs(j),10+j,3,1,0xffffed98);
    }
}
