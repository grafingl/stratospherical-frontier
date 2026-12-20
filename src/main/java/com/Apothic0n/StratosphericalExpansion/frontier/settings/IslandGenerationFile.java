package com.Apothic0n.StratosphericalExpansion.frontier.settings;

import com.Apothic0n.StratosphericalExpansion.StratosphericalExpansion;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * The single island_generation.json file that carries generation settings from the creation screen to a server:
 * format version, mod version, and for the overworld and the Nether the preset name and every parameter, plus
 * optionally the seed the settings were tuned on.
 * Reading is strict: a file that cannot be applied exactly is rejected with the field at fault.
 */
public record IslandGenerationFile(FrontierSettings settings, OptionalLong seed) {
    public static final String FILE_NAME = "island_generation.json";
    public static final int FORMAT_VERSION = 1;
    private static final String CUSTOM_PRESET = "custom";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Why a file cannot be applied. Each has an English text for logs and a translated one for the player. */
    public enum Problem {
        UNREADABLE("cannot be read (%s)"),
        NOT_JSON("is not valid JSON (%s)"),
        NOT_OBJECT("must hold a JSON object"),
        NOT_A_NUMBER("is missing or not a number"),
        UNSUPPORTED_VERSION("version %s is not supported, this mod reads version %s"),
        MISSING_SECTION("is missing or not an object"),
        UNKNOWN_PARAMETER("is not a parameter of the %s in this mod version"),
        OUT_OF_RANGE("%s is outside the allowed range %s to %s"),
        BAD_SEED("must be a whole number written as a string, like \"12345\""),
        SEED_MISMATCH("the settings were made for seed %s but the new world has seed %s."
                + " Put level-seed=%1$s into server.properties, delete the new world folder and start again, or remove the seed line from the file.");

        private final String english;

        Problem(String english) {
            this.english = english;
        }

        public String translationKey() {
            return "strato.error." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** A file that cannot be applied, with where and why. */
    public static final class InvalidFileException extends RuntimeException {
        private final String field;
        private final Problem problem;
        private final Object[] args;

        public InvalidFileException(Path file, String field, Problem problem, Object... args) {
            super("Island generation file " + file.toAbsolutePath() + (field.isEmpty() ? "" : ", field \"" + field + "\"") + ": "
                    + String.format(Locale.ROOT, problem.english, args));
            this.field = field;
            this.problem = problem;
            this.args = args;
        }

        /** What went wrong and what to fix, in the player's language. */
        public Component describe() {
            Object[] shown = new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                shown[i] = String.valueOf(args[i]);
            }
            Component reason = Component.translatable(problem.translationKey(), shown);
            return field.isEmpty() ? reason : Component.translatable("strato.error.field", field, reason);
        }
    }

    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("format_version", FORMAT_VERSION);
        root.addProperty("mod_version", modVersion());
        seed.ifPresent(value -> root.addProperty("seed", Long.toString(value)));
        FrontierSettings complete = settings.complete();
        root.add("overworld", section(FrontierPresets.matching(settings), complete.only(param -> !FrontierPresets.isNether(param))));
        root.add("nether", section(FrontierPresets.matchingNether(settings), complete.only(FrontierPresets::isNether)));
        return GSON.toJson(root);
    }

    private static JsonObject section(Optional<FrontierPresets.Preset> preset, FrontierSettings values) {
        JsonObject section = new JsonObject();
        section.addProperty("preset", preset.map(FrontierPresets.Preset::id).orElse(CUSTOM_PRESET));
        JsonObject json = new JsonObject();
        values.values().forEach(json::addProperty);
        section.add("settings", json);
        return section;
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
            throw new InvalidFileException(file, "", Problem.UNREADABLE, e.getMessage());
        }
        JsonElement json;
        try {
            json = JsonParser.parseString(text);
        } catch (JsonParseException e) {
            throw new InvalidFileException(file, "", Problem.NOT_JSON, e.getMessage());
        }
        if (!(json instanceof JsonObject root)) {
            throw new InvalidFileException(file, "", Problem.NOT_OBJECT);
        }
        int version = integer(file, root, "format_version");
        if (version != FORMAT_VERSION) {
            throw new InvalidFileException(file, "format_version", Problem.UNSUPPORTED_VERSION, version, FORMAT_VERSION);
        }
        OptionalLong seed = OptionalLong.empty();
        if (root.has("seed")) {
            seed = OptionalLong.of(seedValue(file, root.get("seed")));
        }
        Map<String, Double> raw = new LinkedHashMap<>();
        readSection(file, root, "overworld", false, raw);
        readSection(file, root, "nether", true, raw);
        return new IslandGenerationFile(FrontierSettings.of(raw), seed);
    }

    private static void readSection(Path file, JsonObject root, String name, boolean nether, Map<String, Double> raw) {
        if (!(root.get(name) instanceof JsonObject dimension)) {
            throw new InvalidFileException(file, name, Problem.MISSING_SECTION);
        }
        if (!(dimension.get("settings") instanceof JsonObject values)) {
            throw new InvalidFileException(file, name + ".settings", Problem.MISSING_SECTION);
        }
        for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
            String field = name + ".settings." + entry.getKey();
            FrontierParam param = FrontierParams.byId(entry.getKey())
                    .filter(found -> FrontierPresets.isNether(found) == nether)
                    .orElseThrow(() -> new InvalidFileException(file, field, Problem.UNKNOWN_PARAMETER, name));
            if (!(entry.getValue() instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
                throw new InvalidFileException(file, field, Problem.NOT_A_NUMBER);
            }
            double value = primitive.getAsDouble();
            if (!param.isValid(value)) {
                throw new InvalidFileException(file, field, Problem.OUT_OF_RANGE, value, param.min(), param.max());
            }
            raw.put(entry.getKey(), value);
        }
    }

    private static int integer(Path file, JsonObject root, String field) {
        if (!(root.get(field) instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
            throw new InvalidFileException(file, field, Problem.NOT_A_NUMBER);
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
        throw new InvalidFileException(file, "seed", Problem.BAD_SEED);
    }

    private static String modVersion() {
        return ModList.get().getModContainerById(StratosphericalExpansion.MODID)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("");
    }
}
