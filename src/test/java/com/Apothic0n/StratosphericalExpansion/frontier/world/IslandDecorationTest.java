package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.resources.ResourceLocation;
import org.junit.Test;

import static org.junit.Assert.*;

public class IslandDecorationTest {
    @Test public void restrictCaveCanopyButKeepSurfaceTrees() {
        for (String id : new String[]{"strato:lush_cave_vines", "minecraft:cave_vines",
                "minecraft:lush_caves_ceiling_vegetation", "strato:rooted_big_tall_birch_trees",
                "strato:cave_leaf_vines", "strato:clay_pool_with_dripleaves"}) {
            assertTrue(id, FeatureScaling.lushFeature(ResourceLocation.parse(id)));
        }
        for (String id : new String[]{"strato:trees_lush_jungle", "strato:trees_lush_oak",
                "minecraft:vines", "minecraft:ore_iron_small", "other:cave_vines"}) {
            assertFalse(id, FeatureScaling.lushFeature(ResourceLocation.parse(id)));
        }
        assertFalse(FeatureScaling.lushFeature(null));
    }

    @Test public void lushIsRareSeededAndConsistentAcrossChunkBorders() {
        for (long seed : new long[]{1, 42, 12345, -987654321}) {
            var terrain = new IslandTerrain(FrontierPresets.BALANCED.settings(), TestNoises.create(seed));
            assertFalse(terrain.column(0, 0).lush);
            int land = 0, lush = 0;
            for (int i = 0; i < 16000; i++) {
                int x = (i % 160 - 80) * 512 + 8;
                int z = (i / 160 - 50) * 512 + 8;
                var c = terrain.column(x, z);
                if (!c.isLand()) continue;
                land++;
                if (c.lush) lush++;
                var next = terrain.column(x + 16, z);
                if (next.baseHeight == c.baseHeight && next.isLand()) assertEquals(c.lush, next.lush);
                assertEquals(c.lush, terrain.column(x, z).lush);
            }
            System.out.printf("Seed %d: lush %d of %d land samples%n", seed, lush, land);
            assertTrue("seed " + seed + " lush " + lush + " of " + land, lush > land * 0.07 && lush < land * 0.13);
        }
    }
}
