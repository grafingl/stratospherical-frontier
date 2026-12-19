package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

/**
 * The single island_generation.json file that carries generation settings from the creation screen to a server:
 * format version, mod version, preset name, every parameter and optionally the seed the settings were tuned on.
 * Reading is strict: a file that cannot be applied exactly is rejected with the field at fault.
 */
public record IslandGenerationFile(FrontierSettings overworld, OptionalLong seed) {
    public static final String FILE_NAME = "island_generation.json";
    public static final int FORMAT_VERSION = 1;
    private static final String CUSTOM_PRESET = "custom";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** A file that cannot be applied, with where and why. */
    public static final class InvalidFileException extends RuntimeException {
        public InvalidFileException(Path file, String field, String problem) {
            super("Island generation file " + file.toAbsolutePath() + (field.isEmpty() ? "" : ", field \"" + field + "\"") + ": " + problem);
        }
    }

    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("format_version", FORMAT_VERSION);
        root.addProperty("mod_version", modVersion());
        seed.ifPresent(value -> root.addProperty("seed", Long.toString(value)));
        JsonObject dimension = new JsonObject();
        dimension.addProperty("preset", FrontierPresets.matching(overworld).map(FrontierPresets.Preset::id).orElse(CUSTOM_PRESET));
        JsonObject values = new JsonObject();
        overworld.complete().values().forEach(values::addProperty);
        dimension.add("settings", values);
        root.add("overworld", dimension);
        return GSON.toJson(root);
    }

    public void write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, toJson(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file.toAbsolutePath(), e);
        }
    }

    public static IslandGenerationFile read(Path file) {
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new InvalidFileException(file, "", "cannot be read (" + e.getMessage() + ")");
        }
        JsonElement json;
        try {
            json = JsonParser.parseString(text);
        } catch (JsonParseException e) {
            throw new InvalidFileException(file, "", "is not valid JSON (" + e.getMessage() + ")");
        }
        if (!(json instanceof JsonObject root)) {
            throw new InvalidFileException(file, "", "must hold a JSON object");
        }
        int version = integer(file, root, "format_version");
        if (version != FORMAT_VERSION) {
            throw new InvalidFileException(file, "format_version", "version " + version + " is not supported, this mod reads version " + FORMAT_VERSION);
        }
        OptionalLong seed = OptionalLong.empty();
        if (root.has("seed")) {
            seed = OptionalLong.of(seedValue(file, root.get("seed")));
        }
        if (!(root.get("overworld") instanceof JsonObject dimension)) {
            throw new InvalidFileException(file, "overworld", "is missing or not an object");
        }
        if (!(dimension.get("settings") instanceof JsonObject values)) {
            throw new InvalidFileException(file, "overworld.settings", "is missing or not an object");
        }
        Map<String, Double> raw = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
            String field = "overworld.settings." + entry.getKey();
            FrontierParam param = FrontierParams.byId(entry.getKey())
                    .orElseThrow(() -> new InvalidFileException(file, field, "is not a parameter of this mod version"));
            if (!(entry.getValue() instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
                throw new InvalidFileException(file, field, "must be a number");
            }
            double value = primitive.getAsDouble();
            if (!param.isValid(value)) {
                throw new InvalidFileException(file, field, value + " is outside the allowed range " + param.min() + " to " + param.max());
            }
            raw.put(entry.getKey(), value);
        }
        return new IslandGenerationFile(FrontierSettings.of(raw), seed);
    }

    private static int integer(Path file, JsonObject root, String field) {
        if (!(root.get(field) instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
            throw new InvalidFileException(file, field, "is missing or not a number");
        }
        return primitive.getAsInt();
    }

    private static long seedValue(Path file, JsonElement element) {
        if (element instanceof JsonPrimitive primitive) {
            try {
                return Long.parseLong(primitive.getAsString().trim());
            } catch (NumberFormatException ignored) {
                // Reported below.
            }
        }
        throw new InvalidFileException(file, "seed", "must be a whole number written as a string, like \"12345\"");
    }

    private static String modVersion() {
        return ModList.get().getModContainerById(StratosphericalExpansion.MODID)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("");
    }
}
