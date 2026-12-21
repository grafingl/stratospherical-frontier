package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import javax.annotation.Nullable;

/**
 * A computed preview: ARGB pixels, the world height of the top row for vertical pictures, and the column heights
 * for the 3D view.
 */
public record PreviewImage(int width, int height, int[] pixels, PreviewRequest request, int topY, @Nullable float[] tops, @Nullable float[] bottoms,
                           @Nullable float[] lowerTops, @Nullable float[] lowerBottoms) {
    public PreviewImage(int width, int height, int[] pixels, PreviewRequest request, int topY) {
        this(width, height, pixels, request, topY, null, null, null, null);
    }
}
