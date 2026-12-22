package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Preserve vanilla pressing, focus, narration and hit testing. */
final class IslandEffectsButton extends Button {
    private boolean wasHot;
    private final ControlArt.Spring lift=new ControlArt.Spring(0);
    private long lastFrame;
    private double hover;

    IslandEffectsButton(int x,int y,Component title,OnPress press) {
        super(x,y,204,20,FrontierText.pixel(title).withStyle(ChatFormatting.BOLD),press,DEFAULT_NARRATION);
    }

    @Override protected void renderWidget(GuiGraphics g,int mouseX,int mouseY,float partial) {
        long now=Util.getMillis();
        boolean hot=isHoveredOrFocused();
        if (hot!=wasHot) MenuFeedback.play(hot?MenuFeedback.Cue.ENTER:MenuFeedback.Cue.LEAVE,0);
        wasHot=hot;
        lift.step(hot?1:0,Math.min(.05,Math.max(0,now-lastFrame)/1000.0));
        lastFrame=now;
        boolean still=LocalEffects.still();
        hover=still?(hot?1:0):Math.clamp(lift.x,0,1);
        g.pose().pushPose();
        if (!still) g.pose().translate(0,-Math.round(1.4*lift.x),0);
        int x=getX(), y=getY();
        var font=Minecraft.getInstance().font;
        IslandButtonArt.draw((u,v,w,h,color)->g.fill(x+u,y+v,x+u+w,y+v+h,color),
                getWidth(),font.width(getMessage()),still?0:Math.floorMod(now,4000)/1000.0,hover);
        int inset=font.width(getMessage())<=getWidth()-100?50:28;
        renderScrollingString(g,font,getMessage(),x+inset,y,getRight()-inset,getBottom(),isHoveredOrFocused()?0xffffff99:0xffffffff);
        g.pose().popPose();
    }
}
