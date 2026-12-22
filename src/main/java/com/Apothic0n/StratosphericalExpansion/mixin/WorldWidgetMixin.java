package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.client.FrontierSettingsScreen;
import com.Apothic0n.StratosphericalExpansion.frontier.client.EffectsScreen;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractWidget.class)
public abstract class WorldWidgetMixin {
    // Leave vanilla hit tests, sounds, keyboard focus, tooltip scheduling and narration intact.
    @WrapOperation(method="render",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/components/AbstractWidget;renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"),require=0)
    private void strato$worldControls(AbstractWidget widget, GuiGraphics g,int x,int y,float partial,Operation<Void> render) {
        if (Minecraft.getInstance().screen instanceof FrontierSettingsScreen screen
                && screen.paintControl(widget,g)) return;
        if (Minecraft.getInstance().screen instanceof EffectsScreen effects
                && effects.paintControl(widget,g)) return;
        render.call(widget,g,x,y,partial);
    }
}
