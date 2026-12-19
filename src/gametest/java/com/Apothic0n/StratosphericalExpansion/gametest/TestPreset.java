package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/** Gives a fresh test world the preset named in STRATO_TEST_PRESET, as if it was picked on the creation screen. */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class TestPreset {
    private TestPreset() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        String id = System.getenv("STRATO_TEST_PRESET");
        if (id != null && !id.isEmpty()) {
            ActiveSettings.setPendingNewWorld(FrontierPresets.byId(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown preset " + id)).settings());
        }
    }
}
