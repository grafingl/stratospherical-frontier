package com.Apothic0n.StratosphericalExpansion;

import com.Apothic0n.StratosphericalExpansion.api.biome.StratoSurfaceRuleData;
import com.Apothic0n.StratosphericalExpansion.api.biome.features.StratoFeatureRegistry;
import com.Apothic0n.StratosphericalExpansion.core.objects.StratoBlocks;
import com.Apothic0n.StratosphericalExpansion.frontier.FrontierRegistry;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.Apothic0n.StratosphericalExpansion.frontier.world.VoidFloor;
import com.Apothic0n.StratosphericalExpansion.frontier.world.LongFalls;
import com.Apothic0n.StratosphericalExpansion.frontier.world.ExposedFluids;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import terrablender.api.SurfaceRuleManager;

@Mod(StratosphericalExpansion.MODID)
public class StratosphericalExpansion {
    public static final String MODID = "strato";

    public StratosphericalExpansion(IEventBus eventBus) {
        eventBus.addListener(this::commonSetup);
        eventBus.addListener(this::clientSetup);

        StratoFeatureRegistry.register(eventBus);
        StratoBlocks.BLOCKS.register(eventBus);
        StratoBlocks.ITEMS.register(eventBus);
        FrontierRegistry.register(eventBus);
        ScannerMode.register(eventBus);
        if (net.neoforged.fml.ModList.get().getModContainerById("tfmg")
                .map(mod -> mod.getModInfo().getVersion().toString().equals("1.3.3a-community")).orElse(false))
            NeoForge.EVENT_BUS.addListener(com.Apothic0n.StratosphericalExpansion.frontier.tfmg.CommunityOil::load);
        NeoForge.EVENT_BUS.addListener(VoidFloor::onLoad);
        NeoForge.EVENT_BUS.addListener(ExposedFluids::onLoad);
        NeoForge.EVENT_BUS.addListener(ExposedFluids::tick);
        NeoForge.EVENT_BUS.addListener(LongFalls::cool);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SurfaceRuleManager.setDefaultSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, StratoSurfaceRuleData.makeRules());
        });
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        StratoBlocks.fixBlockRenderLayers();
    }
}
