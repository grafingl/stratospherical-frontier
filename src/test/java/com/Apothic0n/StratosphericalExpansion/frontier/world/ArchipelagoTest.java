package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class ArchipelagoTest {
    private static IslandTerrain world(long seed) {
        return new IslandTerrain(FrontierPresets.BALANCED.settings(),TestNoises.create(seed));
    }

    @Test public void actualDensityHasRingsFracturesAndEnclosedLakes() {
        var terrain = world(42);
        int rings=0, splits=0, hollows=0, fragments=0;
        var c = new IslandTerrain.Column();
        for (int x=-6000; x<6000; x+=16) for (int z=-6000; z<6000; z+=16) {
            terrain.fill(c,x,z);
            if (c.debris && c.isLand() && terrain.density(c,(c.bottom+c.top)/2)>0) fragments++;
            if (c.radial > 12) continue;
            if (c.form == IslandTerrain.Form.RING && !c.isLand() && !c.hasLower()) {
                boolean sides = true;
                for (int dx : new int[]{-72,72}) for (int dz : new int[]{-72,72})
                    sides &= terrain.column(x+dx,z).isLand() && terrain.column(x,z+dz).isLand();
                if (sides) rings++;
            }
            if (c.form == IslandTerrain.Form.SPLIT && !c.isLand()
                    && ((terrain.column(x+48,z).isLand() && terrain.column(x-48,z).isLand())
                    || (terrain.column(x,z+48).isLand() && terrain.column(x,z-48).isLand()))) splits++;
            if (c.cavern() && c.caveFloor < c.lake-2 && terrain.density(c,c.lake)<0
                    && terrain.density(c,c.caveFloor-4)>0 && terrain.density(c,c.caveRoof+4)>0) hollows++;
        }
        System.out.printf("Ring cores %d, split cores %d, enclosed basin samples %d, fragments %d%n",rings,splits,hollows,fragments);
        assertTrue(rings>10 && splits>10 && hollows>10 && fragments>10);
    }

    @Test public void bridgesRequireBothRockBanks() {
        var terrain = world(12345);
        int found = 0;
        for (int a=-30; a<30; a++) for (int b=-20; b<20; b++) {
            int row = b*96+48;
            var arch = StoneBridges.find(terrain,a*128+64,row,false);
            if (arch == null) continue;
            found++;
            assertTrue(arch.end()-arch.start() <= 88);
            assertTrue(terrain.column(arch.start(),row).isLand());
            assertTrue(terrain.column(arch.end(),row).isLand());
            assertEquals(arch.left(),arch.top(0),.001);
            assertEquals(arch.right(),arch.top(1),.001);
        }
        System.out.println("Bridge candidates "+found);
        assertTrue(found>0);
    }

    @Test public void companionIslandsDoNotNeedStructures() {
        int count = 0, deep = 0;
        for (int i=-50; i<50; i++) {
            var b = DungeonIsland.companion(i*320,0,42);
            if (b == null) continue;
            assertEquals(b,DungeonIsland.companion(i*320+319,319,42));
            assertTrue(b.minX()-DungeonIsland.MARGIN >= i*320 && b.maxX()+DungeonIsland.MARGIN < (i+1)*320);
            count++;
            if (b.maxY() < -15) deep++;
        }
        assertTrue(count>35 && count<85 && deep>5);
    }

    @Test public void villagesKeepHouseFoundations() {
        var house = new BoundingBox(0,40,0,8,47,10);
        var other = new BoundingBox(20,40,2,27,46,8);
        var list = List.of(house,other);
        assertFalse(VillageIslands.channel(list,house,4,3));
        assertFalse(VillageIslands.channel(list,house,21,5));
        assertTrue(VillageIslands.channel(list,house,-12,4));
    }

    @Test public void coolingAndMistLeavePoolColumnsAndShortFallsAlone() {
        int mist=0, cooled=0;
        for (int x=-400; x<400; x+=4) {
            int a=LongFalls.limit(42,x,0,false,50), b=LongFalls.limit(42,x,0,true,50);
            assertEquals(0,LongFalls.limit(42,x,0,true,100));
            assertTrue(a==0 || a>=60 && a<=92);
            assertTrue(b==0 || b>=44 && b<=76);
            if (a>0) mist++;
            if (b>0) cooled++;
            if (VoidFloor.pools(42,x,0,50)) assertEquals(0,a+b);
        }
        assertTrue(mist>5 && cooled>5);
    }
}
