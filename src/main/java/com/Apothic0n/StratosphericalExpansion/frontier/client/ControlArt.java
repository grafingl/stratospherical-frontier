package com.Apothic0n.StratosphericalExpansion.frontier.client;

/** Pixel-space controls. The spring affects only the drawing, never the stored value. */
final class ControlArt {
    enum Kind { KEY, TAB, SWITCH, SLIDER, ACCEPT, BACK, RESET }
    interface Paint {
        void box(int x,int y,int w,int h,int color);
    }
    static final class Spring {
        double x,velocity;
        Spring(double start) { x=start; }
        void step(double target,double seconds) {
            // Exact underdamped oscillator. Stable even on a slow client.
            double dt=Math.max(0,seconds), a=16, b=24;
            double offset=x-target, c=(velocity+a*offset)/b;
            double decay=Math.exp(-a*dt), cos=Math.cos(b*dt), sin=Math.sin(b*dt);
            x=target+decay*(offset*cos+c*sin);
            velocity=decay*(velocity*cos-(a*c+b*offset)*sin);
        }
    }

    static final class Motion {
        final Spring lift=new Spring(0), press=new Spring(0), position;
        long last, hold;
        Motion(long now,double position) {
            last=now;
            this.position=new Spring(position);
        }
        void click(long now) {
            hold=now+85;
            press.velocity=22;
        }
        void advance(long now,boolean hot,boolean down,double target,boolean drag) {
            double dt=Math.max(0,now-last)/1000.0;
            last=now;
            lift.step(hot?1:0,dt);
            press.step(down || now<hold?1:0,dt);
            if (drag) {
                position.x=target;
                position.velocity=0;
            } else position.step(target,dt);
        }
    }

    static int blend(int from,int to,double ratio) {
        double t=Math.min(1,Math.max(0,ratio));
        int r=(int)((from>>16&255)*(1-t)+(to>>16&255)*t);
        int g=(int)((from>>8&255)*(1-t)+(to>>8&255)*t);
        int b=(int)((from&255)*(1-t)+(to&255)*t);
        return 0xff000000|r<<16|g<<8|b;
    }

    static int draw(Paint p,int w,int h,Kind kind,Motion m,boolean selected,boolean disabled,boolean compact) {
        int accent=switch(kind) {
            case ACCEPT -> 0x68f7ae;
            case BACK -> 0xff99ad;
            case RESET -> 0xffca72;
            case TAB -> 0x79eaff;
            case SWITCH -> selected?0x64ffca:0xb4a2ef;
            default -> selected?0xffca6e:0x7adfff;
        };
        if (disabled) accent=0x78839e;
        double hot=disabled?0:m.lift.x;
        double value=Math.clamp(m.position.x,0,1);
        int rise=(int)Math.round(2*m.press.x-1.3*hot);
        int top=Math.clamp(1+rise,0,3);
        int bottom=h-3+Math.min(2,rise);
        if(h<=16) bottom=h-2+Math.min(1,rise);
        int rim=blend(0x415575,accent,selected?.96:.2+.76*hot);
        int base=blend(0x1c2948,accent,(selected?.26:.045)+.13*hot);
        if (kind==Kind.ACCEPT) base=blend(0x124b4a,accent,.11+.12*hot);
        if (kind==Kind.BACK) base=blend(0x3c2841,accent,.07+.12*hot);
        if (disabled) base=0xff1a2031;
        p.box(1,top,w-2,h-top,0xff060d20);
        p.box(0,top+1,w,h-top-2,0xff060d20);
        p.box(2,bottom,w-4,h-bottom-1,blend(base,0x000819,.5));
        p.box(1,top,w-2,bottom-top,rim);
        p.box(2,top+1,w-4,bottom-top-2,base);
        p.box(2,top+1,w-4,1,blend(base,0xffffff,.16+.1*hot));
        p.box(2,top+2,w-4,Math.max(1,(bottom-top-4)/2),0x0dffffff);
        p.box(2,bottom-2,w-4,1,0x50031126);
        if(kind==Kind.TAB || selected && kind==Kind.KEY || kind==Kind.ACCEPT) {
            int length=(int)((w-6)*(selected || kind==Kind.ACCEPT?1:.15+.67*hot));
            p.box((w-length)/2,bottom-1,length,1,blend(base,accent,selected?.98:.52+.42*hot));
        }
        if(kind==Kind.SWITCH) {
            int track=compact?w-10:18, sx=compact?5:w-23, sy=compact?bottom-4:(top+bottom)/2-4;
            int knob=compact?6:8;
            p.box(sx,sy,track,compact?3:9,0xff081127);
            int k=sx+1+(int)Math.round((track-knob-2)*value);
            p.box(k,sy+1,knob,compact?2:6,blend(0x988ed4,0x4bf0c4,value));
            p.box(k,sy+1,knob,1,0xffd5fff9);
            if(!compact) p.box(k+3,sy+2,2,4,0x85083345);
        }
        if(kind==Kind.SLIDER) {
            int handle=(int)Math.round((w-8)*value);
            p.box(3,top+2,Math.max(0,handle+1),bottom-top-4,0x5023a8b7);
            p.box(3,bottom-5,w-6,3,0xff0a122d);
            p.box(3,bottom-5,handle+1,2,0xff3bd7dd);
            for (int i=1;i<8;i++) p.box(4+i*(w-8)/8,bottom-5,1,2,0x95233655);
            p.box(handle,bottom-7,8,7,0xff09203a);
            p.box(handle+1,bottom-7,6,6,blend(0xffc568,0xfff2af,hot));
            p.box(handle+1,bottom-7,6,1,0xfffffcdc);
            p.box(handle+3,bottom-5,2,3,0xff956440);
        }
        return (top+bottom)/2-(kind==Kind.SLIDER?2:kind==Kind.SWITCH && compact?1:0);
    }
}
