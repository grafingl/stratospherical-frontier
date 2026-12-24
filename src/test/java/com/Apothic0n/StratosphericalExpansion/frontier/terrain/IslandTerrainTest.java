package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.ore.OreScaling;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.NEIGHBOR_DIFF;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.ORE_DISTANCE;

public class IslandTerrainTest {
    private static final long[] SEEDS = {1L, 42L, 12345L, -987654321L};

    private static IslandTerrain balanced(long seed) {
        return new IslandTerrain(FrontierPresets.BALANCED.settings(), TestNoises.create(seed));
    }

    @Test
    public void originIsInsideALargeIsland() {
        for (long seed : SEEDS) {
            IslandTerrain terrain = balanced(seed);
            for (int x = -96; x <= 96; x += 32) {
                for (int z = -96; z <= 96; z += 32) {
                    IslandTerrain.Column column = terrain.column(x, z);
                    assertTrue("seed " + seed + " at " + x + "," + z, column.isLand() && column.top - column.bottom > 16);
                }
            }
        }
    }

    @Test
    public void islandsGetSmallerAndSparserWithDistance() {
        for (long seed : SEEDS) {
            IslandTerrain terrain = balanced(seed);
            Area near = Area.sample(terrain, 0, 0, 1600, 16);
            Area far = Area.sample(terrain, 12000, 0, 1600, 16);
            assertTrue("seed " + seed + " land near " + near.landShare() + " far " + far.landShare(), near.landShare() > far.landShare() + 0.15);
            assertTrue("seed " + seed + " size near " + near.meanIslandArea() + " far " + far.meanIslandArea(), near.meanIslandArea() > 4 * far.meanIslandArea());
            Area veryFar = Area.sample(terrain, 60000, 0, 1600, 16);
            assertTrue("islands vanish far away", veryFar.landShare() > 0.08);
        }
    }

    @Test
    public void neighbouringIslandsHaveLargeStepsAcrossAir() {
        for (long seed : SEEDS) {
            IslandTerrain terrain = balanced(seed);
            List<Double> islandHeights = new ArrayList<>();
            for (int i = 0; i < 4000; i++) {
                double x = (i % 80) * 64 + 3000, z = (i / 80) * 64 - 1600;
                IslandTerrain.Column a = terrain.column(x, z);
                IslandTerrain.Column b = terrain.column(x + 96, z);
                if (a.isLand() && b.isLand()) {
                    if (Math.abs(a.baseHeight - b.baseHeight) > 60) {
                        boolean gap = false;
                        for (int dx = 1; dx < 96; dx++) {
                            var mid = terrain.column(x + dx, z);
                            if (!mid.isLand() && !mid.hasLower()) {
                                gap = true;
                                break;
                            }
                        }
                        assertTrue("height step on connected land", gap);
                    }
                    islandHeights.add(Math.abs(a.baseHeight - b.baseHeight));
                }
            }
            double[] diffs = islandHeights.stream().mapToDouble(Double::doubleValue).sorted().toArray();
            double p99 = diffs[(int) (diffs.length * 0.99)];
            assertTrue("seed " + seed + " 99th percentile height step " + p99, p99 > 60);
        }
    }

    @Test
    public void heightSliderMovesWholeIslandsWithoutChangingTheirRelief() {
        var settings = FrontierPresets.BALANCED.settings();
        var noises = TestNoises.create(42);
        var flat = new IslandTerrain(settings.with(NEIGHBOR_DIFF, 0), noises);
        var tall = new IslandTerrain(settings.with(NEIGHBOR_DIFF, 160), noises);
        int moved = 0;
        for (int i = 0; i < 4000; i++) {
            double x = i * 19, z = -i * 13;
            var a = flat.column(x, z);
            var b = tall.column(x, z);
            if (!a.isLand()) continue;
            assertEquals(a.top - a.baseHeight, b.top - b.baseHeight, 1e-8);
            assertEquals(a.bottom - a.baseHeight, b.bottom - b.baseHeight, 1e-8);
            if (Math.abs(a.baseHeight - b.baseHeight) > 40) moved++;
        }
        assertTrue(moved > 50);
    }

