package com.Apothic0n.StratosphericalExpansion.frontier.world;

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

/** A single rocky landmass around the horizontal hull of an exposed underground complex. */
public final class DungeonIsland {
    // One block around the hull plus the maximum rim width (18 + 5 + 2).
    public static final int MARGIN = 26;
    private DungeonIsland() {}

    public static void generate(StructureManager manager, ChunkAccess chunk, IslandTerrain terrain, long seed) {
        var pos = chunk.getPos();
        var cursor = new BlockPos.MutableBlockPos();
        for (var start : manager.startsForStructure(pos, DungeonCover::underground)) {
            var boxes = start.getPieces().stream().map(StructurePiece::getBoundingBox).toList();
            if (boxes.isEmpty() || !exposed(boxes, terrain)) continue;
            var shape = new Shape(boxes, seed);
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    var span = shape.column(x, z, chunk.getMinBuildHeight(), chunk.getMaxBuildHeight());
                    if (span == null) continue;
                    for (int y = span.bottom; y <= span.top; y++) {
                        cursor.set(x, y, z);
                        if (chunk.getBlockState(cursor).is(Blocks.AIR)) {
                            chunk.setBlockState(cursor, (y < 0 ? Blocks.DEEPSLATE : Blocks.STONE)
                                    .defaultBlockState(), false);
                        }
                    }
                }
            }
        }
    }

    // Decide from the same world-space samples in every chunk, never from partial chunk contents.
    static boolean exposed(List<BoundingBox> boxes, IslandTerrain terrain) {
        int outside = 0;
        var col = new IslandTerrain.Column();
        for (var box : boxes) {
            var center = box.getCenter();
            terrain.fill(col, center.getX(), center.getZ());
            if (!col.isLand() || box.maxY() < col.bottom || box.minY() > col.top) outside++;
        }
        return outside * 2 >= boxes.size();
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
            var random = new java.util.Random(seed);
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
            double rim = 18 + 5*swell + 2*crag;
            if (d >= rim) return null;
            double t = Math.clamp(1 - d/rim, 0, 1);
            double core = Math.clamp(-d/18, 0, 1);
            double mid = (low + high)*.5;
            double cap = high - mid + 12 + 4*swell + 2*crag + 4*core;
            double keel = mid - low + 15 + 5*crag + 4*swell + core*(12 + 8*swell);
            // Compress the underside when the structure is very close to the world floor.
            double available = Math.max(0, low - minY - 1);
            keel = mid - low + Math.min(available, keel - (mid - low));
            int bottom = Math.max(minY, (int)Math.floor(mid - keel * Math.pow(t, .84)));
            int top = Math.min(maxY-1, (int)Math.ceil(mid + cap * Math.sqrt(t)));
            return bottom <= top ? new Span(bottom, top) : null;
        }
    }
}
