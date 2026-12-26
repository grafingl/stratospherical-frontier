package com.Apothic0n.StratosphericalExpansion.frontier;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class SphereSettingsTest {
    @Test public void visibleAndSaved() {
        assertTrue(FrontierSettings.DEFAULTS.enabled(SPHERE_FILE));
        var settings = FrontierSettings.DEFAULTS.with(SPHERE_FILE,0).with(SPHERE_CHANCE,83)
                .with(SPHERE_MIN_DIAMETER,7).with(SPHERE_FILL,45).with(SPHERE_LARGE_WEIGHT,20);
        var read=FrontierSettings.fromJson(settings.toJson()).orElseThrow();
        assertFalse(read.enabled(SPHERE_FILE));
        assertEquals(83,read.get(SPHERE_CHANCE),0);
        assertEquals(7,read.get(SPHERE_MIN_DIAMETER),0);
        assertEquals(45,read.get(SPHERE_FILL),0);
        assertEquals(20,read.get(SPHERE_LARGE_WEIGHT),0);
        assertEquals(17,all().stream().filter(p -> p.id().startsWith("sphere.") && !p.advanced()
                && p.category()==FrontierParam.Category.ORES).count());
    }

    @Test public void diameterStops() {
        for(int i=5;i<=21;i+=2) assertEquals(i,SPHERE_MAX_DIAMETER.clamp(i),0);
        assertEquals(21,SPHERE_MAX_DIAMETER.clamp(22),0);
    }
}
