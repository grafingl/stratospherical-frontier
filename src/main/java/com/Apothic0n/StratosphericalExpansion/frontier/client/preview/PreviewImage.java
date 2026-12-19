package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import javax.annotation.Nullable;

/** A computed preview: ARGB pixels, plus the column heights for the 3D view. */
public record PreviewImage(int width, int height, int[] pixels, PreviewRequest request, @Nullable float[] tops, @Nullable float[] bottoms) {
    public PreviewImage(int width, int height, int[] pixels, PreviewRequest request) {
        this(width, height, pixels, request, null, null);
    }
}
