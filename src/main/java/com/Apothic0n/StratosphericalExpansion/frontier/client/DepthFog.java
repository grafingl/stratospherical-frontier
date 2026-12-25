package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import java.io.IOException;
import java.util.Random;

@EventBusSubscriber(modid="strato", value=Dist.CLIENT)
public final class DepthFog {
    private static ShaderInstance shader;
    private static TextureTarget depth;
    private static DynamicTexture noise;
    private DepthFog() {}

    static void register(RegisterShadersEvent event) {
        // A resource reload invalidates the previous program, even if recompilation fails.
        shader = null;
        ShaderInstance next;
        try {
            next = new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("strato", "abyss"), DefaultVertexFormat.POSITION);
        } catch (IOException | RuntimeException error) {
            com.mojang.logging.LogUtils.getLogger().warn(
                    "Cannot load strato:abyss. Volumetric fog disabled until next resource reload.", error);
            return;
        }
        event.registerShader(next, loaded -> shader = loaded);
    }

    private static int noiseTexture() {
        if (noise == null) {
            var random = new Random(76829);
            int[] map = random.ints(65536,0,256).toArray();
            noise = new DynamicTexture(256,256,false);
            var pixels = noise.getPixels();
            for (int z=0;z<256;z++) for (int x=0;x<256;x++) {
                int next = map[((z+17)&255)*256+((x+37)&255)];
                pixels.setPixelRGBA(x,z,0xff000000 | next<<8 | map[z*256+x]);
            }
            noise.upload();
            noise.setFilter(true,false);
        }
        return noise.getId();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || shader==null) return;
        var mode = ScannerMode.current();
        var mc = Minecraft.getInstance();
        if (!mode.islands() || mode.fog()==0 || !LocalEffects.FOG.visible() || mc.level==null || mc.level.dimension()!=Level.OVERWORLD
                || event.getCamera().getFluidInCamera()!=FogType.NONE) return;
        var main = mc.getMainRenderTarget();
        if (main.width<=0 || main.height<=0 || main.getDepthTextureId()<0) return;
        if (depth==null) depth = new TextureTarget(main.width,main.height,true,Minecraft.ON_OSX);
        if (main.isStencilEnabled() && !depth.isStencilEnabled()) depth.enableStencil();
        if (depth.width!=main.width || depth.height!=main.height) depth.resize(main.width,main.height,Minecraft.ON_OSX);
        depth.copyDepthFrom(main);
        main.bindWrite(true);
        var eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var sky = mc.level.getSkyColor(eye,partial);
        float day = mc.level.getSkyDarken(partial);
        shader.setSampler("SceneDepth",depth.getDepthTextureId());
        shader.safeGetUniform("InverseView").set(new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert());
        shader.safeGetUniform("Eye").set((float)eye.x,(float)eye.y,(float)eye.z);
        shader.safeGetUniform("Light").set((float)sky.x,(float)sky.y,(float)sky.z,day);
        shader.safeGetUniform("Rect").set(0f,0f,1f,1f);
        float time = (event.getRenderTick()+partial)*.05f;
        var camera=event.getCamera();
        boolean ownView=mc.player!=null && camera.getEntity()==mc.player;
        int radius=LocalEffects.viewRadius(ownView,mc.options.getCameraType().isFirstPerson(),
                camera.isDetached(),LocalEffects.radius());
        shader.safeGetUniform("ClearRadius").set((float)radius);
        draw(0,time*(mode.motion()&1023)*.016f,mode.fog(),mode.height(),LocalEffects.quality().fogSteps(mode.motion()>>10));
    }

    static boolean available() { return shader != null; }

    static boolean example(int x,int y,int w,int h,double power,double altitude,double speed,double quality) {
        return preview(x,y,w,h,power,altitude,speed,quality,-1);
    }

    static boolean preview(int x,int y,int w,int h,double power,double altitude,double speed,double quality,int radius) {
        if (shader==null) return false;
        var window = Minecraft.getInstance().getWindow();
        float sw=window.getGuiScaledWidth(), sh=window.getGuiScaledHeight();
        shader.setSampler("SceneDepth",noiseTexture());
        shader.safeGetUniform("InverseView").set(new Matrix4f());
        shader.safeGetUniform("Eye").set(56f,radius<0?85f:(float)altitude-39f,18f);
        shader.safeGetUniform("ClearRadius").set((float)Math.max(0,radius));
        shader.safeGetUniform("Light").set(.56f,.76f,.99f,1f);
        shader.safeGetUniform("Rect").set(x/sw,1-(y+h)/sh,w/sw,h/sh);
        draw(radius<0?1:2,(float)((net.minecraft.Util.getMillis()%3600000)*.000016*speed),power,altitude,quality);
        return true;
    }

    private static void draw(int demo,float drift,double power,double altitude,double steps) {
        var old = RenderSystem.getShader();
        shader.safeGetUniform("Demo").set((float)demo);
        shader.safeGetUniform("Flow").set(drift,(float)power/100,(float)altitude,(float)steps);
        shader.setSampler("NoiseMap",noiseTexture());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(() -> shader);
            var b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            b.addVertex(0,0,0); b.addVertex(1,0,0); b.addVertex(1,1,0); b.addVertex(0,1,0);
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            RenderSystem.setShader(() -> old);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }
}
