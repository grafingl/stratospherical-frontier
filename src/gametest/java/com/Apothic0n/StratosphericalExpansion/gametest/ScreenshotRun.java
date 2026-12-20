package com.Apothic0n.StratosphericalExpansion.gametest;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.client.FrontierSettingsScreen;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.IslandTerrain;
import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherIslands;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Walks through the settings screen and a freshly created world in a real client without a human and saves
 * screenshots: every tab of the settings, every preview mode, a few GUI scales, then the world at several distances
 * from spawn and cuts through islands. Runs only with -Dstrato.screenshotRun=true; not part of the mod.
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID, value = Dist.CLIENT)
public final class ScreenshotRun {
    private static final boolean ENABLED = Boolean.getBoolean("strato.screenshotRun");
    private static final int TIMEOUT_TICKS = 20 * 60 * 25;
    private static final String PLAYER = "grafingl";

    private record Step(Predicate<Minecraft> ready, Consumer<Minecraft> action, int waitAfter) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final List<String> NOTES = new ArrayList<>();
    private static int wait;
    private static int ticks;
    private static boolean planned;
    private static CreateWorldScreen creation;
    private static BlockPos cutAt;
    private static int cutTop, cutBottom;

    private ScreenshotRun() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!planned) {
            planned = true;
            plan();
        }
        if (++ticks > TIMEOUT_TICKS) {
            note("FAIL: timed out with " + STEPS.size() + " steps left");
            finish(minecraft);
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        Step step = STEPS.peek();
        if (step == null) {
            finish(minecraft);
            return;
        }
        if (!step.ready().test(minecraft)) {
            return;
        }
        STEPS.poll();
        try {
            step.action().accept(minecraft);
        } catch (RuntimeException e) {
            note("FAIL: " + e);
            STEPS.clear();
        }
        wait = step.waitAfter();
    }

    private static void plan() {
        then(mc -> mc.screen instanceof TitleScreen && mc.getOverlay() == null, mc -> CreateWorldScreen.openFresh(mc, mc.screen), 60);
        then(mc -> mc.screen instanceof CreateWorldScreen, mc -> {
            creation = (CreateWorldScreen) mc.screen;
            creation.getUiState().setName("Stratospherical Frontier");
            creation.getUiState().setSeed("12345");
            selectTab(creation, 1);
        }, 20);
        shot("01_create_world");
        then(mc -> {
            mc.setScreen(new FrontierSettingsScreen(creation, creation.getUiState().getSettings()));
        }, 40);
        shot("02_presets");
        String[] tabs = {"03_islands", "04_height", "05_start", "06_bedrock", "07_ores", "08_other"};
        for (int i = 0; i < tabs.length; i++) {
            int tab = i + 1;
            then(mc -> selectTab(mc.screen, tab), 80);
            shot(tabs[i]);
        }
        then(mc -> clickCycle(mc.screen, "strato.button.advanced"), 20);
        then(mc -> selectTab(mc.screen, 1), 60);
        shot("09_islands_advanced");
        then(mc -> selectTab(mc.screen, 5), 60);
        shot("10_ores_advanced");
        then(mc -> selectTab(mc.screen, 7), 60);
        shot("19_nether");
        then(mc -> selectTab(mc.screen, 8), 100);
        shot("11_preview_top");
        String[][] modes = {{"strato.preview.mode.side", "12_preview_side"}, {"strato.preview.mode.section", "13_preview_section"}, {"strato.preview.mode.view_3d", "14_preview_3d"}};
        for (String[] mode : modes) {
            then(mc -> clickButton(mc.screen, mode[0]), 140);
            shot(mode[1]);
        }
        then(mc -> clickButton(mc.screen, "strato.preview.mode.top"), 20);
        // Balanced -> original -> huge continents, then round to balanced again.
        then(mc -> clickPresetCycle(mc.screen), 10);
        then(mc -> clickPresetCycle(mc.screen), 140);
        shot("15_preview_continents");
        for (int i = 0; i < 4; i++) {
            then(mc -> clickPresetCycle(mc.screen), 10);
        }
        for (int scale : new int[]{2, 4}) {
            then(mc -> {
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
            }, 60);
            then(mc -> selectTab(mc.screen, 1), 60);
            shot("16_islands_gui_scale_" + scale);
            then(mc -> selectTab(mc.screen, 0), 30);
            shot("17_presets_gui_scale_" + scale);
        }
        // The archipelago as a file for a server; the world test starts a dedicated server from it.
        then(mc -> {
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
            selectTab(mc.screen, 0);
            clickButton(mc.screen, "strato.preset.archipelago");
        }, 20);
        then(mc -> clickButton(mc.screen, "strato.button.server_file"), 10);
        shot("18_server_file");
        then(mc -> clickButton(mc.screen, "strato.preset.balanced"), 20);
        then(mc -> clickButton(mc.screen, "gui.done"), 20);
        then(mc -> mc.screen instanceof CreateWorldScreen, mc -> clickButton(mc.screen, "selectWorld.create"), 40);
        then(mc -> {
            if (mc.screen instanceof ConfirmScreen) {
                note("the experimental settings warning was shown");
                clickButton(mc.screen, "gui.yes");
            }
        }, 20);
        then(mc -> mc.level != null && mc.player != null && mc.getSingleplayerServer() != null, mc -> {
            mc.options.hideGui = true;
            command(mc, "gamerule doDaylightCycle false");
            command(mc, "gamerule doWeatherCycle false");
            command(mc, "gamerule doMobSpawning false");
            command(mc, "time set 6000");
            command(mc, "weather clear");
            command(mc, "gamemode spectator " + PLAYER);
            note("settings of the new world: " + ActiveSettings.get().toJson().replace('\n', ' '));
        }, 400);
        view("20_spawn", 0, 0, -90, 45, -90, -45, 20, 500);
        view("21_spawn_wide", 0, 0, -110, 90, -110, -45, 30, 700);
        view("22_at_1500_blocks", 1500, 0, -95, 55, -95, -45, 22, 700);
        view("23_at_4000_blocks", 4000, 0, -95, 55, -95, -45, 22, 700);
        view("24_at_8000_blocks", 8000, 0, -95, 55, -95, -45, 22, 700);
        view("25_heights_side", 2500, 0, 0, 70, -120, 0, 12, 700);
        cut("30_cut_spawn", 40, 40, false, false);
        cut("31_cut_far_8000", 8000, 0, false, false);
        cut("32_cut_low_island_bedrock", 0, 0, true, false);
        cut("33_low_island_xray", 0, 0, true, true);
        netherView("26_nether_start_island", 0, 0, -40, 18, -40);
        netherView("27_nether_at_1200_blocks", 1200, 0, -28, 14, -28);
    }

    /** Looks from an offset at the Nether island nearest to a point. */
    private static void netherView(String name, int x, int z, int dx, int dy, int dz) {
        then(mc -> {
            IntegratedServer server = mc.getSingleplayerServer();
            server.executeBlocking(() -> {
                NetherIslands islands = NetherReport.islandsOf(server.getLevel(Level.NETHER));
                if (islands == null) {
                    note(name + ": the Nether has no islands");
                    return;
                }
                NetherIslands.Column column = new NetherIslands.Column();
                for (int r = 0; r < 2000; r += 8) {
                    islands.fill(column, x + r, z);
                    if (column.shape > 0.8) {
                        command(mc, String.format("execute in minecraft:the_nether run tp %s %d %d %d -45 25",
                                PLAYER, x + r + dx, (int) column.top + dy, z + dz));
                        note(name + ": island at " + (x + r) + " " + (int) column.top + " " + z);
                        return;
                    }
                }
            });
        }, 700);
        shot(name);
    }

    /** Looks from an offset at the land nearest to a point. */
    private static void view(String name, int x, int z, int dx, int dy, int dz, float yaw, float pitch, int waitTicks) {
        then(mc -> onServer(mc, level -> {
            IslandTerrain terrain = FrontierWorlds.terrainOf(level.getChunkSource().randomState());
            BlockPos land = nearestLand(terrain, x, z);
            double top = terrain.column(land.getX(), land.getZ()).top;
            command(mc, String.format("tp %s %d %d %d %.1f %.1f", PLAYER, land.getX() + dx, (int) top + dy, land.getZ() + dz, yaw, pitch));
            note(name + ": land at " + land.getX() + " " + (int) top + " " + land.getZ());
        }), waitTicks);
        shot(name);
    }

    /**
     * Cuts away the front half of an island near a point (or of the nearest very low island) and looks at the cut, to
     * show stone, deepslate, ores and bedrock inside.
     */
    private static void cut(String name, int x, int z, boolean lowIsland, boolean xray) {
        then(mc -> onServer(mc, level -> {
            IslandTerrain terrain = FrontierWorlds.terrainOf(level.getChunkSource().randomState());
            BlockPos land = lowIsland ? nearestLowIsland(terrain) : nearestLand(terrain, x, z);
            if (land == null) {
                note(name + ": no very low island found");
                return;
            }
            IslandTerrain.Column column = terrain.column(land.getX(), land.getZ());
            cutTop = (int) column.top + 12;
            cutBottom = (int) column.bottom - 12;
            cutAt = land;
            command(mc, String.format("tp %s %d %d %d 0 0", PLAYER, land.getX(), (cutTop + cutBottom) / 2, land.getZ() - 34));
            note(name + ": cut at " + land.getX() + " " + land.getZ() + ", island " + cutBottom + ".." + cutTop);
        }), 400);
        then(mc -> {
            if (cutAt == null) return;
            for (int y = cutBottom; y <= cutTop; y += 8) {
                command(mc, String.format("fill %d %d %d %d %d %d air", cutAt.getX() - 30, y, cutAt.getZ() - 40, cutAt.getX() + 30, Math.min(cutTop, y + 7), cutAt.getZ() - 1));
            }
            if (xray) {
                // Take the rock away behind the cut so bedrock and ores show as they sit inside the island.
                for (String rock : new String[]{"deepslate", "stone", "tuff", "granite", "diorite", "andesite", "calcite", "dirt", "grass_block", "gravel"}) {
                    for (int y = cutBottom; y <= cutTop; y += 8) {
                        command(mc, String.format("fill %d %d %d %d %d %d air replace minecraft:%s", cutAt.getX() - 30, y, cutAt.getZ(), cutAt.getX() + 30, Math.min(cutTop, y + 7), cutAt.getZ() + 14, rock));
                    }
                }
            }
        }, 100);
        shot(name);
        then(mc -> cutAt = null, 1);
    }

    private static BlockPos nearestLand(IslandTerrain terrain, int x, int z) {
        for (int r = 0; r < 3000; r += 16) {
            for (int a = 0; a < Math.max(1, r / 8); a++) {
                double angle = 2 * Math.PI * a / Math.max(1, r / 8);
                int px = x + (int) (r * Math.cos(angle)), pz = z + (int) (r * Math.sin(angle));
                IslandTerrain.Column column = terrain.column(px, pz);
                if (column.isLand() && column.interior > 0.7 && column.top - column.bottom > 20) {
                    return new BlockPos(px, 0, pz);
                }
            }
        }
        return new BlockPos(x, 0, z);
    }

    private static BlockPos nearestLowIsland(IslandTerrain terrain) {
        int maxTop = (int) ActiveSettings.get().get(FrontierParams.BEDROCK_MAX_Y);
        for (int r = 0; r < 20000; r += 48) {
            for (int a = 0; a < 32; a++) {
                double angle = 2 * Math.PI * a / 32;
                int x = (int) (r * Math.cos(angle)), z = (int) (r * Math.sin(angle));
                IslandTerrain.Column column = terrain.column(x, z);
                if (column.isLand() && column.interior > 0.8 && column.top < maxTop - 6 && column.top - column.bottom > 24) {
                    return new BlockPos(x, 0, z);
                }
            }
        }
        return null;
    }

    private static void then(Consumer<Minecraft> action, int waitAfter) {
        STEPS.add(new Step(mc -> true, action, waitAfter));
    }

    private static void then(Predicate<Minecraft> ready, Consumer<Minecraft> action, int waitAfter) {
        STEPS.add(new Step(ready, action, waitAfter));
    }

    private static void shot(String name) {
        then(mc -> {
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> {});
            note("screenshot " + name + " (" + (mc.screen == null ? "world" : mc.screen.getClass().getSimpleName()) + ")");
        }, 5);
    }

    private static void onServer(Minecraft mc, Consumer<ServerLevel> action) {
        IntegratedServer server = mc.getSingleplayerServer();
        server.executeBlocking(() -> action.accept(server.overworld()));
    }

    private static void command(Minecraft mc, String command) {
        IntegratedServer server = mc.getSingleplayerServer();
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command));
    }

    private static void selectTab(Screen screen, int index) {
        for (Field field : allFields(screen.getClass())) {
            if (field.getType() == TabNavigationBar.class) {
                try {
                    field.setAccessible(true);
                    ((TabNavigationBar) field.get(screen)).selectTab(index, false);
                    return;
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("No tab bar on " + screen);
    }

    private static List<Field> allFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            fields.addAll(List.of(c.getDeclaredFields()));
        }
        return fields;
    }

    private static void clickButton(Screen screen, String translationKey) {
        widget(screen, translationKey, Button.class).onPress();
    }

    private static void clickCycle(Screen screen, String translationKey) {
        widget(screen, translationKey, CycleButton.class).onPress();
    }

    /** The preview's preset switch shows only the preset name, so it is found by its value. */
    private static void clickPresetCycle(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof CycleButton<?> button && button.getValue() instanceof FrontierPresets.Preset) {
                button.onPress();
                return;
            }
        }
        throw new IllegalStateException("No preset switch on " + screen.getClass().getSimpleName());
    }

    private static <T extends AbstractWidget> T widget(Screen screen, String translationKey, Class<T> type) {
        for (GuiEventListener child : screen.children()) {
            if (type.isInstance(child) && child instanceof AbstractWidget widget && mentions(widget, translationKey)) {
                return type.cast(child);
            }
        }
        throw new IllegalStateException("No " + translationKey + " widget on " + screen.getClass().getSimpleName());
    }

    private static boolean mentions(AbstractWidget widget, String key) {
        return widget.getMessage().getString().contains(Language.getInstance().getOrDefault(key));
    }

    private static void note(String line) {
        NOTES.add(line);
    }

    private static void finish(Minecraft minecraft) {
        try {
            Files.write(minecraft.gameDirectory.toPath().resolve("screenshot-run.txt"), NOTES, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        minecraft.stop();
    }
}
