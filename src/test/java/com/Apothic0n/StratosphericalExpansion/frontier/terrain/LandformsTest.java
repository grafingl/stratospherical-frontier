package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

public class LandformsTest {
    private static Landforms planner(FrontierSettings s) {
        return new Landforms(s,155,600,new SkyWaters(s,155,600));
    }

    @Test public void respectsWaterPrioritySpawnAndMasterSwitch() {
        var config=FrontierSettings.DEFAULTS.with(F_FREQUENCY,100);
        for(var s:List.of(config.with(F_ENABLED,0),config.with(F_FREQUENCY,0),config.with(W_FREQUENCY,100))){
            var forms=planner(s);
            for(int i=-1000;i<=1000;i++) assertNull(forms.sample(i*448,896));
        }
        var active=planner(config.with(W_FREQUENCY,0));
        for(int x=-400;x<=400;x+=8) for(int z=-400;z<=400;z+=8) assertNull(active.sample(x,z));
    }

    @Test public void allProfilesRespectBuildLimitsAndReload() {
        var types=List.of(F_INVERTED,F_MAZE,F_VOLCANO,F_CRYSTAL,F_TWINS,F_SPIRE,F_ABYSS,F_BETA,F_PANORAMA);
        for(boolean max:new boolean[]{false,true}){
            var s=FrontierSettings.DEFAULTS;
            for(var p:FrontierParams.all()) if(p.category()==FrontierParam.Category.FORMS)
                s=s.with(p,max?p.max():p.min());
            assertEquals(s,FrontierSettings.fromJson(s.toJson()).orElseThrow());
            s=s.with(F_ENABLED,1).with(F_FREQUENCY,100).with(W_FREQUENCY,0);
            for(var k:types) s=s.with(k,0);
            for(var k:types) {
                var target=s.with(k,k==F_PANORAMA?1:100);
                var a=planner(target);
                var b=planner(FrontierSettings.fromJson(target.toJson()).orElseThrow());
                int land=0;
                for(int x=1120;x<1568;x+=4)for(int z=-224;z<224;z+=4) {
                    var c=a.sample(x,z);
                    if(c==null || !c.land()) continue;
                    assertEquals(types.indexOf(k),c.kind().ordinal());
                    assertEquals(c,b.sample(x,z));
                    assertTrue(c.bottom()>=-56 && c.top()<=245 && c.bottom()<c.top());
                    if(c.tunnel()) assertTrue(c.floor()>c.bottom() && c.roof()<c.top());
                    land++;
                }
                assertTrue(k.id(),land>8);
            }
        }
    }
}
