package com.Apothic0n.StratosphericalExpansion.frontier.ore;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import net.minecraft.util.RandomSource;
import org.junit.Test;
import java.nio.file.Files;


import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static org.junit.Assert.*;

public class OreControlTest {
    @Test public void originalCountsAndSizes() {
        var s = FrontierSettings.DEFAULTS;
        assertFalse(s.enabled(ORE_DISTANCE));
        assertEquals(0, s.get(F_VEINS), 0);
        for (var ore : VANILLA_ORES) {
            assertEquals(1, s.fraction(ore.frequency()), 0);
            assertEquals(1, s.fraction(ore.size()), 0);
            assertEquals(ore.customY(), requires(ore.minY()).orElseThrow());
            assertEquals(319, ore.maxY().max(), 0);
        }
    }

    @Test public void modHeightsAndOilRoundTrip() throws Exception {
        var low = modOreParam(modOreId("create:zinc_ore", "min_y"));
        var high = modOreParam(modOreId("create:zinc_ore", "max_y"));
        var custom = requires(low).orElseThrow();
        assertFalse(FrontierSettings.DEFAULTS.enabled(custom));
        var s = FrontierSettings.DEFAULTS.with(low, 290).with(high, -40).with(custom, 1)
                .with(OIL_EXTRA, 77).with(OIL_RADIUS, 550).with(OIL_WELL, 0).with(OIL_COLUMN, 14);
        var file = Files.createTempFile("ore-settings", ".json");
        try {
            Files.writeString(file, "{\"format_version\":1,\"overworld\":{\"settings\":"
                    + new com.google.gson.Gson().toJson(s.values())
                    + "},\"nether\":{\"settings\":{}}}");
            assertEquals(s, FrontierSettings.fromJson(s.toJson()).orElseThrow());
            var restored = IslandGenerationFile.read(file).settings();
            assertEquals(s, restored);
            assertTrue(restored.enabled(custom));
            assertEquals(290, restored.get(low), 0);
            assertEquals(-40, restored.get(high), 0);
            assertEquals(77, restored.get(OIL_EXTRA), 0);
            var zinc = net.minecraft.resources.ResourceLocation.parse("create:zinc_ore");
            assertEquals(OreScaling.OreRule.UNCHANGED, OreScaling.OreRule.forId(FrontierSettings.DEFAULTS, zinc));
            assertEquals(new OreScaling.OreRule(1, 1, -40, 290), OreScaling.OreRule.forId(restored, zinc));
            var iron = vanillaOre("iron").orElseThrow();
            var single = restored.with(iron.minY(), 76).with(iron.maxY(), 76);
            assertEquals(new OreScaling.OreRule(1, 1, 76, 76), OreScaling.OreRule.forId(single,
                    net.minecraft.resources.ResourceLocation.parse("minecraft:deepslate_iron_ore")));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test public void heightDistributions() {
        var rng = RandomSource.create(42);
        var layer = new OreScaling.OreRule(1, 1, 319, 319);
        var range = new OreScaling.OreRule(1, 1, -64, 319);
        for (boolean uniform : new boolean[]{true, false}) {
            assertEquals(319, layer.sampleY(rng, uniform));
            int central = 0;
            for (int i = 0; i < 10000; i++) {
                int y = range.sampleY(rng, uniform);
                assertTrue(y >= -64 && y <= 319);
                if (y >= 32 && y < 224) central++;
            }
            assertEquals(uniform ? 5000 : 7500, central, 300);
        }
    }
}
