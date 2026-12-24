package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import static com.Apothic0n.StratosphericalExpansion.frontier.world.YungTerrain.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.Test;
import static org.junit.Assert.*;

public class YungTerrainTest {
    @Test public void shaftSearchVolumeNeverRaisesTheIslandToTheSky() {
        var box=new BoundingBox(-21,-33,-21,27,320,27);
        var mine=envelope(classify("bettermineshafts"),box,320);
        assertEquals(-24,mine.maxY());
        assertEquals(320,box.maxY());
        assertSame(box,envelope(Style.OTHER,box,320));
        assertSame(mine,envelope(Style.MINE,mine,320));
        var shape=new DungeonIsland.Shape(java.util.List.of(mine),42);
        var span=shape.column(3,3,-64,320);
        assertTrue(span.bottom() < -33 && span.top() > -24 && span.top()<40);
    }

    @Test public void sharedJigsawTypeDoesNotDecidePlacement() {
        var s=FrontierSettings.DEFAULTS;
        assertTrue(cover(classify("betterstrongholds"),s,false));
        assertFalse(cover(classify("betterstrongholds"),s.with(Y_STRONGHOLDS,0),false));
        assertFalse(cover(classify("betterdungeons"),s.with(Y_DUNGEONS,0),true));
        assertFalse(cover(classify("bettermineshafts"),s.with(Y_MINES,0),true));
        assertTrue(cover(classify("minecraft"),s,true));
        assertFalse(cover(classify("yungsapi"),s,false));
        for(String ns:new String[]{"betterdeserttemples","betterjungletemples","betteroceanmonuments","betterwitchhuts"}){
            assertEquals(Style.SURFACE,classify(ns));
            assertFalse(cover(classify(ns),s,true));
        }
    }

    @Test public void twoSeparateRockFloors() {
        var bits=protectedBlocks(384,3,i-> i>=10 && i<18 || i>=152 && i<200);
        assertArrayEquals(new int[]{10,11,12,152,153,154},bits.stream().toArray());
        assertTrue(protectedBlocks(384,0,i->true).isEmpty());
    }

    @Test public void foundationTapersAcrossChunkBorder() {
        var b=new BoundingBox(-2,42,-5,15,54,10);
        assertTrue(supportDepth(b,16,2)>supportDepth(b,21,2));
        assertEquals(0,supportDepth(b,24,2));
    }
}
