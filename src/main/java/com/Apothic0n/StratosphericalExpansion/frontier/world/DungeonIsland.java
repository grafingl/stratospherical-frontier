package com.Apothic0n.StratosphericalExpansion.frontier.world;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import static com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams.*;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A single vegetated landmass around the horizontal hull of an exposed underground complex. */
public final class DungeonIsland {
    // One block around the hull plus the maximum rim width (29 + 9 + 4).
    public static final int MARGIN = 43;
    private DungeonIsland() {}

    public static void generate(StructureManager manager, ChunkAccess chunk, IslandTerrain terrain, long seed) {
        var pos = chunk.getPos();
        if (ActiveSettings.get().enabled(DUNGEON_COVER)) for (var start : manager.startsForStructure(pos, s -> DungeonCover.underground(manager,s))) {
            var style=YungTerrain.style(manager,start.getStructure());
            var boxes = start.getPieces().stream().map(p->YungTerrain.envelope(style,p.getBoundingBox(),chunk.getMaxBuildHeight())).toList();
            if (!boxes.isEmpty() && exposed(boxes, terrain)) {
                build(chunk, new Shape(boxes, seed), seed);
            }
        }
        if(ActiveSettings.get().enabled(Y_SURFACE)) YungTerrain.foundations(manager,chunk);
        // Each candidate fits inside its 320-block cell, including the widest rim.
        var wild = companion(pos.getMiddleBlockX(), pos.getMiddleBlockZ(), seed);
        if (wild != null && wild.intersects(pos.getMinBlockX() - MARGIN, pos.getMinBlockZ() - MARGIN,
                pos.getMaxBlockX() + MARGIN, pos.getMaxBlockZ() + MARGIN)) {
            build(chunk, new Shape(List.of(wild), seed), seed);
        }
    }

    static BoundingBox companion(int x, int z, long seed) {
        int gx = Math.floorDiv(x, 320), gz = Math.floorDiv(z, 320);
        var random = new java.util.Random(seed ^ gx * 341873128712L ^ gz * 132897987541L);
        if (random.nextInt(100) >= ActiveSettings.get().get(LOW_ISLANDS)) return null;
        int cx = gx * 320 + 105 + random.nextInt(110);
        int cz = gz * 320 + 105 + random.nextInt(110);
        int rx = 10 + random.nextInt(46), rz = 10 + random.nextInt(46);
        int y = -54 + random.nextInt(71);
        return new BoundingBox(cx-rx, y, cz-rz, cx+rx, y + 6 + random.nextInt(13), cz+rz);
    }

    private static void build(ChunkAccess chunk, Shape shape, long seed) {
        var pos = chunk.getPos();
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                var span = shape.column(x, z, chunk.getMinBuildHeight(), chunk.getMaxBuildHeight());
                if (span == null) continue;
                for (int y = span.bottom; y <= span.top; y++) {
                    cursor.set(x, y, z);
                    if (chunk.getBlockState(cursor).isAir()) {
                        chunk.setBlockState(cursor, (y < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState(), false);
                    }
                }
                if (ActiveSettings.get().enabled(DUNGEON_SOIL) && span.top - span.bottom > 6 && chunk.getBlockState(cursor.above()).isAir()) {
                    IslandLife.soil(chunk, x, span.top, z, seed, false);
                }
            }
        }
    }

    // Test corners and centres. A single exposed wing can give away the whole complex.
    static boolean exposed(List<BoundingBox> boxes, IslandTerrain terrain) {
        var col = new IslandTerrain.Column();
        for (var b : boxes) {
            for (int x : new int[]{b.minX()-3, b.getCenter().getX(), b.maxX()+3}) {
                for (int z : new int[]{b.minZ()-3, b.getCenter().getZ(), b.maxZ()+3}) {
                    terrain.fill(col,x,z);
                    if (terrain.density(col,b.minY()-4) <= 0 || terrain.density(col,b.maxY()+5) <= 0
                            || terrain.density(col,b.getCenter().getY()) <= 0) return true;
                }
            }
        }
        return false;
    }

    record Span(int bottom, int top) {}
    private record Point(int x, int z) {}

    static final class Shape {
        private final List<Point> hull;
        private final int low, high;
        private final double phase, offset;

        Shape(List<BoundingBox> boxes, long seed) {
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
            var corners = new ArrayList<Point>();
            for (var b : boxes) {
                min = Math.min(min, b.minY());
                max = Math.max(max, b.maxY());
                for (int x : new int[]{b.minX()-1, b.maxX()+1})
                    for (int z : new int[]{b.minZ()-1, b.maxZ()+1}) corners.add(new Point(x, z));
            }
            low = min;
            high = max;
            var random = new java.util.Random(seed ^ min * 341873128712L ^ max * 132897987541L);
            phase = random.nextDouble() * Math.TAU;
            offset = random.nextDouble() * Math.TAU;
            corners.sort(Comparator.comparingInt(Point::x).thenComparingInt(Point::z));
            var points = corners.stream().distinct().toList();
            hull = new ArrayList<>();
            appendSide(points);
            appendSide(points.reversed());
        }

        private void appendSide(List<Point> points) {
            int start = hull.size();
            for (Point p : points) {
                while (hull.size() >= start + 2) {
                    Point a = hull.get(hull.size()-2), b = hull.getLast();
                    if ((long)(b.x-a.x)*(p.z-a.z) > (long)(b.z-a.z)*(p.x-a.x)) break;
                    hull.removeLast();
                }
                hull.add(p);
            }
            hull.removeLast();
        }

        // Negative inside the hull. Rounded outer corners and a continuous rim across chunk borders.
        private double distance(int x, int z) {
            double nearest = Double.POSITIVE_INFINITY;
            boolean inside = true;
            Point a = hull.getLast();
            for (Point b : hull) {
                double dx = b.x-a.x, dz = b.z-a.z, px = x-a.x, pz = z-a.z;
                if (dx*pz < dz*px) inside = false;
                double t = Math.clamp((px*dx+pz*dz)/(dx*dx+dz*dz), 0, 1);
                px -= t*dx;
                pz -= t*dz;
                nearest = Math.min(nearest, px*px+pz*pz);
                a = b;
            }
            return (inside ? -1 : 1) * Math.sqrt(nearest);
        }

        Span column(int x, int z, int minY, int maxY) {
            double d = distance(x,z);
            double swell = Math.sin(x*.103 + z*.071 + phase) * Math.cos(z*.152 - x*.041 + offset);
            double crag = Math.sin(x*.39 - z*.23 + offset) * Math.cos(z*.47 + phase);
            double rim = 29 + 9*swell + 4*crag;
            if (d >= rim) return null;
            double t = Math.clamp(1 - d/rim, 0, 1);
            double core = Math.clamp(-d/18, 0, 1);
            double mid = (low + high)*.5;
            double cap = high - mid + 17 + 3*swell + crag + 4*core + 2*Math.sin(x*.044 + z*.06 + phase);
            double keel = mid - low + 15 + 5*crag + 4*swell + core*(12 + 8*swell);
            // Compress the underside when the structure is very close to the world floor.
            double available = Math.max(0, low - minY - 1) * (.78 + .13*swell + .09*crag);
            keel = mid - low + Math.min(available, keel - (mid - low));
            int bottom = Math.max(minY, (int)Math.floor(mid - keel * Math.pow(t, .84)));
            int top = Math.min(maxY-1, (int)Math.ceil(mid + cap * Math.sqrt(t)));
            return bottom <= top ? new Span(bottom, top) : null;
        }
    }
}
