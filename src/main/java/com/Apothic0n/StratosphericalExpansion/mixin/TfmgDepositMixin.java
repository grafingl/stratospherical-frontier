package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.worldgen.deposits.OilDepositFeature", remap = false)
public abstract class TfmgDepositMixin {
    // Retain the 1/4 placement filter. Only the first 20 is the extra 1/20
    // rarity roll in TFMG 1.2.2. The others are offsets within a cluster.
    @ModifyConstant(method = "place", constant = @Constant(intValue = 20, ordinal = 0))
    private int strato$islandChance(int bound, FeaturePlaceContext<?> context) {
        return IslandOil.active(context.level().getLevel()) ? 1 : bound;
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lcom/drmangotea/tfmg/worldgen/deposits/OilDepositFeature;placeDeposit(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;)V"))
    private void strato$anchor(@Coerce Object feature, BlockPos origin, WorldGenLevel level,
                               RandomSource random, Operation<Void> original) {
        if (IslandOil.active(level.getLevel())) {
            if (!IslandOil.allow(false, random)) return;
            origin = IslandOil.anchor(level, origin);
            if (origin == null) return;
        }
        original.call(feature, origin, level, random);
    }

    @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
    private static void strato$protectIsland(WorldGenLevel level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!IslandOil.active(level.getLevel())) return;
        if (!IslandOil.writable(level, pos) || !(state.is(IslandOil.DEPOSIT)
                ? level.getBlockState(pos).is(Blocks.BEDROCK) : IslandOil.enclosed(level, pos))) ci.cancel();
    }
}
