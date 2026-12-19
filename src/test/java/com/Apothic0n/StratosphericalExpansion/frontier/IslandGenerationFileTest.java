package com.Apothic0n.StratosphericalExpansion.frontier;

import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierPresets;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.IslandGenerationFile;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class IslandGenerationFileTest {
    private static final String EMPTY = "{\"format_version\":1,\"overworld\":{\"settings\":{}},\"nether\":{\"settings\":{}}}";

    private static Path file(String json) throws IOException {
        Path file = Files.createTempFile("island_generation", ".json");
        file.toFile().deleteOnExit();
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file;
    }

    private static String values(boolean nether) {
        StringBuilder values = new StringBuilder();
        FrontierPresets.byId("archipelago").orElseThrow().settings().complete().values().forEach((id, value) -> {
            if (FrontierParams.byId(id).map(FrontierPresets::isNether).orElseThrow() == nether) {
                values.append(values.isEmpty() ? "" : ",").append('"').append(id).append("\":").append(value);
            }
        });
        return values.toString();
    }

    private static String archipelagoFile(String seedLine) {
        return "{\"format_version\":1," + seedLine + "\"overworld\":{\"preset\":\"archipelago\",\"settings\":{" + values(false)
                + "}},\"nether\":{\"preset\":\"nether_floating\",\"settings\":{" + values(true) + "}}}";
    }

    @Test
    public void readsEveryValueAndTheSeed() throws IOException {
        IslandGenerationFile read = IslandGenerationFile.read(file(archipelagoFile("\"seed\":\"-42\",")));
        assertEquals(FrontierPresets.byId("archipelago").orElseThrow().settings(), read.settings());
        assertEquals(-42L, read.seed().getAsLong());
        assertTrue(IslandGenerationFile.read(file(archipelagoFile(""))).seed().isEmpty());
    }

    @Test
    public void missingValuesUseTheBalancedDefaults() throws IOException {
        IslandGenerationFile read = IslandGenerationFile.read(file(EMPTY));
        assertEquals(FrontierParams.SPAWN_SIZE.defaultValue(), read.settings().get(FrontierParams.SPAWN_SIZE), 0);
    }

    private static void assertRejected(String json, String field) throws IOException {
        try {
            IslandGenerationFile.read(file(json));
            throw new AssertionError("accepted " + json);
        } catch (IslandGenerationFile.InvalidFileException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(field));
        }
    }

    @Test
    public void rejectsWhatCannotBeAppliedExactly() throws IOException {
        assertRejected("{\"format_version\":1,\"overworld\":", "not valid JSON");
        assertRejected("{\"overworld\":{\"settings\":{}}}", "\"format_version\"");
        assertRejected("{\"format_version\":2,\"overworld\":{\"settings\":{}}}", "not supported");
        assertRejected("{\"format_version\":1}", "\"overworld\"");
        assertRejected("{\"format_version\":1,\"overworld\":{\"settings\":{\"islands.spawn_size\":99999}}}", "\"overworld.settings.islands.spawn_size\"");
        assertRejected("{\"format_version\":1,\"overworld\":{\"settings\":{\"islands.nope\":1}}}", "not a parameter of the overworld");
        assertRejected("{\"format_version\":1,\"overworld\":{\"settings\":{\"nether.thickness\":20}},\"nether\":{\"settings\":{}}}", "not a parameter of the overworld");
        assertRejected("{\"format_version\":1,\"overworld\":{\"settings\":{}}}", "\"nether\"");
        assertRejected("{\"format_version\":1,\"overworld\":{\"settings\":{\"islands.spawn_size\":\"big\"}}}", "must be a number");
        assertRejected("{\"format_version\":1,\"seed\":\"abc\",\"overworld\":{\"settings\":{}}}", "\"seed\"");
    }
}
