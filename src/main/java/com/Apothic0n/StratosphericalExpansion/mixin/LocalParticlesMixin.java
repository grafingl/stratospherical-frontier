package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.client.LocalEffects;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FallBurst;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class LocalParticlesMixin {
    @Inject(method="handleParticleEvent", at=@At("HEAD"), cancellable=true)
    private void strato$filterFalls(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        // Vanilla reschedules the packet on the client thread before spawning particles.
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread() || mc.level==null || mc.level.dimension()!=Level.OVERWORLD || !ScannerMode.enabled()) return;
        var type = packet.getParticle().getType();
        if (type==ParticleTypes.SPLASH && FallBurst.SPLASH.matches(packet) && !LocalEffects.SPLASH.visible()
                || type==ParticleTypes.CLOUD && FallBurst.SPRAY.matches(packet) && !LocalEffects.SPRAY.visible()
                || type==ParticleTypes.LARGE_SMOKE && FallBurst.COOLING.matches(packet) && !LocalEffects.SMOKE.visible()
                || type==ParticleTypes.SMOKE && FallBurst.TIP.matches(packet) && !LocalEffects.SMOKE.visible()) ci.cancel();
    }
}
