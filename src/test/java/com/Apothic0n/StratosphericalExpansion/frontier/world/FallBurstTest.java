package com.Apothic0n.StratosphericalExpansion.frontier.world;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.world.FallBurst.*;

public class FallBurstTest {
    @Test public void existingServerBurstsMatch() {
        assertTrue(SPRAY.matches(9,-3.5,-12.35,1.5,.65f,.48f,.65f,.018f));
        assertTrue(SPLASH.matches(12,2.5,73,-1.5,.43f,.18f,.43f,.06f));
        assertTrue(COOLING.matches(8,2.5,73,-1.5,.35f,.3f,.35f,.025f));
        assertTrue(TIP.matches(4,2.5,73,-1.5,.2f,.1f,.2f,.02f));
    }

    @Test public void unrelatedParticlesPassThrough() {
        assertFalse(SPLASH.matches(1,2.5,73,-1.5,.43f,.18f,.43f,.06f));
        assertFalse(SPLASH.matches(12,2.3,73,-1.5,.43f,.18f,.43f,.06f));
        assertFalse(SPLASH.matches(12,2.5,73,-1.5,.43f,.18f,.43f,.2f));
        assertFalse(SPRAY.matches(9,-3.5,-12,1.5,.65f,.48f,.65f,.018f));
    }
}
