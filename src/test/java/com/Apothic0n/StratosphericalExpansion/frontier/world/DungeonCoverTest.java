package com.Apothic0n.StratosphericalExpansion.frontier.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class DungeonCoverTest {
    @Test public void spansChunkCornersWithoutSeamsOrCrossChunkWrites() {
        var box = new BoundingBox(-3, 10, 14, 2, 15, 17);
        Set<BlockPos> filled = new HashSet<>();
        for (int x : new int[]{-16, 0}) {
            for (int z : new int[]{0, 16}) {
                DungeonCover.cover(box, x, z, -64, 320, p -> {
                    assertEquals(x, p.getX() & ~15);
                    assertEquals(z, p.getZ() & ~15);
                    assertTrue(filled.add(p.immutable()));
                });
            }
        }
        for (var p : BlockPos.betweenClosed(-6, 7, 11, 5, 18, 20)) assertTrue(filled.contains(p));
        assertFalse(filled.contains(new BlockPos(-13, 10, 4)));
    }

    @Test public void respectsDimensionLimits() {
        var box = new BoundingBox(0, -63, 0, 2, -59, 2);
        Set<Integer> ys = new HashSet<>();
        DungeonCover.cover(box, 0, 0, -64, -57, p -> ys.add(p.getY()));
        assertEquals(Set.of(-64,-63,-62,-61,-60,-59,-58), ys);
    }
}