    @Test
    public void lowerIslandsContainSolidRockAndLeaveAirAbove() {
        for (long seed : SEEDS) {
            var terrain = balanced(seed);
            int stacks = 0, land = 0, low = 0;
            var c = new IslandTerrain.Column();
            for (int i = 0; i < 30000; i++) {
                terrain.fill(c, (i % 200 - 100) * 73, (i / 200 - 75) * 73);
                if (c.isLand()) land++;
                if (c.isLand() && c.top <= 32 && c.bottom < -8) low++;
                if (c.lowerTop - c.lowerBottom < 12 || c.top - c.bottom < 12) continue;
                double gap = (c.lowerTop + c.bottom) / 2;
                assertTrue(terrain.density(c, (c.lowerTop + c.lowerBottom) / 2) > 0);
                assertTrue(c.bottom - c.lowerTop > 24);
                assertTrue(terrain.density(c, gap) < 0);
                assertFalse(c.intersects(gap - 2, gap + 2));
                assertTrue(c.intersects(c.lowerBottom + 2, c.lowerTop - 2));
                stacks++;
            }
            System.out.printf("Seed %d: land %d, low %d, stacks %d%n", seed, land, low, stacks);
            assertTrue(stacks > 5 && low > 10);
            terrain.fill(c, 0, 0);
            assertFalse(c.hasLower());
        }
    }

    @Test
    public void densityIsContinuous() {
        IslandTerrain terrain = balanced(5L);
        for (int i = 0; i < 2000; i++) {
            double x = i * 37.3 - 30000, z = i * 11.7 + 900;
            IslandTerrain.Column column = terrain.column(x, z);
            IslandTerrain.Column side = terrain.column(x + 0.01, z + 0.01);
            for (int y = -60; y < 250; y += 7) {
                double here = terrain.density(column, y);
                assertTrue(Math.abs(terrain.density(column, y + 0.01) - here) < 0.01);
                assertTrue("probe "+x+","+z+" y="+y+" "+here+" vs "+terrain.density(side,y)+" "+column.water+" "+side.water,Math.abs(terrain.density(side, y) - here) < 0.05);
            }
        }
    }

    @Test
    public void flatPresetKeepsIslandsNearOneLevel() {
        IslandTerrain terrain = new IslandTerrain(FrontierPresets.FLAT.settings(), TestNoises.create(9L));
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (int i = 0; i < 3000; i++) {
            IslandTerrain.Column column = terrain.column(i * 53.0 - 80000, i * 29.0);
            if (column.isLand()) {
                min = Math.min(min, column.baseHeight);
                max = Math.max(max, column.baseHeight);
            }
        }
        assertTrue("base height range " + min + ".." + max, max - min < 48);
    }

    @Test
    public void oreMultiplierGrowsAndIsCapped() {
        var defaults = FrontierPresets.BALANCED.settings();
        assertEquals(1.0, OreScaling.distanceMultiplier(defaults, 30000), 0);
        FrontierSettings settings = defaults.with(ORE_DISTANCE, 1);
        double previous = 0;
        for (int d = 0; d <= 30000; d += 500) {
            double m = OreScaling.distanceMultiplier(settings, d);
            assertTrue(m >= previous);
            assertTrue(m <= 3.0 + 1.0E-9);
            previous = m;
        }
        assertEquals(1.0, OreScaling.distanceMultiplier(settings, 0), 1.0E-9);
        assertEquals(3.0, OreScaling.distanceMultiplier(settings, 30000), 1.0E-9);
    }

    /** A coarse land map with its connected islands. */
    record Area(boolean[][] land, int step) {
        static Area sample(IslandTerrain terrain, double cx, double cz, int half, int step) {
            int n = 2 * half / step;
            boolean[][] land = new boolean[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                land[i][j] = terrain.column(cx - half + i * step, cz - half + j * step).isLand();
            }
            return new Area(land, step);
        }

        double landShare() {
            int count = 0;
            for (boolean[] row : land) for (boolean b : row) if (b) count++;
            return count / (double) (land.length * land.length);
        }

        /** Mean area in blocks of the island a random land column belongs to. */
        double meanIslandArea() {
            int n = land.length;
            int[][] label = new int[n][n];
            for (int[] row : label) Arrays.fill(row, -1);
            List<Integer> sizes = new ArrayList<>();
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                if (!land[i][j] || label[i][j] >= 0) continue;
                int id = sizes.size(), size = 0;
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{i, j});
                label[i][j] = id;
                while (!queue.isEmpty()) {
                    int[] p = queue.poll();
                    size++;
                    int[][] next = {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}};
                    for (int[] q : next) {
                        if (q[0] >= 0 && q[1] >= 0 && q[0] < n && q[1] < n && land[q[0]][q[1]] && label[q[0]][q[1]] < 0) {
                            label[q[0]][q[1]] = id;
                            queue.add(q);
                        }
                    }
                }
                sizes.add(size);
            }
            double weighted = 0, total = 0;
            for (int size : sizes) {
                weighted += (double) size * size;
                total += size;
            }
            return total == 0 ? 0 : weighted / total * step * step;
        }
    }
}
