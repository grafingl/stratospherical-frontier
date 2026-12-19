package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

/** The ways the preview shows the world. */
public enum PreviewMode {
    TOP, SIDE, SECTION, VIEW_3D;

    public String translationKey() {
        return "strato.preview.mode." + name().toLowerCase();
    }
}
