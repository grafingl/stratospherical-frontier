package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.machinery.oil_processing.pumpjack.base.PumpjackBaseBlockEntity", remap = false)
public abstract class TfmgPumpMixin {
    @ModifyConstant(method = "findDeposit", constant = @Constant(intValue = 64))
    private int strato$searchDepth(int original) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        return level instanceof ServerLevel server && IslandOil.active(server) ? -level.getMinBuildHeight() : original;
    }
}
