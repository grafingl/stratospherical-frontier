package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import java.util.function.IntUnaryOperator;

public final class OilRange {
    private OilRange() {}

    public static int sample(int maximum, IntUnaryOperator nextInt) {
        return 1 + nextInt.applyAsInt(Math.clamp(maximum, 1, 100));
    }
}
