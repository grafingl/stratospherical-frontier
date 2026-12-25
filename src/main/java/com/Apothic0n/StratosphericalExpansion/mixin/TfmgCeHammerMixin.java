package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.CommunityOil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.machinery.oil_processing.OilHammerItem", remap = false)
public abstract class TfmgCeHammerMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void strato$measure(UseOnContext use, CallbackInfoReturnable<InteractionResult> result) {
        var level = use.getLevel();
        if (use.getPlayer() instanceof ServerPlayer player) {
            int amount = CommunityOil.reserves(level.getChunk(use.getClickedPos()));
            player.displayClientMessage(Component.translatable("tfmg.oil_hammer.reserves", amount)
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        result.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide()));
    }
}
