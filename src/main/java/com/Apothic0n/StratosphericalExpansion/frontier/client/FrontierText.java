package com.Apothic0n.StratosphericalExpansion.frontier.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/** Local bitmap lettering with vanilla fallback for missing characters. */
final class FrontierText {
    private static final ResourceLocation FONT=ResourceLocation.fromNamespaceAndPath("strato","frontier");
    private FrontierText() {}

    static MutableComponent pixel(Component text) {
        return text.copy().withStyle(style -> style.withFont(FONT));
    }
}
