package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Gives a fresh test world the presets named in STRATO_TEST_PRESET, as if they were picked on the creation screen:
 * an overworld preset, optionally followed by a slash and a Nether preset.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class TestPreset {
    private TestPreset() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        String id = System.getenv("STRATO_TEST_PRESET");
        if (id == null || id.isEmpty()) {
            return;
        }
        String[] ids = id.split("/");
        FrontierSettings settings = FrontierPresets.byId(ids[0])
                .orElseThrow(() -> new IllegalArgumentException("Unknown preset " + ids[0])).settings();
        if (ids.length > 1) {
            FrontierPresets.Preset nether = FrontierPresets.NETHER.stream().filter(preset -> preset.id().equals(ids[1])).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown Nether preset " + ids[1]));
            settings = FrontierPresets.apply(nether, settings);
        }
        ActiveSettings.setPendingNewWorld(settings);
    }
}
