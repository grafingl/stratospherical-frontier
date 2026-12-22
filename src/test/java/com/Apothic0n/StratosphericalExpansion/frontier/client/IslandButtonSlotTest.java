package com.Apothic0n.StratosphericalExpansion.frontier.client;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import com.Apothic0n.StratosphericalExpansion.frontier.client.IslandButtonSlot.Bounds;

public class IslandButtonSlotTest {
    @Test public void menuAndPauseUseFreeRowAboveFooter() {
        var buttons=List.of(new Bounds(220,138,420,242),new Bounds(201,350,640,360));
        for(boolean title:new boolean[]{true,false})
            assertEquals(new IslandButtonSlot(220,246,200),IslandButtonSlot.find(640,360,title,buttons));
    }

    @Test public void compactIconAvoidsExtraModButtons() {
        var buttons=List.of(new Bounds(60,108,260,212),new Bounds(264,108,288,128));
        assertEquals(new IslandButtonSlot(32,108,24),IslandButtonSlot.find(320,240,true,buttons));
    }

    @Test public void iconStaysWithinBounds() {
        for(int i=0;i<80;i++) IslandButtonArt.draw((x,y,w,h,color)->{
            assertTrue(x>=0 && y>=0 && x+w<=24 && y+h<=20);
        },24,100,i/20.,i/80.);
    }
}
