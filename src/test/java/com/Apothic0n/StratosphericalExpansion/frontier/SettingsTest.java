package com.Apothic0n.StratosphericalExpansion.frontier;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class SettingsTest {
    @Test
    public void defaultsSitOnTheirSliderStep() {
        for (FrontierParam param : FrontierParams.all()) {
            assertEquals(param.id(), param.defaultValue(), param.clamp(param.defaultValue()), 1.0E-9);
        }
    }

    @Test
    public void jsonRoundTripKeepsEveryValue() {
        for (FrontierPresets.Preset preset : FrontierPresets.BUILT_IN) {
            String json = preset.settings().toJson();
            FrontierSettings read = FrontierSettings.fromJson(json).orElseThrow();
            assertEquals(preset.id(), preset.settings(), read);
        }
    }

    @Test
    public void valuesAreClampedAndUnknownKeysDropped() {
        FrontierSettings settings = FrontierSettings.of(Map.of(FrontierParams.SPAWN_SIZE.id(), 1.0E9, "no.such.param", 5.0));
        assertEquals(FrontierParams.SPAWN_SIZE.max(), settings.get(FrontierParams.SPAWN_SIZE), 0);
        assertFalse(settings.values().containsKey("no.such.param"));
    }

    @Test
    public void brokenJsonIsRejected() {
        assertTrue(FrontierSettings.fromJson("{not json").isEmpty());
        assertTrue(FrontierSettings.fromJson("[1, 2]").isEmpty());
    }

    @Test
    public void defaultsLieInsideTheirRanges() {
        for (FrontierParam param : FrontierParams.all()) {
            assertTrue(param.id(), param.isValid(param.defaultValue()));
        }
    }

    @Test
    public void presetsAreDistinct() {
        Set<FrontierSettings> seen = new HashSet<>();
        for (FrontierPresets.Preset preset : FrontierPresets.BUILT_IN) {
            assertTrue(preset.id(), seen.add(preset.settings()));
        }
        assertEquals(FrontierPresets.BALANCED, FrontierPresets.matching(FrontierSettings.DEFAULTS).orElseThrow());
    }

    @Test
    public void modOreParametersAreAccepted() {
        String id = FrontierParams.modOreId("create:zinc_ore", "frequency");
        FrontierSettings settings = FrontierSettings.of(Map.of(id, 250.0));
        assertEquals(250.0, settings.get(FrontierParams.modOreParam(id)), 0);
        assertEquals("create:zinc_ore", FrontierParams.modOreKey(id));
    }
}
