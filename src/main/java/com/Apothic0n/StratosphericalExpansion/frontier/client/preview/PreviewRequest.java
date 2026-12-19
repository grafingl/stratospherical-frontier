package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

/**
 * One picture to compute: what to show, the view centre in world blocks, the blocks covered by one pixel, the
 * picture size in pixels, and for the cut the distance of the second window from spawn.
 */
public record PreviewRequest(PreviewMode mode, double centerX, double centerZ, double blocksPerPixel, int width, int height, int sectionDistance) {
    public double worldX(int pixel) {
        return centerX + (pixel - width / 2.0) * blocksPerPixel;
    }

    public double worldZ(int pixel) {
        return centerZ + (pixel - height / 2.0) * blocksPerPixel;
    }
}
