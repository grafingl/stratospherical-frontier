package com.Apothic0n.StratosphericalExpansion.frontier.client;

/** Pixel artwork in GUI units. The centre stays clear for translated text. */
final class IslandButtonArt {
    @FunctionalInterface interface Canvas {
        void rect(int x,int y,int width,int height,int argb);
    }

    static void draw(Canvas c,int w,int textWidth,double time,double hover) {
        int wood=ControlArt.blend(0x80552f,0xb37b43,hover);
        ControlArt.block(c::rect,0,0,w,20,wood);
        c.rect(2,2,w-4,2,ControlArt.blend(0x80b74a,0xc0ec70,hover));
        for(int x=3;x<w-5;x+=8) c.rect(x,4,3,1,0xff658e38);
        c.rect(2,11,w-4,1,0x54261003);
        for(int x=3;x<w-7;x+=6) c.rect(x,6+(x*7%10),5,1,x%4==1?0x24ffffff:0x30261003);
        if(hover>.05) {
            int edge=ControlArt.blend(0x100d09,0xfff4cd,hover);
            c.rect(0,0,w,1,edge);
            c.rect(0,19,w,1,edge);
            c.rect(0,1,1,18,edge);
            c.rect(w-1,1,1,18,edge);
        }
        if(w>24) {
            ControlArt.block(c::rect,24,4,w-48,13,ControlArt.blend(0x423023,0x57412a,hover));
            ControlArt.block(c::rect,w-20,5,15,12,ControlArt.blend(0x525552,0x6d913e,hover));
        }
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
        if(w<=24) return;
        for(int i=0;i<8;i++) {
            int x=(i%2==0?32+(i*7)%18:w-32-(i*7)%18);
            if (Math.abs(x-w/2)<textWidth/2+4) continue;
            double phase=(time*.5+i*.381966)%1;
            int sy=16-(int)(phase*13);
            double intensity=Math.sin(phase*Math.PI);
            int col=(int)(intensity*225)<<24 | 0xffde80;
            c.rect(x,sy,1,1,col);
            if (i%3==0 && intensity>.88) {
                c.rect(x-1,sy,3,1,col);
                c.rect(x,sy-1,1,3,col);
            }
        }
        int arrow=w-15+(int)Math.round(hover);
        for(int j=-3;j<=3;j++) c.rect(arrow+3-Math.abs(j),10+j,2,1,0xffffed98);
    }
}
