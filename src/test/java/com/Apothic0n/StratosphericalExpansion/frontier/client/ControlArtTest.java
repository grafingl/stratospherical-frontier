package com.Apothic0n.StratosphericalExpansion.frontier.client;

import org.junit.Test;
import static org.junit.Assert.*;

public class ControlArtTest {
    @Test public void springsAreFrameRateIndependent() {
        var once=new ControlArt.Spring(0);
        var frames=new ControlArt.Spring(0);
        once.step(1,.125);
        for(int i=0;i<15;i++) frames.step(1,1./120);
        assertEquals(once.x,frames.x,1e-10);
        assertTrue(frames.x>1);
        frames.step(1,2);
        assertEquals(1,frames.x,1e-9);
    }

    @Test public void hitAreaContainsMovingParts() {
        for(var kind:ControlArt.Kind.values()) {
            int w=kind==ControlArt.Kind.RESET?16:80;
            for(int h:new int[]{14,18,20,24}) {
                var m=new ControlArt.Motion(0,0);
                for(int time=0;time<=700;time+=10) {
                    if(time==100) m.click(time);
                    m.advance(time,time<400,time>=100 && time<250,time<100?0:1,false);
                    ControlArt.draw((x,y,a,b,c)->{
                        assertTrue(kind.name(),x>=0 && y>=0 && a>=0 && b>=0 && x+a<=w && y+b<=h);
                    },w,h,kind,m,true,false,true);
                }
            }
        }
    }

    @Test public void draggingTracksValueAndPressSettles() {
        var m=new ControlArt.Motion(0,.1);
        m.click(1);
        m.advance(55,true,true,.8,true);
        assertEquals(.8,m.position.x,0);
        assertTrue(m.press.x>.6);
        m.advance(1500,false,false,.8,false);
        assertEquals(0,m.press.x,1e-7);
    }
}
