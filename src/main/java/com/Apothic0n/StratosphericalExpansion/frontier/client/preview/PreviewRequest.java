package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

/**
 * One picture to compute: what to show, the view centre in world blocks, the blocks covered by one pixel, the
 * picture size, and for the cut the distance of the second window from spawn.
 */
public record PreviewRequest(PreviewMode mode, double centerX, double centerZ, double blocksPerPixel, int size, int sectionDistance) {
    public double worldX(int pixel) {
        return centerX + (pixel - size / 2.0) * blocksPerPixel;
    }

    public double worldZ(int pixel) {
        return centerZ + (pixel - size / 2.0) * blocksPerPixel;
    }
}
