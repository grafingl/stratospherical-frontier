package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.ComparisonScene.*;

final class ParamComparison {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("strato","settings/comparison");
    private DynamicTexture texture;
    private FrontierParam cached;
    private boolean cachedMixed;
    private double cachedRight;

    void close() {
        if (texture != null) Minecraft.getInstance().getTextureManager().release(ID);
        texture = null;
        cached = null;
    }

    private void prepare(FrontierParam p, boolean mixed,double right) {
        if (p == cached && cachedMixed == mixed && cachedRight==right) return;
        if (texture == null) {
            texture = new DynamicTexture(W*2,H,false);
            Minecraft.getInstance().getTextureManager().register(ID,texture);
        }
        var image = texture.getPixels();
        for (int side=0;side<2;side++) {
            int[] pixels = new ComparisonScene(p,side==1).draw(mixed,side==0?p.min():right);
            for(int y=0;y<H;y++) for(int x=0;x<W;x++) {
                int rgb=pixels[y*W+x];
                image.setPixelRGBA(side*W+x,y,(rgb&0xff00ff00)|((rgb>>16)&255)|((rgb&255)<<16));
            }
        }
        texture.upload();
        cached=p;
        cachedMixed=mixed;
        cachedRight=right;
    }

    private boolean fog(int x,int y,int w,int h,FrontierParam p,double v,FrontierSettings s) {
        double power=s.get(DEPTH_FOG);
        return DepthFog.example(x,y,w,h,p==DEPTH_FOG?v:power>0?power:100,
                p==FOG_HEIGHT?v:s.get(FOG_HEIGHT),p==FOG_SPEED?v:s.get(FOG_SPEED),
                p==FOG_QUALITY?v:s.get(FOG_QUALITY));
    }

    void render(GuiGraphics g,Font font,int x,int y,int width,int h,FrontierParam p,FrontierSettings s) {
        int w=(width-4)/2;
        boolean clouds=p==DEPTH_FOG || p==FOG_HEIGHT || p==FOG_SPEED || p==FOG_QUALITY;
        boolean mixed=p==VOID_POOLS && s.get(p)>0 && s.get(p)<100;
        double right=(clouds && s.get(p)>p.min() || mixed)?s.get(p):p.max();
        if (p==Y_FLOOR && s.get(p)>0) right=s.get(p);
        if (p.category()==FrontierParam.Category.WATER && p.unit()==FrontierParam.Unit.BLOCKS && s.get(p)>p.min()) right=s.get(p);
        if (p.category()==FrontierParam.Category.FORMS && (p.unit()==FrontierParam.Unit.BLOCKS || p==F_BETA_ARCH || p==F_HOUSES || p==F_ABYSS_Y) && s.get(p)>p.min()) right=s.get(p);
        boolean effect=p==MIST || p==COOLING || p==RINGS || p==SPLITS || p==HOLLOWS || p==BRIDGES
                || p==FRAGMENTS || p==VILLAGES || p==LOW_ISLANDS || p==LUSH || p==STACKS;
        if (clouds) g.flush();
        for (int side=0;side<2;side++) {
            int xx=x+(w+4)*side;
            double v=side==0?p.min():right;
            if (!clouds || !fog(xx,y,w,h,p,v,s)) {
                if (ComparisonScene.usesIllustration(p)) {
                    g.blit(Illustrations.forParam(p,v),xx,y,w,h,0,0,320,180,320,180);
                } else {
                    prepare(p,mixed,right);
                    g.blit(ID,xx,y,w,h,side*W,0,W,H,2*W,H);
                }
            }
            g.renderOutline(xx-1,y-1,w+2,h+2,0xff251d13);
            Component label=effect?Component.translatable(side==0?"strato.compare.off":"strato.compare.on")
                    :ValueFormat.withUnit(p,v);
            label=FrontierText.pixel(label);
            if (font.width(label)>w) label=FrontierText.pixel(Component.literal(ValueFormat.number(p,v)));
            g.drawCenteredString(font,label,xx+w/2,y+h+3,side==0?0xffeadfc9:0xffb6ef74);
        }
    }
}
