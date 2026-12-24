package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;

public class SkyWatersTest {
    @Test public void weightsAndSafety() {
        var dry=FrontierSettings.DEFAULTS.with(W_FREQUENCY,100);
        for(var type:SkyWaters.TYPES) dry=dry.with(type,0);
        for(int i=0;i<SkyWaters.TYPES.length;i++) {
            var s=dry.with(SkyWaters.TYPES[i],1);
            var terrain=new SkyWaters(s,53,600);
            assertNull(terrain.sample(0,0));
            int wet=0;
            for(int x=1120;x<1568;x+=4) for(int z=-224;z<224;z+=4) {
                var a=terrain.sample(x,z);
                if(a==null || a.upper()==null) continue;
                assertEquals(a,terrain.sample(x,z));
                assertEquals(SkyWaters.Kind.values()[i],a.upper().kind());
                assertTrue(a.upper().bottom()<a.upper().floor());
                if(a.upper().wet()) wet++;
            }
            assertTrue(SkyWaters.TYPES[i].id(),wet>0);
        }
        for(var s:List.of(dry,FrontierSettings.DEFAULTS.with(W_WATERS,0),FrontierSettings.DEFAULTS.with(W_FREQUENCY,0))) {
            var t=new SkyWaters(s,94,0);
            for(int i=-1000;i<1000;i++) assertNull(t.sample(i*448,448));
        }
    }

    @Test public void extremeSettingsAndSaves() {
        for(boolean high:new boolean[]{false,true}) {
            var s=FrontierSettings.DEFAULTS;
            for(var p:FrontierParams.all()) if(p.category()==FrontierParam.Category.WATER)
                s=s.with(p,high?p.max():p.min());
            assertEquals(s,FrontierSettings.fromJson(s.toJson()).orElseThrow());
            s=s.with(W_WATERS,1).with(W_FREQUENCY,100);
            for(var type:SkyWaters.TYPES) s=s.with(type,10);
            var w=new SkyWaters(s,359,600);
            for(int i=-45000;i<45000;i++) {
                int x=i*7,z=i*19;
                var cell=w.sample(x,z);
                if(cell==null) continue;
                for(var p:new SkyWaters.Pool[]{cell.upper(),cell.lower()}) if(p!=null) {
                    assertTrue(p.toString(),p.bottom()>=-56 && p.bottom()<p.floor() && p.top()<245);
                    if(p.vault()) assertTrue(p.roof()<=p.top());
                }
            }
        }
    }
}
