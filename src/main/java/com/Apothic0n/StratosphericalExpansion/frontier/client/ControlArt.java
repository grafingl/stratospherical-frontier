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
        final Spring recoil=new Spring(0), run=new Spring(0), text=new Spring(0);
        long last, hold;
        long impact=-1000;
        private double previous, speed;
        private boolean dragging;
        private boolean warm,wasDown,chosen,initialized;
        final Spring impulse=new Spring(0);

        boolean ready() { return initialized; }
        boolean selected() { return chosen; }
        boolean changedTo(double target) { return previous!=target; }

        void selection(boolean selected) {
            if(initialized && selected!=chosen) impulse.velocity=selected?-70:34;
            chosen=selected;
            initialized=true;
        }

        void release() {
            press.velocity=-26;
            text.velocity=-32;
            impulse.velocity=-42;
        }

        void nudge(double strength) {
            impulse.velocity=Math.clamp(strength,-72,72);
        }
        private String caption;
        private String before;
        private long changed;
        private int direction=1;

        Motion(long now,double position) {
            last=now;
            previous=position;
            this.position=new Spring(position);
        }
        void click(long now) {
            impact=now;
            hold=now+85;
            press.velocity=22;
            text.velocity=25;
        }
        void advance(long now,boolean hot,boolean down,double target,boolean drag) {
            double dt=Math.max(0,now-last)/1000.0;
            last=now;
            if (warm!=hot) impulse.velocity=hot?-39:24;
            if (wasDown && !down) release();
            wasDown=down;
            warm=hot;
            impulse.step(0,dt);
            lift.step(hot?1:0,dt);
            press.step(down || now<hold?1:0,dt);
            double diff=target-previous;
            if(diff!=0) {
                direction=diff>0?1:-1;
                if(drag && (target==0 || target==1)) nudge(-58);
            }
            if(dragging && !drag) {
                // Inertia is limited to the thumb cap. The indicator stays on the exact step.
                recoil.velocity=Math.clamp(speed*50,-120,120);
                if (Math.abs(speed)>.45) impact=now;
                text.velocity=-30;
            }
            if(drag) {
                speed=.5*speed+.5*diff/Math.max(.008,dt);
                position.x=target;
                position.velocity=0;
                recoil.x=recoil.velocity=0;
            } else {
                position.step(target,dt);
                speed=0;
            }
            dragging=drag;
            previous=target;
            recoil.step(0,dt);
            run.step(drag?Math.clamp(speed,-1,1):0,dt);
            text.step(0,dt);
        }
        void caption(String next,long now,boolean still) {
            if(still || caption==null) {
                before=caption=next;
                changed=now-1000;
            } else if(!next.equals(caption)) {
                before=caption;
                caption=next;
                changed=now;
                text.velocity=-22;
            }
        }
        double digitOffset(int index,long now) {
            if(now-changed>=330 || before==null || index>=caption.length()) return 0;
            int right=caption.length()-1-index;
            int old=before.length()-1-right;
            if(old>=0 && before.charAt(old)==caption.charAt(index)) return 0;
            double t=Math.max(0,(now-changed-Math.min(right,4)*10)*.001);
            return direction*3.1*Math.exp(-15*t)*Math.cos(30*t);
        }
        boolean rolling(long now) { return now-changed<330; }
        void snap(long now,boolean hot,boolean down,double target) {
            last=now;
            impact=-1000;
            impulse.x=impulse.velocity=0;
            warm=hot;
            wasDown=down;
            previous=position.x=target;
            press.x=down?1:0;
            lift.x=hot?1:0;
            run.x=recoil.x=text.x=speed=0;
            dragging=false;
            lift.velocity=press.velocity=position.velocity=run.velocity=recoil.velocity=text.velocity=0;
        }
    }

    static int blend(int from,int to,double ratio) {
        double t=Math.min(1,Math.max(0,ratio));
        int r=(int)((from>>16&255)*(1-t)+(to>>16&255)*t);
        int g=(int)((from>>8&255)*(1-t)+(to>>8&255)*t);
        int b=(int)((from&255)*(1-t)+(to&255)*t);
        return 0xff000000|r<<16|g<<8|b;
    }

    // Tiny highlights travel in ballistic arcs within the control's hit area.
    private static void sparks(Paint p,Motion m,int w,int h,int origin,int floor) {
        double age=(m.last-m.impact)*.001;
        if(age<0 || age>.29 || w<32) return;
        for(int i=0;i<4;i++) {
            double vy=i%2==0?67:44;
            int y=floor+(int)Math.round(230*age*age-vy*age);
            int x=origin+(i<2?-1:1)*(4+(int)(age*(i%2==0?36:55)));
            if (y<2 || y>=floor || y>=h-1 || x<2 || x>=w-2) continue;
            if (Math.abs(x-w/2)<20 && y<h-6) continue;
            p.box(x,y,1,1,i%2==0?0xffffed83:0xffe6ffbb);
        }
    }

    // Square bevels, stone flecks, oak planks and an inset experience-bar track.
    static void block(Paint p,int x,int y,int w,int h,int base) {
        p.box(x,y,w,h,0xff0a0909);
        p.box(x+1,y+1,w-2,h-2,base);
        p.box(x+1,y+1,w-2,1,blend(base,0xffffff,.53));
        p.box(x+1,y+2,1,h-4,blend(base,0xffffff,.27));
        p.box(x+2,y+h-3,w-3,2,blend(base,0x080604,.51));
        p.box(x+w-2,y+2,1,h-5,blend(base,0x080604,.35));
    }

    static int draw(Paint p,int w,int h,Kind kind,Motion m,boolean selected,boolean disabled,boolean compact) {
        double hot=disabled?0:Math.clamp(m.lift.x,0,1);
        double value=Math.clamp(m.position.x,0,1);
        if (kind==Kind.SWITCH) value=Math.clamp(1-Math.abs(1-Math.abs(m.position.x)),0,1);
        boolean wood=kind==Kind.TAB || kind==Kind.RESET;
        int base=switch(kind) {
            case ACCEPT -> 0x4c8839;
            case BACK -> 0x89554a;
            case TAB -> selected?0x548139:0x80552f;
            case RESET -> 0x946139;
            case SLIDER -> 0x474642;
            default -> selected?0x548139:0x686966;
        };
        base=disabled?0xff373839:blend(base,0xfffbdd,.17*hot);
        int top=Math.clamp((int)Math.round(1+2.7*m.press.x-.7*hot+m.impulse.x),0,h<16?2:3);
        int bottom=Math.min(h,h-2+top);
        p.box(0,top,w,h-top,0xff090806);
        p.box(1,bottom-1,w-2,h-bottom,blend(base,0x0a0909,.65));
        block(p,0,top,w,bottom-top,base);
        int inside=bottom-top-6;
        for(int i=0;i<w/6;i++) {
            int u=2+i*6, v=top+2+Math.floorMod(i*37+i*i*3,inside);
            int length=Math.min(w-u-2,wood?5:2+i%3);
            p.box(u,v,length,wood?1:2,i%3==0?0x19ffffff:0x1d0b0704);
        }
        if(wood && !selected) {
            p.box(2,top+5,w-4,1,0x44261003);
            if(inside>6) p.box(2,bottom-6,w-4,1,0x44261003);
        }
        if(selected && kind==Kind.TAB) {
            p.box(2,top+2,w-4,2,0xff9edb57);
            for(int x=3;x<w-4;x+=8) p.box(x,top+4,3,1,0xff79ad42);
        }
        if(hot>.05) {
            int line=blend(0x0a0909,0xffffff,hot);
            p.box(0,top,w,1,line);
            p.box(0,bottom-1,w,1,line);
            p.box(0,top,1,bottom-top,line);
            p.box(w-1,top,1,bottom-top,line);
        }
        if(kind==Kind.SWITCH) {
            int track=compact?Math.max(8,w-10):20, sx=compact?(w-track)/2:w-25, sy=compact?bottom-6:(top+bottom)/2-5;
            int knob=compact?6:9;
            p.box(sx,sy,track,compact?4:10,0xff100f0e);
            int k=sx+1+(int)Math.round((track-knob-2)*value);
            p.box(sx+1,sy+1,track-2,compact?2:8,blend(0x782d1d,0x48831f,value));
            if(compact) p.box(k,sy+1,knob,2,0xffffedaa);
            else {
                block(p,k,sy,knob,10,0xffbebbb0);
                p.box(k+3,sy+3,3,3,blend(0xc63921,0x6daa25,value));
            }
        }
        if(kind==Kind.SLIDER) {
            int indicator=(int)Math.round((w-8)*value);
            int cap=Math.clamp(indicator+(int)Math.round(m.recoil.x),0,w-8);
            int offset=(int)Math.round(Math.clamp(m.run.x,-1,1));
            int rail=h-6;
            p.box(2,rail,w-4,5,0xff090908);
            p.box(3,rail+1,w-6,3,0xff24281e);
            p.box(3,rail+1,indicator+1,3,0xff4d9b21);
            p.box(3,rail+1,indicator+1,1,0xffbcff53);
            for(int i=1;i<10;i++) p.box(4+i*(w-8)/10,rail+1,1,3,0x98070504);
            int thumb=rail-3+(int)Math.round(Math.clamp(m.press.x+m.impulse.x,-1,1));
            block(p,cap,thumb,8,8,0xffce8838);
            p.box(cap+3+offset,thumb+2,2,3,0xffffe8a4);
            p.box(indicator+3,h-2,2,1,0xffffffff);
            sparks(p,m,w,h,cap+4,rail);
            return 7+(int)Math.round(m.press.x);
        }
        if (w>70) {
            sparks(p,m,w,h,4,bottom-2);
            sparks(p,m,w,h,w-5,bottom-2);
        }
        return (top+bottom)/2-(kind==Kind.SWITCH && compact?2:0);
    }
}
