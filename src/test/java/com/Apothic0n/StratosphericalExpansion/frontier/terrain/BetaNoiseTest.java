package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.terrain.Landforms.Kind.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;

public class BetaNoiseTest {
    @Test public void menuLookoutAndTwoIslets(){
        var n=new BetaNoise(BetaNoise.MENU);
        assertEquals(73,n.at(60,-67).top());
        assertEquals(63,n.at(78,-56).top());
        assertTrue(n.at(84,-54).top()<63);
        assertEquals(63,n.at(88,-53).top());
        for(int x=-80;x<80;x+=3)for(int z=-80;z<80;z+=3)
            assertEquals(ClassicTerrain.profile(PANORAMA,5,x,z,114,63,46,100,true),
                    ClassicTerrain.profile(PANORAMA,-28,x,z,114,63,46,100,true));
    }
    @Test public void rareSelectionAndNoLakes(){
        var s=FrontierSettings.DEFAULTS.with(F_FREQUENCY,100).with(W_FREQUENCY,0).with(F_ABYSS,0)
                .with(F_BETA,100).with(F_BETA_LAKE,0).with(F_PANORAMA,0);
        var p=new Landforms(s,25,400,new SkyWaters(s,25,400));
        int count=0;
        for(int x=1120;x<1568;x+=4)for(int z=-224;z<224;z+=4){
            var a=p.sample(x,z);
            if(a!=null && a.land()){
                assertEquals(BETA,a.kind());
                assertFalse(a.lake());count++;
            }
        }
        assertTrue(count>1000);
    }
}
