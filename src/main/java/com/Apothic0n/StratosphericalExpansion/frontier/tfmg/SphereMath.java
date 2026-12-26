package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import java.util.Random;

public final class SphereMath {
    private SphereMath() {}
    public static long seed(long seed, int x, int z) {
        long a = seed ^ (0x632be59bd9b4e019L * x) ^ (0x9e3779b97f4a7c15L * z) ^ 0x52dce729L;
        a = (a ^ (a >>> 30)) * 0xbf58476d1ce4e5b9L;
        a = (a ^ (a >>> 27)) * 0x94d049bb133111ebL;
        return a ^ (a >>> 31);
    }

    // Local minima of a seeded grid avoid consulting other chunks or depending on generation order.
    public static boolean selected(long world, int x, int z, int spacing) {
        long here = seed(world, x, z);
        int limit = (spacing - 1) / 16;
        for (int dx = -limit; dx <= limit; dx++) for (int dz = -limit; dz <= limit; dz++) {
            if ((dx == 0 && dz == 0) || 256 * (dx*dx + dz*dz) >= spacing*spacing) continue;
            long other = seed(world, x + dx, z + dz);
            if (other < here || (other == here && (dx < 0 || (dx == 0 && dz < 0)))) return false;
        }
        return true;
    }

    public static int tier(int radius) { return radius <= 3 ? 0 : radius <= 6 ? 1 : 2; }

    public static int radius(Random random, int a, int b, int[] weights) {
        int low = Math.min(a,b) / 2, high = (Math.max(a,b) - 1) / 2;
        int total = 0;
        for (int r = low; r <= high; r++) if (r == low || tier(r) != tier(r-1)) total += weights[tier(r)];
        if (total == 0) return 0;
        int draw = random.nextInt(total);
        for (int r = low; r <= high; ) {
            int end = r;
            while (end < high && tier(end+1) == tier(r)) end++;
            draw -= weights[tier(r)];
            if (draw < 0) return r + random.nextInt(end - r + 1);
            r = end + 1;
        }
        throw new AssertionError();
    }

    public static int limit(int r) { return r * (r + 1); }
    public static int inside(int radius, int layers) { return Math.max(1, radius - layers); }
    public static boolean liquid(int r, int fill, int dist2, int dy) {
        return dist2 > 0 && dist2 <= limit(r) && (dy + r)*100 < (2*r + 1)*fill;
    }

    public static int reserves(int tier, int a, int b, int cap, java.util.function.IntUnaryOperator draw) {
        int max = Math.clamp(cap,1,100);
        int lo = Math.min(max, Math.min(a,b)), hi = Math.min(max, Math.max(a,b));
        if (tier >= 0) {
            int span = hi-lo;
            if (tier == 0) hi = lo + span/3;
            else if (tier == 1) { hi = lo + 2*span/3; lo += (span+2)/3; }
            else lo += (2*span+2)/3;
        }
        int range = Math.max(1,hi-lo+1);
        int value = draw.applyAsInt(range);
        if (tier == 2) value = Math.max(value, draw.applyAsInt(range));
        return lo + value;
    }
}
