package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import net.minecraft.core.BlockPos;
import org.junit.Test;
import static org.junit.Assert.*;

public class BedrockSearchTest {
    @Test public void fallbackIsSeededAndStaysInsideItsChunk() {
        int count = 0;
        for (int x = -50; x < 50; x++) for (int z = -50; z < 50; z++) {
            BlockPos pos = BedrockSearch.target(42, x, z);
            assertEquals(pos, BedrockSearch.target(42, x, z));
            if (pos == null) continue;
            assertEquals(x, pos.getX() >> 4);
            assertEquals(z, pos.getZ() >> 4);
            count++;
        }
        assertTrue(count > 2200 && count < 2800);
    }

    @Test public void noBedrockMeansNoDeposit() {
        assertNull(new BedrockSearch(new BlockPos(0, -64, 0)).best());
    }

    @Test public void inputHeightNeverChoosesTheColumn() {
        for (int height : new int[]{-64, 0, 100, 319}) {
            BedrockSearch search = new BedrockSearch(new BlockPos(-15, height, -9));
            search.consider(new BlockPos(-11, -64, -9));
            BlockPos closer = new BlockPos(-15, 127, -10);
            search.consider(closer);
            assertEquals(closer, search.best());
        }
    }

    @Test public void stackedIslandsPreferUpperBedrockInEitherOrder() {
        BlockPos top = new BlockPos(4, 101, 2);
        BlockPos bottom = new BlockPos(4, -39, 2);
        for (boolean reverse : new boolean[]{true, false}) {
            BedrockSearch search = new BedrockSearch(BlockPos.ZERO);
            search.consider(reverse ? top : bottom);
            search.consider(reverse ? bottom : top);
            assertEquals(top, search.best());
        }
    }

    @Test public void scanningCanReuseAMutableCursor() {
        BedrockSearch search = new BedrockSearch(BlockPos.ZERO);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        search.consider(cursor.set(1, -22, 0));
        search.consider(cursor.set(2, 20, 2));
        assertEquals(new BlockPos(1, -22, 0), search.best());
    }

    @Test public void nestedChancesAndLegacySeed() {
        for (int x = -50; x < 50; x++) for (int z = -50; z < 50; z++) {
            var rng = net.minecraft.util.RandomSource.create(42L ^ 0x54f6a82bd93L
                    ^ (x * 341873128712L + z * 132897987541L));
            var expected = rng.nextInt(4) == 0 ? new BlockPos(x*16+rng.nextInt(16), 0, z*16+rng.nextInt(16)) : null;
            assertEquals(expected, BedrockSearch.target(42, x, z, 25));
            assertNull(BedrockSearch.target(42, x, z, 0));
            assertNotNull(BedrockSearch.target(42, x, z, 100));
            if (expected != null) assertEquals(expected, BedrockSearch.target(42, x, z, 75));
        }
        assertTrue(BedrockSearch.outsideRadius(new BlockPos(-30, 200, 40), 50));
        assertFalse(BedrockSearch.outsideRadius(new BlockPos(29, -64, 40), 50));
    }
}
