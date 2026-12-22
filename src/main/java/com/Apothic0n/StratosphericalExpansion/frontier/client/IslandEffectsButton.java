package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Preserve vanilla pressing, focus, narration and hit testing. */
final class IslandEffectsButton extends Button {
    private long lastFrame;
    private double hover;

    IslandEffectsButton(int x,int y,Component title,OnPress press) {
        super(x,y,204,20,FrontierText.pixel(title).withStyle(ChatFormatting.BOLD),press,DEFAULT_NARRATION);
    }

    @Override protected void renderWidget(GuiGraphics g,int mouseX,int mouseY,float partial) {
        long now=Util.getMillis();
        double step=Math.min(1,Math.max(0,now-lastFrame)/150.0);
        lastFrame=now;
        boolean still=Minecraft.getInstance().options.screenEffectScale().get()==0;
        if (still) step=1;
        hover=isHoveredOrFocused()?Math.min(1,hover+step):Math.max(0,hover-step);
        int x=getX(), y=getY();
        var font=Minecraft.getInstance().font;
        IslandButtonArt.draw((u,v,w,h,color)->g.fill(x+u,y+v,x+u+w,y+v+h,color),
                getWidth(),font.width(getMessage()),still?0:Math.floorMod(now,4000)/1000.0,hover);
        int inset=font.width(getMessage())<=getWidth()-100?50:28;
        renderScrollingString(g,font,getMessage(),x+inset,y,getRight()-inset,getBottom(),isHoveredOrFocused()?0xffffff99:0xffffffff);
    }
}
