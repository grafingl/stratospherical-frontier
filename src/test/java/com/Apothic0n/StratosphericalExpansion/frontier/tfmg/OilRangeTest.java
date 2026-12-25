package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class OilRangeTest {
    @Test public void endpointsAndLegacyConfigs() {
        for (int max : new int[]{Integer.MIN_VALUE, -1, 0, 1, 2, 99, 100, 1000, 10000, Integer.MAX_VALUE}) {
            assertEquals(1, OilRange.sample(max, bound -> 0));
            assertEquals(Math.min(100, Math.max(1, max)), OilRange.sample(max, bound -> bound - 1));
        }
    }

    @Test public void everyValueIsReachable() {
        var random = new Random(90321);
        boolean[] found = new boolean[100];
        for (int i = 0; i < 100000; i++) found[OilRange.sample(100, random::nextInt) - 1] = true;
        for (boolean value : found) assertTrue(value);
        for (int max = 1; max <= 100; max++)
            for (int i = 0; i < 100; i++) assertTrue(OilRange.sample(max, random::nextInt) <= max);
    }
}
