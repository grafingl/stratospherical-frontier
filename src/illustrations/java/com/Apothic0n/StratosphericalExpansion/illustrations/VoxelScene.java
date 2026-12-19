package com.Apothic0n.StratosphericalExpansion.illustrations;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;

/**
 * A block grid filled from the island terrain, at one voxel per {@code step} blocks, with surface blocks, layers and
 * simple trees. Only used to draw the settings screen illustrations.
 */
final class VoxelScene {
    final int sizeX, sizeY, sizeZ;
    final double originX, originZ, step;
    final int minY;
    final byte[] blocks;

    VoxelScene(int sizeX, int sizeY, int sizeZ, double originX, double originZ, int minY, double step) {
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.originX = originX;
        this.originZ = originZ;
        this.minY = minY;
        this.step = step;
        this.blocks = new byte[sizeX * sizeY * sizeZ];
    }

    byte get(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sizeX || y >= sizeY || z >= sizeZ) return Materials.AIR;
        return blocks[(x * sizeZ + z) * sizeY + y];
    }

    void set(int x, int y, int z, byte block) {
        if (x < 0 || y < 0 || z < 0 || x >= sizeX || y >= sizeY || z >= sizeZ) return;
        blocks[(x * sizeZ + z) * sizeY + y] = block;
    }

    double worldY(int y) {
        return minY + y * step;
    }

    /** Fills the grid from the terrain density, with grass, dirt, stone and deepslate layers and optional trees. */
    static VoxelScene fromTerrain(IslandTerrain terrain, double centerX, double centerZ, int blocksAcross, int minY, int maxY, double step, double treeChance) {
        int size = (int) Math.ceil(blocksAcross / step);
        int sizeY = (int) Math.ceil((maxY - minY) / step);
        VoxelScene scene = new VoxelScene(size, sizeY, size, centerX - blocksAcross / 2.0, centerZ - blocksAcross / 2.0, minY, step);
        IslandTerrain.Column column = new IslandTerrain.Column();
        boolean[] solid = new boolean[sizeY];
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                terrain.fill(column, scene.originX + x * step, scene.originZ + z * step);
                if (column.presence < -0.5) continue;
                for (int y = 0; y < sizeY; y++) {
                    solid[y] = terrain.density(column, scene.worldY(y)) > 0;
                }
                int depth = 0;
                for (int y = sizeY - 1; y >= 0; y--) {
                    if (!solid[y]) {
                        depth = 0;
                        continue;
                    }
                    double wy = scene.worldY(y);
                    byte block;
                    double blocksDeep = depth * step;
                    if (depth == 0) block = wy > 165 ? Materials.SNOW : Materials.GRASS;
                    else if (blocksDeep < 3) block = Materials.DIRT;
                    else block = wy < 32 ? Materials.DEEPSLATE : Materials.STONE;
                    scene.set(x, y, z, block);
                    depth++;
                }
                if (treeChance > 0 && column.interior > 0.6 && hash(x, z) < treeChance) {
                    scene.plantTree(x, z);
                }
            }
        }
        return scene;
    }

    private void plantTree(int x, int z) {
        int top = -1;
        for (int y = sizeY - 1; y >= 0; y--) {
            if (get(x, y, z) != Materials.AIR) {
                top = y;
                break;
            }
        }
        if (top < 0 || get(x, top, z) != Materials.GRASS) return;
        int height = (int) Math.max(2, Math.round((4 + hash(z, x) * 3) / step));
        for (int i = 1; i <= height; i++) set(x, top + i, z, Materials.LOG);
        int radius = (int) Math.max(1, Math.round(2.4 / step));
        int cy = top + height;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy * 2 + dz * dz <= radius * radius + 1 && get(x + dx, cy + dy, z + dz) == Materials.AIR) {
                        set(x + dx, cy + dy, z + dz, Materials.LEAVES);
                    }
                }
            }
        }
    }

    static double hash(int a, int b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return ((h ^ (h >>> 33)) >>> 11) * 0x1.0p-53;
    }
}
