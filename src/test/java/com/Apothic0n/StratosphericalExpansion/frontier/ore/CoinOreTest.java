package com.Apothic0n.StratosphericalExpansion.frontier.ore;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;

import static org.junit.Assert.*;

public class CoinOreTest {
    private static JsonObject read(String path) throws IOException {
        try (var stream = CoinOreTest.class.getResourceAsStream("/data/strato/" + path + ".json")) {
            assertNotNull(path, stream);
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void requiresCoins(JsonObject data) {
        var gate = data.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject();
        assertEquals("neoforge:mod_loaded", gate.get("type").getAsString());
        assertEquals("numismatics", gate.get("modid").getAsString());
    }

    @Test public void bothTargetsHaveOneWeightedRollIndependentOfFortune() throws IOException {
        requiresCoins(read("neoforge/biome_modifier/add_coin_ore"));
        var targets = read("worldgen/configured_feature/coin_ore").getAsJsonObject("config").getAsJsonArray("targets");
        assertEquals(2, targets.size());
        for (var target : targets) {
            String id = target.getAsJsonObject().getAsJsonObject("state").get("Name").getAsString();
            var table = read("loot_table/blocks/" + id.substring("strato:".length()));
            requiresCoins(table);
            assertFalse(table.toString().contains("fortune"));
            assertFalse(table.toString().contains("functions"));
            var pools = table.getAsJsonArray("pools");
            assertEquals(2, pools.size());
            var silk = pools.get(0).getAsJsonObject();
            assertEquals(id, silk.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
            var coins = pools.get(1).getAsJsonObject();
            var inverse = coins.getAsJsonArray("conditions").get(1).getAsJsonObject();
            assertEquals("minecraft:inverted", inverse.get("condition").getAsString());
            assertEquals(silk.getAsJsonArray("conditions").get(1), inverse.get("term"));
            assertTrue(inverse.toString().contains("minecraft:silk_touch"));
            assertEquals(1, coins.get("rolls").getAsInt());
            Set<String> names = new HashSet<>();
            int total = 0;
            for (var e : coins.getAsJsonArray("entries")) {
                names.add(e.getAsJsonObject().get("name").getAsString());
                total += e.getAsJsonObject().get("weight").getAsInt();
            }
            assertEquals(10000, total);
            assertEquals(Set.of("numismatics:spur", "numismatics:bevel", "numismatics:sprocket",
                    "numismatics:cog", "numismatics:crown", "numismatics:sun"), names);
        }
    }

    // Estimate vein starts in terrain, before caves, overlapping veins or air discard.
    @Test public void balancedIslandStartsFallBetweenDiamondAndIron() throws IOException {
        var placement = read("worldgen/placed_feature/coin_ore").getAsJsonArray("placement");
        int attempts = placement.get(0).getAsJsonObject().get("count").getAsInt();
        var range = placement.get(2).getAsJsonObject().getAsJsonObject("height");
        int min = range.getAsJsonObject("min_inclusive").get("absolute").getAsInt();
        int max = range.getAsJsonObject("max_inclusive").get("absolute").getAsInt();
        var settings = FrontierPresets.BALANCED.settings();
        Random random = new Random(531);
        for (long seed : new long[]{1,42,12345,-987654321}) {
            var terrain = new IslandTerrain(settings, TestNoises.create(seed));
            double iron = 0, diamond = 0, coin = 0;
            for (int i = 0; i < 10000; i++) {
                int x = random.nextInt(-8000, 8001), z = random.nextInt(-8000, 8001);
                var col = terrain.column(x, z);
                if (!col.isLand()) continue;
                double scale = OreScaling.distanceMultiplier(settings, Math.hypot(x, z));
                // 1.21.1 iron upper/middle/small and diamond small/buried/large/medium.
                iron += scale * 110 * fraction(col, 0, 200, true);
                diamond += scale * (7 + 4 + 1.0 / 9 + 2) * fraction(col, -64, 52, true);
                coin += scale * attempts * fraction(col, min, max, false);
            }
            System.out.printf("Seed %d estimated starts: diamond %.0f, coin %.0f, iron %.0f%n", seed, diamond, coin, iron);
            assertTrue(diamond < coin && coin < iron);
        }
    }

    private static double fraction(IslandTerrain.Column col, int min, int max, boolean triangular) {
        int n = max - min + 1;
        double hits = 0;
        for (int i = 0; i < (triangular ? 2 * n - 1 : n); i++) {
            int y = min + (triangular ? (i + 1) / 2 : i);
            if (y >= col.bottom && y < col.top - 3) hits += triangular ? Math.min(i + 1, 2 * n - 1 - i) : 1;
        }
        return hits / (triangular ? n * n : n);
    }
}
