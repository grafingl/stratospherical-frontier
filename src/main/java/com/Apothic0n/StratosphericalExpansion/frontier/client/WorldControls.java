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
    private AbstractWidget previousHot,previousFocus;
    private final WeakHashMap<AbstractWidget,String> edits=new WeakHashMap<>();
    private boolean started;
    private final Spring notification=new Spring(0);
    private long notificationTime;

    void end() {
        if (started && (hovered!=previousHot || focused!=previousFocus)) {
            if (hovered!=null || focused!=null && focused!=previousFocus)
                MenuFeedback.play(MenuFeedback.Cue.ENTER,0);
            else MenuFeedback.play(MenuFeedback.Cue.LEAVE,0);
        }
        started=true;
        previousHot=hovered;
        previousFocus=focused;
    }

    void notifyResult(boolean error) {
        notification.x=4;
        notification.velocity=-48;
        notificationTime=Util.getMillis();
        MenuFeedback.play(error?MenuFeedback.Cue.ERROR:MenuFeedback.Cue.RESULT,0);
    }

    int resultShift() {
        notification.step(0,Math.max(0,now-notificationTime)*.001);
        notificationTime=now;
        return still?0:(int)Math.round(notification.x);
    }
    private boolean still;
    private final Spring camera=new Spring(0);

    void begin(int x,int width) {
        long time=Util.getMillis();
        still=LocalEffects.still();
        camera.step(still?0:(double)x/Math.max(1,width)-.5,(time-now)/1000.0);
        now=time;
        hovered=focused=null;
    }

    void press(boolean keyboard) {
        AbstractWidget target=keyboard?focused:hovered;
        if (target==null || !target.active || keyboard && target instanceof EditBox) return;
        if (!keyboard) held=target;
        if (target instanceof PhysicalSlider || target instanceof EditBox)
            MenuFeedback.play(MenuFeedback.Cue.DOWN,0);
        motion.get(target).click(Util.getMillis());
    }
    void release() {
        if (held!=null) {
            motion.get(held).release();
            MenuFeedback.play(MenuFeedback.Cue.UP,MenuFeedback.wood(held)?1:0);
            held=null;
        }
    }

    void keyboardRelease() {
        if (focused!=null && focused.active && !(focused instanceof EditBox)) {
            motion.get(focused).release();
            MenuFeedback.play(MenuFeedback.Cue.UP,MenuFeedback.wood(focused)?1:0);
        }
    }

    boolean paint(AbstractWidget widget,GuiGraphics g,boolean selected) {
        int x=widget.getX(), y=widget.getY(), w=widget.getWidth(), h=widget.getHeight();
        if (w<10 || h<12) return false;
        if (widget instanceof EditBox box) {
            Motion field=motion.computeIfAbsent(widget,k->new Motion(now,0));
            boolean hot=box.isHoveredOrFocused();
            if (box.isHovered()) hovered=box;
            if (box.isFocused()) focused=box;
            String previous=edits.put(widget,box.getValue());
            if (previous!=null && !previous.equals(box.getValue()) && box.isFocused()) {
                field.nudge(-60);
                MenuFeedback.play(MenuFeedback.Cue.TYPE,0);
            }
            if (still) field.snap(now,hot,held==widget,0);
            else field.advance(now,hot,held==widget,0,false);
            int pad=1+(int)Math.round(Math.clamp(-field.impulse.x,0,1));
            g.renderOutline(x-pad,y-pad,w+2*pad,h+2*pad,hot?0xffffea92:0xff77746a);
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
        if (widget.isHovered() && widget.active) hovered=widget;
        if (kind==Kind.SWITCH && state.ready() && selected!=state.selected() && widget.isHoveredOrFocused())
            MenuFeedback.play(MenuFeedback.Cue.TOGGLE,selected?1:0);
        if (kind==Kind.SLIDER && state.changedTo(target) && (widget==held || widget.isFocused()))
            MenuFeedback.play(MenuFeedback.Cue.STEP,target);
        state.selection(selected);
        if (widget.isFocused()) focused=widget;
        boolean down=held==widget;
        boolean disabled=!widget.active && !selected;
        boolean hot=widget.isHoveredOrFocused() && !disabled;
        if (still) state.snap(now,hot,down,target);
        else state.advance(now,hot,down,target,down && kind==Kind.SLIDER);
        var font=Minecraft.getInstance().font;
        var message=FrontierText.pixel(widget.getMessage());
        String caption=message.getString();
        state.caption(caption,now,still);
        int length=font.width(message);
        boolean compact=kind==Kind.SWITCH && (w<34 || length>w-34);
        int center=ControlArt.draw((u,v,a,b,col)->g.fill(x+u,y+v,x+u+a,y+v+b,col),
                w,h,kind,state,selected,disabled,compact);
        int right=x+w-(kind==Kind.SWITCH && !compact?27:3);
        int color=disabled?0xffaaa9a1:hot?0xffffffaa:0xffffffff;
        int available=right-x-3;

        if (length>available || length<=0) {
            AbstractWidget.renderScrollingString(g,font,message,x+3,y+center-5,right,y+center+5,color);
            return true;
        }

        // Draw the current value on every frame. Individual changed glyphs settle
        // independently, with the least significant digit moving first.
        var pose=g.pose();
        pose.pushPose();
        pose.translate(x+3+available/2,y+center+(still?0:Math.round(state.text.x*1.6)),0);
        int left=-length/2;
        if (kind==Kind.SLIDER && !still && state.rolling(now) && !font.isBidirectional() && length==font.width(FrontierText.pixel(net.minecraft.network.chat.Component.literal(caption)))) {
            for(int i=0;i<caption.length();) {
                int cp=caption.codePointAt(i);
                var glyph=FrontierText.pixel(net.minecraft.network.chat.Component.literal(Character.toString(cp)));
                double kick=Character.isDigit(cp)?state.digitOffset(i,now):0;
                pose.pushPose();
                pose.translate(0,Math.round(Math.clamp(kick,-1.7,1.7)),0);
                g.drawString(font,glyph,left,-4,Math.abs(kick)>.4?0xffffff88:color);
                pose.popPose();
                left+=font.width(glyph);
                i+=Character.charCount(cp);
            }
        } else g.drawString(font,message,left,-4,color);
        pose.popPose();
        return true;
    }

    private final Spring title=new Spring(0);
    private Object lastTitle;
    private long titleTime;

    int heading(Object key) {
        title.step(0,Math.max(0,now-titleTime)*.001);
        titleTime=now;
        if (!key.equals(lastTitle)) {
            lastTitle=key;
            title.x=3;
            title.velocity=-18;
        }
        return still?0:(int)Math.round(title.x);
    }

    void background(GuiGraphics g,int width,int height,int header,int footer) {
        g.fillGradient(0,0,width,height,0xff182738,0xff667b79);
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
                g.fill(x-half,y+3*j,x+half,y+3*j+3,0xff332b26);
            }
            g.fill(x-r,y-2,x+r,y+1,0xff60843d);
            g.fill(x-6,y-9,x-4,y-2,0xff332b26);
            g.fill(x-10,y-14,x,y-7,0xff284623);
            g.fill(x+r/2,y,x+r/2+2,height,0x3534d9ea);
        }
        g.fill(0,header,width,height-footer,0x8c100e0b);
        g.fill(0,0,width,header,0xff211c16);
        g.fill(0,height-footer,width,height,0xff271f18);
        for(int i=0;i<width;i+=9) {
            int u=(i*17)%Math.max(1,footer-3);
            g.fill(i,height-footer+u,i+5,height-footer+u+3,0x24ad8660);
            g.fill(i,i%Math.max(1,header-2),i+4,i%Math.max(1,header-2)+2,0x28b79165);
        }
        g.fill(0,height-footer,width,height-footer+1,0xff987955);
    }
}
