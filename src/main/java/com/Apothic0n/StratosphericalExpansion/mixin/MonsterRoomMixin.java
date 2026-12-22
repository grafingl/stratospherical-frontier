package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MonsterRoomFeature.class)
public abstract class MonsterRoomMixin {
    // Vanilla spawner rooms are features, not StructureStarts. Check the maximum
    // 9x9 footprint plus a two-block rim, allowing cave entrances inside the island.
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void strato$insideIsland(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> result) {
        if (!ActiveSettings.get().enabled(FrontierParams.HIDDEN_ROOMS)) return;
        var terrain = FrontierWorlds.terrainOf(context.level().getLevel().getChunkSource().randomState());
        if (terrain == null) return;
        var pos = context.origin();
        var column = new com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain.Column();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                terrain.fill(column, pos.getX() + dx, pos.getZ() + dz);
                if (!column.isLand() || terrain.density(column, pos.getY() - 3) <= 0
                        || terrain.density(column, pos.getY() + 6) <= 0) {
                    result.setReturnValue(false);
                    return;
                }
            }
        }
    }
}
