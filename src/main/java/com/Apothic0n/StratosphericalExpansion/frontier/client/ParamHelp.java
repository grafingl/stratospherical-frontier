package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParam;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;

/**
 * The full explanation of a parameter, the same in its tooltip and in the panel beside the list: what it changes,
 * what lower and higher values (or off and on) do, its range, the value of the chosen world variant and the switch it
 * depends on.
 */
public final class ParamHelp {
    private ParamHelp() {}

    /**
     * @param key         translation key of the parameter's texts, which end in .less and .more, or .off and .on
     * @param presetTitle name of the chosen world variant
     * @param presetValue the value the reset button brings back
     * @param label       the full name, put first for tooltips; null where the name is shown separately
     */
    public static Component of(FrontierParam param, String key, @Nullable Component label, Component description,
                               FrontierSettings settings, Component presetTitle, double presetValue) {
        boolean toggle = param.kind() == FrontierParam.Kind.TOGGLE;
        MutableComponent text = Component.empty();
        if (label != null) {
            text.append(label.copy().withStyle(ChatFormatting.YELLOW)).append("\n");
        }
        text.append(description).append("\n")
                .append(Component.translatable(toggle ? "strato.help.off" : "strato.help.less",
                        Component.translatable(key + (toggle ? ".off" : ".less"))).withStyle(ChatFormatting.AQUA)).append("\n")
                .append(Component.translatable(toggle ? "strato.help.on" : "strato.help.more",
                        Component.translatable(key + (toggle ? ".on" : ".more"))).withStyle(ChatFormatting.GREEN));
        if (!toggle) {
            text.append("\n").append(Component.translatable("strato.help.range",
                    ValueFormat.withUnit(param, param.min()), ValueFormat.withUnit(param, param.max())).withStyle(ChatFormatting.GRAY));
        }
        text.append("\n").append(Component.translatable("strato.help.preset_value", presetTitle,
                ValueFormat.withUnit(param, presetValue)).withStyle(ChatFormatting.GRAY));
        FrontierParams.requires(param).ifPresent(needed -> {
            boolean on = settings.enabled(needed);
            if (needed == FrontierParams.MODE) {
                if (!on) {
                    text.append("\n").append(Component.translatable("strato.help.needs_islands").withStyle(ChatFormatting.RED));
                }
                return;
            }
            Component name = needed.id().startsWith(FrontierParams.MOD_ORE_PREFIX)
                    ? Component.translatable("strato.ore.custom_y")
                    : Component.translatable(needed.translationKey());
            text.append("\n").append(on
                    ? Component.translatable("strato.help.needs", name).withStyle(ChatFormatting.GRAY)
                    : Component.translatable("strato.help.needs_off", name).withStyle(ChatFormatting.RED));
        });
        return text;
    }
}
