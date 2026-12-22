package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import org.junit.Test;
import static org.junit.Assert.*;

public class VoidFloorTest {
    @Test public void extremeSettingsAlwaysAgree() {
        assertEquals(50, FrontierSettings.DEFAULTS.get(FrontierParams.VOID_POOLS), 0);
        for (int x = -512; x <= 512; x++) {
            assertFalse(VoidFloor.pools(37, x, -x, 0));
            assertTrue(VoidFloor.pools(37, x, -x, 100));
        }
    }

    @Test public void nearbyFallsCanDifferWithoutSplittingEveryColumn() {
        int count = 0;
        for (int x = -50; x < 50; x++) for (int z = -50; z < 50; z++) {
            boolean pool = VoidFloor.pools(42, x * 4, z * 4, 50);
            assertEquals(pool, VoidFloor.pools(42, x * 4 + 3, z * 4 + 3, 50));
            if (pool) {
                count++;
                assertTrue(VoidFloor.pools(42, x * 4, z * 4, 75));
            }
        }
        assertTrue(count > 4700 && count < 5300);
        int nearby = 0;
        for (int x = 0; x < 16; x += 4) for (int z = 0; z < 16; z += 4)
            if (VoidFloor.pools(42, x, z, 50)) nearby++;
        assertTrue(nearby > 0 && nearby < 16);
        System.out.printf("Pools: %d/10000, in one chunk: %d/16%n", count, nearby);
    }
}
