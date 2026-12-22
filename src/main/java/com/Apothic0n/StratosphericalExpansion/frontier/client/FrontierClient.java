package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterPresetEditorsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Puts the island settings behind the Customize button of the default, large biomes and amplified world types, and
 * forgets settings picked for a world creation that was abandoned.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID, value = Dist.CLIENT)
public final class FrontierClient {
    private static WeakReference<CreateWorldScreen> creationScreen = new WeakReference<>(null);

    private FrontierClient() {}

    @SubscribeEvent
    public static void onPauseInit(ScreenEvent.Init.Post event) {
        EffectsScreen.addButton(event);
    }

    @EventBusSubscriber(modid = StratosphericalExpansion.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {}
        @SubscribeEvent
        public static void shaders(net.neoforged.neoforge.client.event.RegisterShadersEvent event) {
            DepthFog.register(event);
        }

        @SubscribeEvent
        public static void registerPresetEditors(RegisterPresetEditorsEvent event) {
            event.register(WorldPresets.NORMAL, FrontierSettingsScreen::new);
            event.register(WorldPresets.LARGE_BIOMES, FrontierSettingsScreen::new);
            event.register(WorldPresets.AMPLIFIED, FrontierSettingsScreen::new);
        }
    }

    /** Settings belong to the creation screen they were picked on; a new creation screen starts from the defaults. */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof CreateWorldScreen screen && screen != creationScreen.get()) {
            ActiveSettings.setPendingNewWorld(null);
            creationScreen = new WeakReference<>(null);
        }
    }

    static void rememberCreationScreen(CreateWorldScreen screen) {
        creationScreen = new WeakReference<>(screen);
    }

    /**
     * Ore blocks of other mods that get their own rows on the ore tab. Block tags are not loaded before a world
     * exists, so the list goes by the usual "_ore" naming; the generator itself scales every block in the ores tag.
     */
    static List<ResourceLocation> modOreBlocks() {
        boolean coins = ModList.get().isLoaded("numismatics");
        return BuiltInRegistries.BLOCK.keySet().stream()
                .filter(id -> !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && id.getPath().endsWith("_ore"))
                // Both targets belong to one configured vein, keyed by its stone target.
                .filter(id -> !id.getNamespace().equals(StratosphericalExpansion.MODID)
                        || (!id.getPath().equals("deepslate_coin_ore") && (coins || !id.getPath().equals("coin_ore"))))
                .sorted()
                .toList();
    }
}
