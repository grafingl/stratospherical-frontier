package com.Apothic0n.StratosphericalExpansion.illustrations;

import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Draws a voxel scene with an orthographic camera into an image: every visible block face is filled with its
 * texture and lit by the sun, with a depth buffer.
 */
final class VoxelRenderer {
    private static final double[][] NORMALS = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final double[] SUN = normalize(new double[]{-0.45, 0.85, -0.3});
    private static final int SKY_TOP = 0x78A7FF, SKY_BOTTOM = 0xC3D9FF;

    private final int width, height;
    private final int[] pixels;
    private final double[] depth;
    private final double yaw, pitch;
    private double scale, centerX, centerY, centerZ;
    private final double[] right, up, forward;

    VoxelRenderer(int width, int height, double yawDegrees, double pitchDegrees) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
        this.depth = new double[width * height];
        this.yaw = Math.toRadians(yawDegrees);
        this.pitch = Math.toRadians(pitchDegrees);
        this.scale = 1;
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        right = new double[]{cy, 0, -sy};
        forward = new double[]{-sy * cp, -sp, -cy * cp};
        up = cross(right, forward);
        Arrays.fill(depth, Double.POSITIVE_INFINITY);
        for (int y = 0; y < height; y++) {
            int sky = mix(SKY_TOP, SKY_BOTTOM, y / (double) height);
            Arrays.fill(pixels, y * width, (y + 1) * width, 0xFF000000 | sky);
        }
    }

    /** Frames the solid part of the scene so it fills the picture, leaving a small border of sky. */
    void fit(VoxelScene scene, double fill) {
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        long count = 0;
        scale = 1;
        centerX = centerY = centerZ = 0;
        for (int x = 0; x < scene.sizeX; x += 2) {
            for (int z = 0; z < scene.sizeZ; z += 2) {
                for (int y = 0; y < scene.sizeY; y++) {
                    if (scene.get(x, y, z) == Materials.AIR) continue;
                    double wx = scene.originX + x * scene.step, wy = scene.worldY(y), wz = scene.originZ + z * scene.step;
                    double[] p = project(new double[]{wx, wy, wz});
                    minX = Math.min(minX, p[0]);
                    maxX = Math.max(maxX, p[0]);
                    minY = Math.min(minY, p[1]);
                    maxY = Math.max(maxY, p[1]);
                    count++;
                }
            }
        }
        if (count == 0) {
            return;
        }
        scale = Math.min(width * fill / (maxX - minX), height * fill / (maxY - minY));
        double midX = (minX + maxX) / 2 - width / 2.0, midY = (minY + maxY) / 2 - height / 2.0;
        // Shift the camera centre so the projected box is centred: move along the screen axes in world units.
        centerX = midX * right[0] - midY * up[0];
        centerY = midX * right[1] - midY * up[1];
        centerZ = midX * right[2] - midY * up[2];
    }

    void draw(VoxelScene scene) {
        for (int x = 0; x < scene.sizeX; x++) {
            for (int z = 0; z < scene.sizeZ; z++) {
                for (int y = 0; y < scene.sizeY; y++) {
                    byte block = scene.get(x, y, z);
                    if (block == Materials.AIR) continue;
                    for (int f = 0; f < 6; f++) {
                        double[] n = NORMALS[f];
                        if (dot(n, forward) >= 0) continue;
                        if (scene.get(x + (int) n[0], y + (int) n[1], z + (int) n[2]) != Materials.AIR
                                && scene.get(x + (int) n[0], y + (int) n[1], z + (int) n[2]) != Materials.LEAVES) continue;
                        face(scene, x, y, z, f, block);
                    }
                }
            }
        }
    }

    private void face(VoxelScene scene, int x, int y, int z, int f, byte block) {
        double s = scene.step;
        double bx = scene.originX + x * s, by = scene.worldY(y), bz = scene.originZ + z * s;
        double[] o, e1, e2;
        switch (f) {
            case 0 -> { o = new double[]{bx, by + s, bz}; e1 = new double[]{s, 0, 0}; e2 = new double[]{0, 0, s}; }
            case 1 -> { o = new double[]{bx, by, bz}; e1 = new double[]{s, 0, 0}; e2 = new double[]{0, 0, s}; }
            case 2 -> { o = new double[]{bx + s, by + s, bz}; e1 = new double[]{0, 0, s}; e2 = new double[]{0, -s, 0}; }
            case 3 -> { o = new double[]{bx, by + s, bz + s}; e1 = new double[]{0, 0, -s}; e2 = new double[]{0, -s, 0}; }
            case 4 -> { o = new double[]{bx + s, by + s, bz + s}; e1 = new double[]{-s, 0, 0}; e2 = new double[]{0, -s, 0}; }
            default -> { o = new double[]{bx, by + s, bz}; e1 = new double[]{s, 0, 0}; e2 = new double[]{0, -s, 0}; }
        }
        double[] p0 = project(o);
        double[] p1 = project(add(o, e1));
        double[] p2 = project(add(o, e2));
        double ax = p1[0] - p0[0], ay = p1[1] - p0[1], bxs = p2[0] - p0[0], bys = p2[1] - p0[1];
        double det = ax * bys - ay * bxs;
        if (Math.abs(det) < 1.0E-9) return;
        double minX = Math.min(Math.min(p0[0], p1[0]), Math.min(p2[0], p1[0] + bxs));
        double maxX = Math.max(Math.max(p0[0], p1[0]), Math.max(p2[0], p1[0] + bxs));
        double minY = Math.min(Math.min(p0[1], p1[1]), Math.min(p2[1], p1[1] + bys));
        double maxY = Math.max(Math.max(p0[1], p1[1]), Math.max(p2[1], p1[1] + bys));
        int textureFace = f == 0 ? 0 : f == 1 ? 2 : 1;
        double light = 0.55 + 0.45 * Math.max(0, dot(NORMALS[f], SUN));
        if (f == 1) light = 0.45;
        boolean small = Math.abs(det) < 9;
        int flat = small ? Materials.average(block, textureFace) : 0;
        for (int py = Math.max(0, (int) Math.floor(minY)); py <= Math.min(height - 1, (int) Math.ceil(maxY)); py++) {
            for (int px = Math.max(0, (int) Math.floor(minX)); px <= Math.min(width - 1, (int) Math.ceil(maxX)); px++) {
                double dx = px + 0.5 - p0[0], dy = py + 0.5 - p0[1];
                double u = (dx * bys - dy * bxs) / det;
                double v = (ax * dy - ay * dx) / det;
                if (u < -0.02 || v < -0.02 || u > 1.02 || v > 1.02) continue;
                double d = p0[2] + u * (p1[2] - p0[2]) + v * (p2[2] - p0[2]);
                int index = py * width + px;
                if (d >= depth[index]) continue;
                int color = small ? flat : Materials.sample(block, textureFace, clamp(u), clamp(v));
                if ((color >>> 24) < 128) continue;
                depth[index] = d;
                pixels[index] = shade(color, light);
            }
        }
    }

    private static int shade(int argb, double light) {
        int r = (int) Math.min(255, ((argb >> 16) & 0xFF) * light);
        int g = (int) Math.min(255, ((argb >> 8) & 0xFF) * light);
        int b = (int) Math.min(255, (argb & 0xFF) * light);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private double[] project(double[] p) {
        double x = p[0] - centerX, y = p[1] - centerY, z = p[2] - centerZ;
        double sx = x * right[0] + y * right[1] + z * right[2];
        double sy = x * up[0] + y * up[1] + z * up[2];
        double sz = x * forward[0] + y * forward[1] + z * forward[2];
        return new double[]{width / 2.0 + sx * scale, height / 2.0 - sy * scale, sz};
    }

    BufferedImage image() {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, width, height, pixels, 0, width);
        return image;
    }

    static int mix(int a, int b, double t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return r << 16 | g << 8 | bl;
    }

    private static double clamp(double t) {
        return Math.max(0, Math.min(0.999, t));
    }

    private static double[] add(double[] a, double[] b) {
        return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] normalize(double[] v) {
        double l = Math.sqrt(dot(v, v));
        return new double[]{v[0] / l, v[1] / l, v[2] / l};
    }
}
