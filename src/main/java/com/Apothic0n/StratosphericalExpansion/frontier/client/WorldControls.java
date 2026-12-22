package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import java.util.WeakHashMap;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.ControlArt.*;

final class WorldControls {
    private final WeakHashMap<AbstractWidget,Motion> motion=new WeakHashMap<>();
    private AbstractWidget held,hovered,focused;
    private long now;
    private boolean still;
    private final Spring camera=new Spring(0);

    void begin(int x,int width) {
        long time=Util.getMillis();
        still=Minecraft.getInstance().options.screenEffectScale().get()==0;
        camera.step(still?0:(double)x/Math.max(1,width)-.5,(time-now)/1000.0);
        now=time;
        hovered=focused=null;
    }

    void press(boolean keyboard) {
        AbstractWidget target=keyboard?focused:hovered;
        if (target==null || !target.active) return;
        if (!keyboard) held=target;
        motion.get(target).click(Util.getMillis());
    }
    void release() { held=null; }

    boolean paint(AbstractWidget widget,GuiGraphics g,boolean selected) {
        int x=widget.getX(), y=widget.getY(), w=widget.getWidth(), h=widget.getHeight();
        if (w<10 || h<12) return false;
        if (widget instanceof EditBox) {
            g.renderOutline(x-1,y-1,w+2,h+2,widget.isFocused()?0xff75ffdc:0xff435680);
            return false;
        }
        Kind kind;
        double target=0;
        if (widget instanceof TabButton tab) {
            kind=Kind.TAB;
            selected=tab.isSelected();
        } else if (widget instanceof PhysicalSlider slider) {
            kind=Kind.SLIDER;
            target=slider.fraction();
        } else if (widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof Boolean on) {
            kind=Kind.SWITCH;
            selected=on;
            target=on?1:0;
        } else if (widget instanceof AbstractButton) {
            String key=widget.getMessage().getContents() instanceof TranslatableContents t?t.getKey():"";
            kind=switch(key) {
                case "gui.done" -> Kind.ACCEPT;
                case "gui.cancel","strato.button.delete_preset" -> Kind.BACK;
                case "strato.button.reset_all" -> Kind.RESET;
                default -> w<=20?Kind.RESET:Kind.KEY;
            };
        } else return false;
        Motion state=motion.get(widget);
        if (state==null) {
            state=new Motion(now,target);
            motion.put(widget,state);
        }
        if (widget.isHovered()) hovered=widget;
        if (widget.isFocused()) focused=widget;
        boolean down=held==widget;
        boolean disabled=!widget.active && !selected;
        boolean hot=widget.isHoveredOrFocused() && !disabled;
        if (still) {
            state.position.x=target;
            state.lift.x=hot?1:0;
            state.press.x=down?1:0;
            state.last=now;
        } else state.advance(now,hot,down,target,down && kind==Kind.SLIDER);
        var font=Minecraft.getInstance().font;
        boolean compact=kind==Kind.SWITCH && font.width(widget.getMessage())>w-31;
        int center=ControlArt.draw((u,v,a,b,col)->g.fill(x+u,y+v,x+u+a,y+v+b,col),
                w,h,kind,state,selected,disabled,compact);
        int right=x+w-(kind==Kind.SWITCH && !compact?26:3);
        int color=disabled?0xff94a0bc:kind==Kind.RESET?0xffffda8b:0xfff3fcff;
        AbstractWidget.renderScrollingString(g,font,widget.getMessage(),x+3,y+center-5,right,y+center+5,color);
        return true;
    }

    void background(GuiGraphics g,int width,int height,int header,int footer) {
        g.fillGradient(0,0,width,height,0xff081126,0xff343569);
        double t=still?0:(now%240000)/1000.0;
        for(int i=0;i<80;i++) {
            int x=Math.floorMod(i*197+(int)(camera.x*(i%13)),width);
            int y=Math.floorMod(i*i*37+i*59,height);
            int alpha=(int)(70+45*Math.sin(t*Math.PI/2+i));
            g.fill(x,y,x+1,y+1,alpha<<24|0xc6f3ff);
        }
        for(int i=0;i<6;i++) {
            int x=(int)(width*(.03+.19*i)+camera.x*(7+i*3));
            int y=(int)(height*(.45+.075*(i*7%5))+3*Math.sin(t*Math.PI/4+i));
            int r=18+i*4;
            for(int j=0;j<10;j++) {
                int half=r*(10-j)/10;
                g.fill(x-half,y+3*j,x+half,y+3*j+3,0xff151f43);
            }
            g.fill(x-r,y-2,x+r,y+1,0xff285269);
            g.fill(x-6,y-9,x-4,y-2,0xff151f43);
            g.fill(x-10,y-14,x,y-7,0xff244357);
            g.fill(x+r/2,y,x+r/2+2,height,0x3534d9ea);
        }
        g.fill(0,header,width,height-footer,0x66060d22);
        g.fill(0,0,width,header,0xee0b1429);
        g.fill(0,height-footer,width,height,0xef0c152c);
        g.fill(0,height-footer,width,height-footer+1,0xff416481);
    }
}
