package com.Apothic0n.StratosphericalExpansion.frontier.tfmg;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class SphereMathTest {
    @Test public void radiusAndWeights() {
        var random = new Random(11);
        int[] counts = new int[3];
        for (int i=0;i<100000;i++) {
            int r = SphereMath.radius(random,21,5,new int[]{75,20,5});
            assertTrue(r>=2 && r<=10);
            counts[SphereMath.tier(r)]++;
        }
        assertEquals(75000,counts[0],550);
        assertEquals(20000,counts[1],550);
        assertEquals(5000,counts[2],550);
        assertEquals(0,SphereMath.radius(random,6,6,new int[]{1,1,1}));
        assertEquals(0,SphereMath.radius(random,5,21,new int[]{0,0,0}));
        for (int r=2;r<=10;r++) assertEquals(r,SphereMath.radius(random,2*r+1,2*r+1,new int[]{1,1,1}));
    }

    @Test public void spacingAcrossNegativeChunks() {
        for (int x=-20;x<=20;x++) for (int z=-20;z<=20;z++) {
            if (!SphereMath.selected(18,x,z,52)) continue;
            for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++)
                if ((dx!=0 || dz!=0) && (dx*dx+dz*dz)*256<52*52)
                    assertFalse(SphereMath.selected(18,x+dx,z+dz,52));
        }
    }

    @Test public void everyCoreHasLiquidAndSealedShell() {
        for (int r=2;r<=10;r++) for (int t=1;t<=2;t++) {
            int inside=SphereMath.inside(r,SphereMath.tier(r)+t);
            assertTrue(SphereMath.liquid(inside,1,inside*inside,-inside));
            assertFalse(SphereMath.liquid(inside,100,0,0));
            for (int a=-r;a<=r;a++) for (int b=-r;b<=r;b++) for (int c=-r;c<=r;c++) {
                int d=a*a+b*b+c*c;
                if (!SphereMath.liquid(inside,100,d,b)) continue;
                assertTrue(d+1+2*Math.max(Math.abs(a),Math.max(Math.abs(b),Math.abs(c)))<=SphereMath.limit(r));
            }
        }
    }

    @Test public void stockAndCaps() {
        var random=new Random(31);
        for (int tier=0;tier<3;tier++) for (int i=0;i<10000;i++) {
            int v=SphereMath.reserves(tier,100,1,1000,random::nextInt);
            assertTrue(v>=1+tier*33 && v<=34+tier*33);
            assertEquals(1,SphereMath.reserves(tier,100,1,1,random::nextInt));
            assertEquals(43,SphereMath.reserves(tier,43,43,100,random::nextInt));
        }
    }
}
