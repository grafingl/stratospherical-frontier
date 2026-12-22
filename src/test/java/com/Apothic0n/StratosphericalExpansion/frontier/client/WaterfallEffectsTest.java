package com.Apothic0n.StratosphericalExpansion.frontier.client;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.WaterfallEffects.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.WaterfallEffects.Part.*;

public class WaterfallEffectsTest {
    @Test public void shortFallHasLipAndImpact() {
        assertEquals(LIP,classify(false,false,true,true,true,false,false,48));
        assertEquals(IMPACT,classify(true,true,false,false,false,false,false,46));
        assertNull(classify(false,false,true,false,false,false,false,47));
        assertNull(classify(true,false,false,false,false,false,false,46));
    }
    @Test public void distinguishVoidPoolAndDissolvingFall() {
        assertNull(classify(true,true,false,false,true,true,false,-64));
        assertEquals(IMPACT,classify(true,true,false,false,true,true,true,-64));
        assertEquals(MIST,classify(true,true,false,false,true,false,false,-30));
    }
    @Test public void longWaterfallHasRegularSideSpray() {
        int count=0;
        for(int y=-32;y<96;y++) if(classify(true,true,true,true,false,false,false,y)==STREAM) count++;
        assertEquals(16,count);
    }
}
