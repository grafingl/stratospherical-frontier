package com.Apothic0n.StratosphericalExpansion.frontier.client;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class IslandButtonArtTest {
    private int[] render(double time,double hover) {
        int[] pixels=new int[210*26];
        IslandButtonArt.draw((x,y,w,h,color)->{
            assertTrue(w>0 && h>0 && x>=-3 && x+w<=207 && y>=-3 && y+h<=23);
            for (int j=y;j<y+h;j++) Arrays.fill(pixels,(j+3)*210+x+3,(j+3)*210+x+w+3,color);
        },204,98,time,hover);
        return pixels;
    }

    @Test public void animationAndHoverStayWithinGlowMargin() {
        for(int i=0;i<80;i++) {
            double t=i/20.0;
            assertFalse(Arrays.equals(render(t,0),render(t,1)));
        }
        assertFalse(Arrays.equals(render(0,0),render(1,0)));
    }
}
