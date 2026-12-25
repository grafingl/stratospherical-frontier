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
        LocalEffects effect;
        if (type==ParticleTypes.SPLASH && FallBurst.SPLASH.matches(packet)) effect=LocalEffects.SPLASH;
        else if (type==ParticleTypes.CLOUD && FallBurst.SPRAY.matches(packet)) effect=LocalEffects.SPRAY;
        else if (type==ParticleTypes.LARGE_SMOKE && FallBurst.COOLING.matches(packet)
                || type==ParticleTypes.SMOKE && FallBurst.TIP.matches(packet)) effect=LocalEffects.SMOKE;
        else return;
        var eye=mc.gameRenderer.getMainCamera().getPosition();
        int range=LocalEffects.quality().range;
        if (!effect.visible() || eye.distanceToSqr(packet.getX(),packet.getY(),packet.getZ())>range*range) ci.cancel();
    }
}
