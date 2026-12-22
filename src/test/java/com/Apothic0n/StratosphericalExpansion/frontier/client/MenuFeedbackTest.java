package com.Apothic0n.StratosphericalExpansion.frontier.client;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.client.MenuFeedback.Cue.*;

public class MenuFeedbackTest {
    @Test public void continuousDragCannotFloodAudio() {
        var gate=new MenuFeedback.Gate();
        int n=0;
        for(int i=0;i<1000;i++) if(gate.accept(STEP,i)) n++;
        assertTrue(n>=10 && n<=14);
        assertTrue(gate.accept(UP,1000));
        assertFalse(gate.accept(ENTER,1001));
        assertTrue(gate.accept(ENTER,1090));
    }
    @Test public void hoverDoesNotSuppressPressOrRelease() {
        var gate=new MenuFeedback.Gate();
        assertTrue(gate.accept(ENTER,100));
        assertTrue(gate.accept(DOWN,110));
        assertTrue(gate.accept(UP,145));
        assertFalse(gate.accept(SCROLL,146));
        assertTrue(gate.accept(SCROLL,230));
    }
    @Test public void changingSelectionAndReleasingHaveSeparateImpulses() {
        var m=new ControlArt.Motion(0,0);
        m.selection(false);
        assertEquals(0,m.impulse.velocity,0);
        m.selection(true);
        assertTrue(m.impulse.velocity<0);
        m.advance(25,false,false,1,false);
        assertTrue(m.impulse.x<0);
        m.release();
        assertTrue(m.press.velocity<0);
        m.advance(1200,false,false,1,false);
        assertEquals(0,m.impulse.x,1e-5);
        m.snap(1300,false,false,1);
        assertEquals(0,m.impulse.velocity,0);
    }
}
