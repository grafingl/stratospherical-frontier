package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ComparisonTest {
    @Test public void allRowsHaveDistinctExamples() throws Exception {
        for (var p : FrontierParams.all()) {
            if (p == FrontierParams.MODE) continue;
            if (ComparisonScene.usesIllustration(p)) {
                String base="/assets/strato/textures/gui/illustrations/"+p.illustration();
                try (var a=getClass().getResourceAsStream(base+"_low.png");
                     var b=getClass().getResourceAsStream(base+"_high.png")) {
                    assertFalse(p.id(),Arrays.equals(a.readAllBytes(),b.readAllBytes()));
                }
            } else {
                assertFalse(p.id(),Arrays.equals(new ComparisonScene(p,false).draw(),new ComparisonScene(p,true).draw()));
            }
        }
    }

    @Test public void mixedStreamsAndModOresHaveExamples() {
        var pools = new ComparisonScene(FrontierParams.VOID_POOLS,true).draw(true);
        for (boolean high : new boolean[]{false,true})
            assertFalse(Arrays.equals(pools,new ComparisonScene(FrontierParams.VOID_POOLS,high).draw()));
        for (String field : List.of("frequency","size")) {
            var p=FrontierParams.modOreParam(FrontierParams.modOreId("strato:coin_ore",field));
            assertFalse(Arrays.equals(new ComparisonScene(p,false).draw(),new ComparisonScene(p,true).draw()));
        }
    }

    @Test public void extraOptionsSurviveBothExtremes() {
        for (var p:FrontierParams.all()) if (p.category()==FrontierParam.Category.EXTRA) {
            for(double value:new double[]{p.min(),p.max()}) {
                var settings=FrontierSettings.of(Map.of(p.id(),value));
                assertEquals(p.id(),value,FrontierSettings.fromJson(settings.toJson()).orElseThrow().get(p),.0001);
            }
        }
    }
}
