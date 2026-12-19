package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import javax.annotation.Nullable;

/**
 * The settings of the world the running server generates. Only one world runs at a time, so this is set
 * before the levels are created and cleared when the server stops. Settings picked on the world creation
 * screen wait here until the new world's server starts.
 */
public final class ActiveSettings {
    private static volatile FrontierSettings active = FrontierPresets.ORIGINAL.settings();
    @Nullable
    private static volatile FrontierSettings pendingNewWorld;

    private ActiveSettings() {}

    public static FrontierSettings get() {
        return active;
    }

    static void set(FrontierSettings settings) {
        active = settings;
    }

    static void clear() {
        active = FrontierPresets.ORIGINAL.settings();
    }

    /** Settings chosen on the world creation screen for the world about to be created. */
    public static void setPendingNewWorld(@Nullable FrontierSettings settings) {
        pendingNewWorld = settings;
    }

    @Nullable
    public static FrontierSettings pendingNewWorld() {
        return pendingNewWorld;
    }

    @Nullable
    static FrontierSettings takePendingNewWorld() {
        FrontierSettings settings = pendingNewWorld;
        pendingNewWorld = null;
        return settings;
    }
}
