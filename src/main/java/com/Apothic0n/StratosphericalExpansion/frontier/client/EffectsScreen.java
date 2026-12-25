package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.EnumMap;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

public final class EffectsScreen extends Screen {
    private final Screen parent;
    private final ParamComparison comparison = new ParamComparison();
    private final EnumMap<LocalEffects, CycleButton<Boolean>> controls = new EnumMap<>(LocalEffects.class);
    private CycleButton<LocalEffects.Quality> qualityButton;
    private CycleButton<Integer> radiusButton;
    private LocalEffects selected = LocalEffects.FOG;
    private FrontierSettings example;
    private int left, top, buttonWidth, panelX, panelWidth;
    private boolean failed,painting;
    private final WorldControls skin=new WorldControls();

    public boolean paintControl(AbstractWidget widget,GuiGraphics g) {
        return painting && skin.paint(widget,g,false);
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0) skin.press(false);
        return super.mouseClicked(x,y,button);
    }

    @Override public boolean keyReleased(int key,int scanCode,int modifiers) {
        if (key==257 || key==335 || key==32) skin.keyboardRelease();
        return super.keyReleased(key,scanCode,modifiers);
    }

    @Override public boolean mouseReleased(double x,double y,int button) {
        if(button==0) skin.release();
        return super.mouseReleased(x,y,button);
    }

    @Override public boolean keyPressed(int key,int scanCode,int modifiers) {
        if(key==257 || key==335 || key==32) skin.press(true);
        return super.keyPressed(key,scanCode,modifiers);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {
        super.renderBackground(g,mx,my,partial);
        int right=panelX+panelWidth;
        ControlArt.block((x,y,w,h,color)->g.fill(x,y,x+w,y+h,color),
                left-6,top-41,right-left+12,225,0xff76604a);
        g.fill(left-4,top-39,right+4,top+180,0xff241e18);
        g.fillGradient(left-3,top-38,right+3,top-7,0xff875c34,0xff53351e);
        g.fill(left-3,top-38,right+3,top-36,0xff87b852);
        g.fill(left-3,top-7,right+3,top-6,0xff100c09);
        g.fill(panelX-3,top-1,right+3,top+146,0xff0f0f0e);
        g.renderOutline(panelX-4,top-2,panelWidth+8,149,0xff6c6051);
    }

    static void addButton(ScreenEvent.Init.Post event) {
        Screen parent=event.getScreen();
        boolean title=parent instanceof net.minecraft.client.gui.screens.TitleScreen;
        if (!title && !(parent instanceof PauseScreen pause && pause.showsPauseMenu())) return;
        var widgets=new java.util.ArrayList<IslandButtonSlot.Bounds>();
        for (var listener:event.getListenersList()) {
            if (listener instanceof IslandEffectsButton) return;
            if (listener instanceof AbstractWidget button && button.visible)
                widgets.add(new IslandButtonSlot.Bounds(button.getX(),button.getY(),button.getRight(),button.getBottom()));
        }
        var slot=IslandButtonSlot.find(parent.width,parent.height,title,widgets);
        if (slot!=null) event.addListener(new IslandEffectsButton(slot,text("title"), b ->
                net.minecraft.client.Minecraft.getInstance().setScreen(new EffectsScreen(parent))));
    }

    private static Component text(String key) { return FrontierText.pixel(Component.translatable("strato.effects."+key)); }

    private EffectsScreen(Screen parent) {
        super(text("title"));
        MenuFeedback.play(MenuFeedback.Cue.OPEN,0);
        this.parent=parent;
    }

    @Override protected void init() {
        int total=Math.min(540,width-16);
        left=(width-total)/2;
        top=(height-142)/2;
        buttonWidth=Math.min(190,total/2);
        panelX=left+buttonWidth+10;
        panelWidth=total-buttonWidth-10;
        controls.clear();
        var mode=ScannerMode.current();
        example=FrontierSettings.of(java.util.Map.of(
                DEPTH_FOG.id(),mode.fog()>0?(double)mode.fog():100.0,
                FOG_HEIGHT.id(),(double)mode.height(),FOG_SPEED.id(),(double)(mode.motion()&1023),
                FOG_QUALITY.id(),(double)LocalEffects.quality().fogSteps(mode.motion()>>10)));
        for (var effect : LocalEffects.values()) {
            boolean preference=effect==LocalEffects.SOUNDS || effect==LocalEffects.SPRINGS;
            int slot=(total-8)/3;
            int x=preference?left+(effect==LocalEffects.SOUNDS?0:slot+4):left;
            int y=preference?top+156:top+21*effect.ordinal();
            var control=CycleButton.onOffBuilder(effect.visible()).create(x,y,preference?slot:buttonWidth,20,
                    text(effect.key()),(button,value)-> {
                        selected=effect;
                        failed=!effect.setVisible(value);
                    });
            controls.put(effect,addRenderableWidget(control));
        }
        qualityButton=addRenderableWidget(CycleButton.<LocalEffects.Quality>builder(q -> text(q.key()))
                .withValues(LocalEffects.Quality.values()).withInitialValue(LocalEffects.quality())
                .create(left,top+105,buttonWidth,20,text("quality"),
                        (button,value)->{
                            failed=!LocalEffects.setQuality(value);
                            example=example.with(FOG_QUALITY,value.fogSteps(mode.motion()>>10));
                        }));
        radiusButton=addRenderableWidget(CycleButton.<Integer>builder(r -> r==0
                ? text("radius.off") : Component.literal(r.toString()))
                .withValues(LocalEffects.RADII).withInitialValue(LocalEffects.radius())
                .create(left,top+126,buttonWidth,20,text("radius"),
                        (button,value)->failed=!LocalEffects.setRadius(value)));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,b -> onClose())
                .bounds(left+2*((total-8)/3+4),top+156,total-2*((total-8)/3+4),20).build());
    }

    @Override public void onClose() { MenuFeedback.play(MenuFeedback.Cue.CLOSE,0); minecraft.setScreen(parent); }
    @Override public void removed() { comparison.close(); }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        skin.begin(mouseX,width);
        painting=true;
        try {
            super.render(g,mouseX,mouseY,partial);
        } finally {
            painting=false;
            skin.end();
        }
        for (var entry : controls.entrySet()) {
            if (entry.getValue().isFocused()) selected=entry.getKey();
        }
        for (var entry : controls.entrySet()) if (entry.getValue().isHovered()) selected=entry.getKey();
        g.drawCenteredString(font,title.copy().withStyle(net.minecraft.ChatFormatting.BOLD),width/2,top-33,0xffffeeaa);
        g.drawCenteredString(font,text(failed?"failed":"local"),width/2,top-19,failed?0xffff7777:0xfff0e5cf);
        boolean hovering=false;
        for(var control:controls.values()) if(control.isHovered()) hovering=true;
        if(radiusButton.isHovered() || radiusButton.isFocused() && !hovering && !qualityButton.isHovered()) {
            g.renderOutline(left-1,top+125,buttonWidth+2,22,0xffe6c46c);
            radiusPreview(g);
            return;
        }
        if(qualityButton.isHovered() || qualityButton.isFocused() && !hovering) {
            g.renderOutline(left-1,top+104,buttonWidth+2,22,0xffe6c46c);
            qualityPreview(g);
            return;
        }
        var choice=controls.get(selected);
        g.renderOutline(choice.getX()-1,choice.getY()-1,choice.getWidth()+2,22,0xffe6c46c);
        int h=Math.min(68,panelWidth/3), y=top+3;
        if (selected==LocalEffects.FOG || selected==LocalEffects.SKY) {
            comparison.render(g,font,panelX,y,panelWidth,h,
                    selected==LocalEffects.FOG?DEPTH_FOG:CLEAR_SKY,example);
        } else {
            int w=(panelWidth-4)/2;
            for (int i=0;i<2;i++) {
                int x=panelX+i*(w+4);
                if(selected==LocalEffects.SOUNDS || selected==LocalEffects.SPRINGS)
                    sample(g,x,y,w,h,i==1);
                else particles(g,x,y,w,h,i==1,selected,LocalEffects.quality().particles);
                g.drawCenteredString(font,FrontierText.pixel(Component.translatable(i==0?"strato.compare.off":"strato.compare.on")),
                        x+w/2,y+h+3,i==0?0xffeadfc9:0xffb6ef74);
            }
        }
        String info=selected.key()+".desc";
        if (!ScannerMode.enabled() || selected==LocalEffects.FOG && ScannerMode.current().fog()==0
                || selected==LocalEffects.SKY && !ScannerMode.clearSky()) info="inactive";
        if (selected==LocalEffects.FOG && !DepthFog.available()) info="unavailable";
        if(selected==LocalEffects.SOUNDS || selected==LocalEffects.SPRINGS) info=selected.key()+".desc";
        int descY=y+h+17+skin.heading(selected);
        for (var line:font.split(text(info),panelWidth)) {
            g.drawString(font,line,panelX,descY,0xffefe6ce);
            descY+=font.lineHeight;
        }
    }

    private void radiusPreview(GuiGraphics g) {
        int w=(panelWidth-4)/2,y=top+4;
        int radius=LocalEffects.radius()==0?12:LocalEffects.radius();
        g.flush();
        for(int i=0;i<2;i++) {
            int x=panelX+i*(w+4);
            DepthFog.preview(x,y,w,62,100,8,LocalEffects.still()?0:100,
                    LocalEffects.quality().fogSteps(24),i==0?0:radius);
        }
        g.drawCenteredString(font,text("radius.off"),panelX+w/2,y+65,0xffeadfc9);
        g.drawCenteredString(font,Component.translatable("strato.effects.radius.blocks",radius),
                panelX+w+4+w/2,y+65,0xffb6ef74);
        int row=y+80;
        for(var line:font.split(text(DepthFog.available()?"radius.desc":"unavailable"),panelWidth)) {
            g.drawString(font,line,panelX,row,0xffefe6ce);
            row+=font.lineHeight;
        }
    }

    private void qualityPreview(GuiGraphics g) {
        int w=(panelWidth-4)/2, y=top+4;
        var q=LocalEffects.quality();
        int cap=ScannerMode.enabled()?ScannerMode.current().motion()>>10:24;
        int steps=q.fogSteps(cap);
        g.fillGradient(panelX,y,panelX+w,y+66,0xff557fb4,0xffaccbee);
        g.flush();
        DepthFog.example(panelX,y,w,66,100,8,100,steps);
        particles(g,panelX+w+4,y,w,66,true,LocalEffects.SPLASH,q.particles);
        g.drawCenteredString(font,text("fog"),panelX+w/2,y+70,0xffeadfc9);
        g.drawCenteredString(font,text("splash"),panelX+w+4+w/2,y+70,0xffeadfc9);
        int row=y+85;
        var label=Component.translatable("strato.effects.quality.desc",steps,q.range,q.particles);
        for(var line:font.split(FrontierText.pixel(label),panelWidth)) {
            g.drawString(font,line,panelX,row,0xffefe6ce);
            row+=font.lineHeight;
        }
    }

    private void sample(GuiGraphics g,int x,int y,int w,int h,boolean enabled) {
        g.fill(x,y,x+w,y+h,0xff302a22);
        int middle=y+h/2;
        long phase=LocalEffects.still()?130:Util.getMillis()%1400;
        if (selected==LocalEffects.SOUNDS) {
            for(int j=-5;j<=5;j++) {
                int amp=enabled?2+(int)((h/3-2)*Math.abs(Math.sin(phase*Math.PI/350+j*.73))):1;
                int u=x+w/2+j*5;
                g.fill(u-1,middle-amp,u+2,middle+amp,enabled?0xff94d352:0xff887e70);
            }
        } else {
            var demo=new ControlArt.Motion(0,0);
            if(enabled) {
                demo.click(0);
                demo.advance(Math.min(phase,85),true,true,0,false);
                if (phase>85) demo.advance(phase,true,false,0,false);
            }
            ControlArt.draw((u,v,a,b,col)->g.fill(x+5+u,middle-10+v,x+5+u+a,middle-10+v+b,col),
                    w-10,20,ControlArt.Kind.KEY,demo,false,false,false);
        }
    }

    // The fall and rock are identical in both panels. Only the local particle layer changes.
    private void particles(GuiGraphics g,int x,int y,int w,int h,boolean enabled,LocalEffects selected,int count) {
        boolean lava=selected==LocalEffects.SMOKE;
        int mid=x+w/2, end=y+(lava?h*3/5:h*4/5);
        g.fillGradient(x,y,x+w,y+h,0xff466897,0xff9fc2e8);
        g.fill(x,y,mid+4,y+h/5,0xff676876);
        g.fill(x,y,mid+4,y+3,0xff79ad56);
        g.fill(mid-4,y,mid+4,end,lava?0xffec541e:0xff236ec8);
        g.fill(mid-2,y,mid+1,end,lava?0xffffbc25:0xff8adffc);
        if (lava) for (int i=0;i<5;i++)
            g.fill(mid-6+i,end+i*3,mid+6-i,end+3+i*3,0xff423d47+i*0x00050504);
        if (!lava) {
            g.fill(x,end,x+w,y+h,0xff225398);
            g.fill(x,end,x+w,end+2,0xff73cbff);
        }
        if (!enabled) return;
        double time=LocalEffects.still()?.42:(Util.getMillis()%60000)/1000.0;
        g.enableScissor(x,y,x+w,y+h);
        for (int i=0;i<count;i++) {
            double t=(time*(selected==LocalEffects.SPLASH?1.5:.75)+i*.618)%1;
            double drift=Math.sin(i*42.1)*t*w*.32;
            int px=mid+(int)drift;
            if (!lava && i%4==0) {
                int side=i%8==0?1:-1;
                px=mid+side*(4+(int)(t*w*.10));
                int py=y+h/5+(int)(t*t*h*.58);
                int r=selected==LocalEffects.SPLASH?1:2;
                g.fill(px-r,py-r,px+r,py+r,selected==LocalEffects.SPLASH?0xffbeecff:0x76edffff);
            } else if (selected==LocalEffects.SPLASH) {
                int py=end+(int)(h*(.75*t*t-.79*t));
                g.fill(px,py,px+2,py+3,0xffd2f6ff);
            } else {
                int py=end+(int)(h*t*(lava?-.48:-.24));
                int r=1+(int)(t*h*.09);
                int color=((int)(155*(1-t))<<24)|(lava?0x343340:0xf5ffff);
                g.fill(px-r,py-r,px+r,py+r,color);
            }
        }
        g.disableScissor();
    }
}
