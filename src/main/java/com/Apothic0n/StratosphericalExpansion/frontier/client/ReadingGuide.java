package com.Apothic0n.StratosphericalExpansion.frontier.client;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/** Read the selected row without moving its slider. Keep the comparison if it fits. */
final class ReadingGuide {
    private ReadingGuide() {}

    static boolean draw(ParamList.Host host, ParamList list, GuiGraphics g, int mx, int my,
                        ScreenRectangle area, ParamComparison comparison, FrontierSettings settings, FrontierSettings base) {
        var mc = Minecraft.getInstance();
        var font = mc.font;
        var param = list.hoveredParam(mx, my);
        int anchor = my;
        if (mc.getLastInputType().isKeyboard() && list.isFocused()) {
            outer: for (var row : list.children()) {
                for (var child : row.children()) {
                    if (child instanceof AbstractWidget button && button.isFocused()) {
                        param = row.param();
                        anchor = button.getY() + 10;
                        break outer;
                    }
                }
            }
        }
        if (param == null) return false;
        host.focusParam(param);
        Component help = host.help(param);
        if (FrontierPresets.isNether(param)) {
            var variant = FrontierPresets.matchingNether(base).orElse(FrontierPresets.NETHER_CUSTOM);
            help = ParamHelp.of(param, param.translationKey(), host.label(param),
                    Component.translatable(param.descriptionKey()), settings,
                    Component.translatable(variant.translationKey()), host.resetValue(param));
        }
        int line = font.lineHeight + 1;
        int available = area.height() - 12;
        // Keep the live map at the bottom of the panel visible while adjusting values.
        if (area.width() >= 140 && !FrontierPresets.isNether(param)) {
            available -= Math.min(area.height() / 3, (area.width() - 4) * 9 / 16) + 6;
        }
        int w = Math.max(108, area.width() - 12);
        var lines = font.split(help, w);
        boolean floating = area.width() < 140 || lines.size() * line > available;
        int x = area.left() + 5, y = area.top() + 6;
        if (floating) {
            if (area.width() >= 140 && available >= 56) {
                g.fill(x-4,y-5,x+w+4,y+available+4,0xff211c16);
                comparison.render(g,font,x,y+4,w,Math.min(w/3,available-24),param,settings);
            }
            w = Math.min(386, (area.width() >= 140 ? area.left() : g.guiWidth()) - 22);
            lines = font.split(help, w);
            x = ((area.width() >= 140 ? area.left() : g.guiWidth()) - w) / 2;
            int above = anchor - area.top() - 19, below = area.bottom() - anchor - 19;
            available = Math.max(above, below);
            if (lines.size() * line > available) {
                w = g.guiWidth() - 18;
                lines = font.split(help, w);
                line = font.lineHeight;
                x = 9;
            }
            int h = lines.size() * line;
            // Leave the selected row visible even if neither side can fit the whole guide.
            if (h > available && above >= line && below >= line
                    && above / line + below / line >= lines.size()) {
                int first = Math.min(above / line, lines.size() - 1);
                int start = anchor - 15 - first * line;
                g.fill(x-4,start-4,x+w+4,anchor-12,0xff211c16);
                g.fill(x-4,anchor+12,x+w+4,anchor+19+h-first*line,0xff211c16);
                for (int i = 0; i < lines.size(); i++) {
                    int top = i < first ? start + i * line : anchor + 15 + (i-first) * line;
                    g.drawString(font, lines.get(i), x, top, 0xfff6ecd9);
                }
                return true;
            }
            if (area.width() < 140 && h + 42 <= available) h += Math.min(76, available - h);
            y = above > below ? anchor - 17 - h : anchor + 17;
            y = Math.max(6, Math.min(g.guiHeight() - h - 6, y));
            available = h;
        }
        int end = y + available;
        g.fill(x-4,y-5,x+w+4,end+4,0xff211c16);
        g.fill(x-4,y-5,x+w+4,y-3,0xff9ec95a);
        for (var part : lines) {
            g.drawString(font, part, x, y, 0xfff6ecd9);
            y += line;
        }
        int picture = Math.min(w/3, end-y-line-10);
        if (picture >= 20) comparison.render(g,font,x,y+5,w,picture,param,settings);
        return true;
    }
}
