package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Where settings live on disk.
 * <ul>
 *     <li>{@code <world>/strato_frontier.json}: the settings of one world, written when it is created.</li>
 *     <li>{@code config/strato_frontier/new_world.json}: what a new world gets when no settings were picked on
 *     the creation screen, which is how dedicated servers are configured.</li>
 *     <li>{@code config/strato_frontier/presets/}: presets saved from the settings screen.</li>
 *     <li>{@code config/strato_frontier/server/new_world.json}: settings exported from the screen to copy to a server.</li>
 * </ul>
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class SettingsFiles {
    public static final String WORLD_FILE = "strato_frontier.json";
    private static final String NEW_WORLD_FILE = "new_world.json";
    /** Where the settings screen puts a new_world.json for a server, relative to the game folder. */
    public static final String SERVER_EXPORT_PATH = "config/strato_frontier/server/" + NEW_WORLD_FILE;

    private SettingsFiles() {}

    public static Path configDirectory() {
        return FMLPaths.CONFIGDIR.get().resolve("strato_frontier");
    }

    public static Path presetDirectory() {
        return configDirectory().resolve("presets");
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        ActiveSettings.set(settingsForWorld(event.getServer()));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ActiveSettings.clear();
    }

    private static FrontierSettings settingsForWorld(MinecraftServer server) {
        Path worldFile = server.getWorldPath(LevelResource.ROOT).resolve(WORLD_FILE);
        if (Files.exists(worldFile)) {
            return read(worldFile).orElseThrow(() -> new IllegalStateException(
                    "Cannot read the island settings in " + worldFile + ". Fix the file or restore it from a backup."));
        }
        FrontierSettings settings;
        if (!server.getWorldData().overworldData().isInitialized()) {
            FrontierSettings picked = ActiveSettings.takePendingNewWorld();
            settings = picked != null ? picked : newWorldDefaults();
        } else {
            // A world made before this mod version: keep its terrain seamless.
            settings = FrontierPresets.ORIGINAL.settings();
        }
        write(worldFile, settings);
        return settings;
    }

    /** Settings for worlds created without the settings screen. The file is created with the balanced preset. */
    public static FrontierSettings newWorldDefaults() {
        Path file = configDirectory().resolve(NEW_WORLD_FILE);
        if (!Files.exists(file)) {
            write(file, FrontierPresets.BALANCED.settings());
            return FrontierPresets.BALANCED.settings();
        }
        return read(file).orElseThrow(() -> new IllegalStateException(
                "Cannot read " + file + ". Fix the file or delete it to get the balanced preset back."));
    }

    /** Writes settings as the new world file of a server, under the game folder, and returns where it went. */
    public static Path exportForServer(FrontierSettings settings) {
        Path file = FMLPaths.GAMEDIR.get().resolve(SERVER_EXPORT_PATH);
        write(file, settings);
        return file;
    }

    public static Optional<FrontierSettings> read(Path file) {
        try {
            return FrontierSettings.fromJson(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public static void write(Path file, FrontierSettings settings) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, settings.toJson(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write the island settings to " + file, e);
        }
    }

    /** Presets the player saved, by name. */
    public static Map<String, FrontierSettings> userPresets() {
        Map<String, FrontierSettings> presets = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Path directory = presetDirectory();
        if (!Files.isDirectory(directory)) {
            return presets;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(files::add);
        } catch (IOException e) {
            return presets;
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            read(file).ifPresent(settings -> presets.put(name.substring(0, name.length() - 5), settings));
        }
        return presets;
    }

    public static void saveUserPreset(String name, FrontierSettings settings) {
        write(presetDirectory().resolve(safeFileName(name) + ".json"), settings);
    }

    public static void deleteUserPreset(String name) {
        try {
            Files.deleteIfExists(presetDirectory().resolve(safeFileName(name) + ".json"));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete the preset " + name, e);
        }
    }

    public static String safeFileName(String name) {
        String cleaned = name.trim().replaceAll("[^\\p{L}\\p{N} _.-]", "_");
        return cleaned.isEmpty() ? "preset" : cleaned;
    }
}
