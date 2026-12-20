package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Gives a fresh test world the presets named in STRATO_TEST_PRESET, as if they were picked on the creation screen:
 * an overworld preset, then optionally, separated by slashes, a Nether preset and parameter=value overrides.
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
        String[] parts = id.split("/");
        FrontierSettings settings = FrontierPresets.byId(parts[0])
                .orElseThrow(() -> new IllegalArgumentException("Unknown preset " + parts[0])).settings();
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i];
            int equals = part.indexOf('=');
            if (equals > 0) {
                FrontierParam param = FrontierParams.byId(part.substring(0, equals))
                        .orElseThrow(() -> new IllegalArgumentException("Unknown parameter in " + part));
                settings = settings.with(param, Double.parseDouble(part.substring(equals + 1)));
            } else {
                FrontierPresets.Preset nether = FrontierPresets.NETHER.stream().filter(preset -> preset.id().equals(part)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown Nether preset " + part));
                settings = FrontierPresets.apply(nether, settings);
            }
        }
        ActiveSettings.setPendingNewWorld(settings);
    }
}
