package com.Apothic0n.StratosphericalExpansion.frontier.bedrock;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.core.Direction;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class BedrockPatternTest {
    private static final int SIZE = 64;

    @Test
    public void defaultDensityIsOneInSevenToTen() {
        BedrockPattern pattern = BedrockPattern.of(FrontierSettings.DEFAULTS, 42L);
        int count = 0;
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < SIZE; y++) for (int z = 0; z < SIZE; z++) {
            if (pattern.isBedrock(x, y, z)) count++;
        }
        double perBlock = (double) SIZE * SIZE * SIZE / count;
        assertTrue("one bedrock per " + perBlock + " blocks", perBlock >= 7 && perBlock <= 10.5);
    }

    @Test
    public void singleBlocksNeverTouch() {
        BedrockPattern pattern = BedrockPattern.of(FrontierSettings.DEFAULTS, 7L);
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < SIZE; y++) for (int z = 0; z < SIZE; z++) {
            if (!pattern.isBedrock(x, y, z)) continue;
            for (Direction d : Direction.values()) {
                assertFalse(pattern.isBedrock(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ()));
            }
        }
    }

    @Test
    public void densityFollowsTheInterval() {
        FrontierSettings sparse = FrontierSettings.of(Map.of(FrontierParams.BEDROCK_INTERVAL_MIN.id(), 30.0, FrontierParams.BEDROCK_INTERVAL_MAX.id(), 30.0));
        BedrockPattern pattern = BedrockPattern.of(sparse, 1L);
        int count = 0;
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < SIZE; y++) for (int z = 0; z < SIZE; z++) {
            if (pattern.isBedrock(x, y, z)) count++;
        }
        double perBlock = (double) SIZE * SIZE * SIZE / count;
        assertEquals(30, perBlock, 3);
    }

    @Test
    public void bandSitsInTheMiddleOfTheLayer() {
        BedrockPattern pattern = BedrockPattern.of(FrontierSettings.DEFAULTS, 1L);
        assertTrue(pattern.inBand(-40, 0, -20));
        assertFalse(pattern.inBand(-40, 0, -38));
        assertFalse(pattern.inBand(-40, 0, -2));
        assertFalse(pattern.inBand(-3, 0, -2));
    }

    @Test
    public void disabledMeansNoPattern() {
        assertNull(BedrockPattern.of(FrontierSettings.of(Map.of(FrontierParams.BEDROCK_ENABLED.id(), 0.0)), 1L));
    }

    @Test
    public void undersideOnlyWhenAsked() {
        assertFalse(BedrockPattern.of(FrontierPresets.BALANCED.settings(), 1).onUnderside(1));
        BedrockPattern underside = BedrockPattern.of(FrontierPresets.BALANCED.settings().with(FrontierParams.BEDROCK_UNDERSIDE, 1), 1);
        assertTrue(underside.onUnderside(1));
        assertFalse(underside.onUnderside(2));
    }
}
