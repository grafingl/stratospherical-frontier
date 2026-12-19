package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierDimension;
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
import java.util.OptionalLong;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Where settings live on disk.
 * <ul>
 *     <li>{@code <world>/strato_frontier.json}: the settings of one world, written when it is created.</li>
 *     <li>{@code config/stratospherical/island_generation.json}: what a new world gets when no settings were picked
 *     on the creation screen, which is how dedicated servers are configured.</li>
 *     <li>{@code config/stratospherical/presets/}: presets saved from the settings screen.</li>
 *     <li>{@code config/stratospherical/export/island_generation.json}: settings exported from the screen to copy to
 *     a server.</li>
 * </ul>
 */
@EventBusSubscriber(modid = StratosphericalExpansion.MODID)
public final class SettingsFiles {
    public static final String WORLD_FILE = "strato_frontier.json";

    private SettingsFiles() {}

    public static Path configDirectory() {
        return FMLPaths.CONFIGDIR.get().resolve("stratospherical");
    }

    /** The settings file of new worlds on this game or server. */
    public static Path newWorldFile() {
        return configDirectory().resolve(IslandGenerationFile.FILE_NAME);
    }

    public static Path exportDirectory() {
        return configDirectory().resolve("export");
    }

    public static Path presetDirectory() {
        return configDirectory().resolve("presets");
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        FrontierSettings settings = settingsForWorld(event.getServer());
        ActiveSettings.set(settings);
        FrontierDimension.apply(event.getServer(), settings);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ActiveSettings.clear();
    }

    private static FrontierSettings settingsForWorld(MinecraftServer server) {
        Path worldFile = server.getWorldPath(LevelResource.ROOT).resolve(WORLD_FILE);
        if (Files.exists(worldFile)) {
            FrontierSettings stored = read(worldFile).orElseThrow(() -> new IllegalStateException(
                    "Cannot read the island settings in " + worldFile + ". Fix the file or restore it from a backup."));
            if (!stored.values().containsKey(FrontierParams.NETHER_ENABLED.id())) {
                // A world made before the Nether had islands: its Nether keeps generating as it did.
                stored = stored.with(FrontierParams.NETHER_ENABLED, 0);
                write(worldFile, stored);
            }
            return stored;
        }
        FrontierSettings settings;
        if (!server.getWorldData().overworldData().isInitialized()) {
            FrontierSettings picked = ActiveSettings.takePendingNewWorld();
            settings = picked != null ? picked : newWorldDefaults(server.getWorldData().worldGenOptions().seed());
        } else {
            // A world made before this mod was installed: keep its terrain seamless.
            settings = FrontierPresets.ORIGINAL.settings().with(FrontierParams.NETHER_ENABLED, 0);
        }
        write(worldFile, settings);
        return settings;
    }

    /**
     * Settings for a world created without the settings screen. The file is created with the balanced preset when it
     * is missing. A file tuned on another seed stops the world from being created instead of giving different terrain.
     */
    private static FrontierSettings newWorldDefaults(long worldSeed) {
        Path file = newWorldFile();
        if (!Files.exists(file)) {
            new IslandGenerationFile(FrontierPresets.BALANCED.settings(), OptionalLong.empty()).write(file);
            return FrontierPresets.BALANCED.settings();
        }
        IslandGenerationFile contents = IslandGenerationFile.read(file);
        if (contents.seed().isPresent() && contents.seed().getAsLong() != worldSeed) {
            throw new IslandGenerationFile.InvalidFileException(file, "seed", "the settings were made for seed "
                    + contents.seed().getAsLong() + " but the new world has seed " + worldSeed
                    + ". Put level-seed=" + contents.seed().getAsLong() + " into server.properties, delete the new world folder and start again,"
                    + " or remove the seed line from the file.");
        }
        return contents.settings();
    }

    /** What the new world file asks for, as a starting point for the settings screen; balanced when it is unusable. */
    public static FrontierSettings configuredNewWorldSettings() {
        Path file = newWorldFile();
        if (Files.exists(file)) {
            try {
                return IslandGenerationFile.read(file).settings();
            } catch (IslandGenerationFile.InvalidFileException ignored) {
                // The server-side read reports the problem when a world is created from it.
            }
        }
        return FrontierPresets.BALANCED.settings();
    }

    /** Writes the settings, and the seed if one was chosen, as a file for a server and returns where it went. */
    public static Path exportForServer(FrontierSettings settings, OptionalLong seed) {
        Path file = exportDirectory().resolve(IslandGenerationFile.FILE_NAME);
        new IslandGenerationFile(settings, seed).write(file);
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
