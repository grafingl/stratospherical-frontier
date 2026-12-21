package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import net.minecraft.core.BlockPos;
import org.junit.Test;
import static org.junit.Assert.*;

public class BedrockSearchTest {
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
}
