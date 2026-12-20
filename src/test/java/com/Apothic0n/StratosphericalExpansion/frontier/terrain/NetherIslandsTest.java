package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import org.junit.Test;

import static org.junit.Assert.*;

public class NetherIslandsTest {
    private static final long[] SEEDS = {1L, 42L, 12345L, -987654321L};
    /** Cave noise that leaves rock everywhere, so only the island shape decides. */
    private static final double SOLID = 1;

    private static NetherIslands islands(FrontierSettings settings, long seed) {
        return new NetherIslands(settings, TestNoises.create(seed));
    }

    private static double landShare(NetherIslands islands, int centerX, int radius) {
        NetherIslands.Column column = new NetherIslands.Column();
        int land = 0;
        int total = 0;
        for (int x = centerX - radius; x <= centerX + radius; x += 8) {
            for (int z = -radius; z <= radius; z += 8) {
                islands.fill(column, x, z);
                land += column.land ? 1 : 0;
                total++;
            }
        }
        return land / (double) total;
    }

    @Test
    public void originIsOnTheStartIsland() {
        for (long seed : SEEDS) {
            NetherIslands islands = islands(FrontierPresets.NETHER_FLOATING.settings(), seed);
            NetherIslands.Column column = new NetherIslands.Column();
            for (int x = -40; x <= 40; x += 20) {
                islands.fill(column, x, 0);
                assertTrue("seed " + seed + " at " + x, column.land && column.top - column.bottom >= 8);
            }
        }
    }

    @Test
    public void landGetsSparserWithDistanceButStays() {
        for (long seed : SEEDS) {
            NetherIslands islands = islands(FrontierPresets.NETHER_FLOATING.settings(), seed);
            double near = landShare(islands, 300, 250);
            double far = landShare(islands, 5000, 250);
            assertTrue("seed " + seed + " near " + near + " far " + far, near > far + 0.08);
            assertTrue("seed " + seed + " far " + far, far > 0.05);
        }
    }

    @Test
    public void voidUnderIslandsAndShellsWhenAsked() {
        FrontierSettings open = FrontierPresets.NETHER_FLOATING.settings().with(FrontierParams.NETHER_CEILING, 0);
        NetherIslands islands = islands(open, 42);
        NetherIslands.Column column = new NetherIslands.Column();
        islands.fill(column, 0, 0);
        assertTrue(islands.density(column, (int) Math.round((column.top + column.bottom) / 2), SOLID) > 0);
        assertTrue(islands.density(column, 1, SOLID) < 0);
        assertTrue(islands.density(column, 127, SOLID) < 0);

        FrontierSettings closed = open.with(FrontierParams.NETHER_CEILING, 1).with(FrontierParams.NETHER_FLOOR, 1);
        NetherIslands shells = islands(closed, 42);
        shells.fill(column, 9000, 9000);
        assertTrue(shells.density(column, 0, SOLID) > 0);
        assertTrue(shells.density(column, 127, SOLID) > 0);
    }

    @Test
    public void densityIsContinuous() {
        NetherIslands islands = islands(FrontierPresets.NETHER_FLOATING.settings(), 7);
        NetherIslands.Column a = new NetherIslands.Column();
        NetherIslands.Column b = new NetherIslands.Column();
        for (int x = -2000; x < 2000; x += 37) {
            islands.fill(a, x, 300);
            islands.fill(b, x + 1, 300);
            for (int y = 8; y < 120; y += 4) {
                double step = Math.abs(islands.density(a, y, SOLID) - islands.density(b, y, SOLID));
                assertTrue("jump " + step + " at " + x + "," + y, step < 2.5);
            }
        }
    }

    @Test
    public void ceilingAndFloorHaveNoHoles() {
        FrontierSettings closed = FrontierPresets.NETHER_FLOATING.settings().with(FrontierParams.NETHER_FLOOR, 1);
        for (long seed : SEEDS) {
            NetherIslands islands = islands(closed, seed);
            NetherIslands.Column column = new NetherIslands.Column();
            for (int x = -6000; x <= 6000; x += 53) {
                for (int z = -6000; z <= 6000; z += 397) {
                    islands.fill(column, x, z);
                    assertTrue("ceiling at " + x + "," + z, islands.density(column, 127, -2) > 0);
                    assertTrue("floor at " + x + "," + z, islands.density(column, 0, -2) > 0);
                }
            }
        }
    }
}
