package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid="strato", value=Dist.CLIENT)
public final class DepthFog {
    private DepthFog() {}
    private static float amount(Camera camera) {
        if (!ScannerMode.enabled() || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() == null || camera.getEntity().level().dimension() != Level.OVERWORLD) return 0;
        return (float)(1-IslandTerrain.smoothstep(-56,18,camera.getPosition().y));
    }

    @SubscribeEvent
    public static void distance(ViewportEvent.RenderFog e) {
        float a = amount(e.getCamera());
        if (a <= 0 || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        float far = e.getFarPlaneDistance();
        float near = e.getNearPlaneDistance();
        e.setFarPlaneDistance(Mth.lerp(a,far,Math.min(far,42)));
        e.setNearPlaneDistance(Mth.lerp(a,near,Math.min(near,3)));
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void color(ViewportEvent.ComputeFogColor e) {
        float a = amount(e.getCamera())*.64f;
        if (a <= 0) return;
        float lum = (e.getRed()+e.getGreen()+e.getBlue())/3;
        e.setRed(Mth.lerp(a,e.getRed(),lum*.72f));
        e.setGreen(Mth.lerp(a,e.getGreen(),lum*.87f));
        e.setBlue(Mth.lerp(a,e.getBlue(),lum));
    }
}
