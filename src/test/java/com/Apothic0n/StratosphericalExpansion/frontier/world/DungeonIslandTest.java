package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.TestNoises;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class DungeonIslandTest {
    private static final List<BoundingBox> PIECES = List.of(
            new BoundingBox(-40,-31,-2,31,-27,2),
            new BoundingBox(29,-33,1,33,-26,60));

    @Test public void spansInsideBendAndLeavesNoSeams() {
        for (long seed : new long[]{1,42,12345,-987654321}) {
            var a = new DungeonIsland.Shape(PIECES, seed);
            var b = new DungeonIsland.Shape(PIECES.reversed(), seed);
            assertNotNull(a.column(1,23,-64,320));
            for (int x=-68;x<=62;x++) for (int z=-30;z<=88;z++) {
                var span = a.column(x,z,-64,320);
                assertEquals(span,b.column(x,z,-64,320));
                if (span == null) continue;
                assertTrue(x>=-40-DungeonIsland.MARGIN && x<=33+DungeonIsland.MARGIN);
                assertTrue(z>=-2-DungeonIsland.MARGIN && z<=60+DungeonIsland.MARGIN);
                assertTrue(span.bottom()>=-64 && span.top()<320);
            }
            for (var box : PIECES) {
                for (int x=box.minX(); x<=box.maxX(); x++) for (int z=box.minZ(); z<=box.maxZ(); z++) {
                    var span = a.column(x,z,-64,320);
                    assertTrue(span.bottom() <= box.minY()-6 && span.top() >= box.maxY()+6);
                }
            }
        }
    }

    @Test public void worldFloorAndSeedVariation() {
        var low = List.of(new BoundingBox(-10,-62,-10,10,-55,10));
        var a = new DungeonIsland.Shape(low, 42);
        var b = new DungeonIsland.Shape(low, 790);
        int changes = 0;
        for (int x=-10;x<=10;x++) {
            var span = a.column(x,0,-64,320);
            assertTrue(span.bottom()>=-64 && span.bottom() < -62);
            if (!span.equals(b.column(x,0,-64,320))) changes++;
        }
        assertTrue(changes > 0);
    }

    @Test public void leavesEmbeddedRoomsAlone() {
        var terrain = new IslandTerrain(FrontierPresets.BALANCED.settings(),TestNoises.create(42));
        var col = terrain.column(0,0);
        int y = (int)((col.top + col.bottom)/2);
        assertFalse(DungeonIsland.exposed(List.of(new BoundingBox(-3,y,-3,3,y+4,3)),terrain));
        int low = (int)col.bottom-15;
        assertTrue(DungeonIsland.exposed(List.of(new BoundingBox(-3,low,-3,3,low+4,3)),terrain));
    }
}
