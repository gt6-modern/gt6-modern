// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Referential integrity between the generated blockstates and the generated models.
 *
 * <p>Two failure shapes motivated this (#300, #482): a blockstate naming a model that does not
 * exist, which the client renders as the missing-model cube; and a model that is written but
 * never named, which is dead output that still has to be reviewed and shipped. Both are
 * invisible to a test that only checks the generator ran.
 *
 * <p>Only {@code gt6modern:} references are resolved here — vanilla model paths live in the
 * Minecraft jar, which these unit tests do not open.</p>
 */
class GeneratedModelReferenceIntegrityTest {
    private static final String MOD = "gt6modern";
    private static final Path GENERATED = locateGeneratedRoot();

    private static Path locateGeneratedRoot() {
        Path directory = Path.of("").toAbsolutePath();
        while (directory != null) {
            Path candidate = directory.resolve("neoforge/src/generated/resources/assets/" + MOD);
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            directory = directory.getParent();
        }
        return null;
    }

    @Test
    void everyGeneratedModelReferenceResolves() throws IOException {
        Assumptions.assumeTrue(GENERATED != null, "generated resources not present");
        List<String> dangling = new ArrayList<>();
        for (Path blockstate : jsonFiles(GENERATED.resolve("blockstates")).toList()) {
            for (String model : modelReferences(blockstate)) {
                if (!model.startsWith(MOD + ":")) {
                    continue; // vanilla paths are not ours to resolve
                }
                String path = model.substring(MOD.length() + 1);
                if (!Files.isRegularFile(GENERATED.resolve("models").resolve(path + ".json"))) {
                    dangling.add(relative(blockstate) + " -> " + model);
                }
            }
        }
        assertTrue(dangling.isEmpty(),
            "blockstates name models that do not exist: " + dangling.subList(0, Math.min(5, dangling.size())));
    }

    /**
     * The four tree/placeable block models this change removed. Their blockstates always named
     * {@code gt6modern:block/tree/…} directly, so nothing could ever load them.
     */
    @Test
    void theTreePlaceableBlockModelsAreNoLongerWritten() {
        Assumptions.assumeTrue(GENERATED != null, "generated resources not present");
        for (String id : List.of("32736", "32760", "32761", "32762")) {
            Path model = GENERATED.resolve("models/block/machine/placeable/" + id + ".json");
            assertFalse(Files.isRegularFile(model),
                "dead block model came back: models/block/machine/placeable/" + id + ".json");
        }
    }

    /**
     * Every block model under {@code machine/placeable} must be named by a blockstate or by an
     * item model. This is the general form of the check above, scoped to the directory that has
     * already drifted once.
     */
    @Test
    void machinePlaceableBlockModelsAreAllReferenced() throws IOException {
        Assumptions.assumeTrue(GENERATED != null, "generated resources not present");
        Path directory = GENERATED.resolve("models/block/machine/placeable");
        Assumptions.assumeTrue(Files.isDirectory(directory), "no placeable models generated");

        var referenced = new TreeSet<String>();
        try (Stream<Path> files = Files.walk(GENERATED)) {
            files.filter(path -> path.toString().endsWith(".json")).forEach(path -> {
                try {
                    referenced.addAll(modelReferences(path));
                } catch (IOException exception) {
                    throw new java.io.UncheckedIOException(exception);
                }
            });
        }

        List<String> orphans = new ArrayList<>();
        try (Stream<Path> models = Files.list(directory)) {
            models.filter(path -> path.toString().endsWith(".json")).forEach(path -> {
                // A model id is its path under models/, so block/machine/placeable/1850 — the
                // block/ segment is part of the id and must not be stripped.
                String id = relative(path).replaceFirst("^models/", "");
                id = id.substring(0, id.length() - ".json".length());
                if (!referenced.contains(MOD + ":" + id)) {
                    orphans.add(relative(path));
                }
            });
        }
        assertTrue(orphans.isEmpty(), "generated block models nothing names: " + orphans);
    }

    private static Stream<Path> jsonFiles(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return Stream.empty();
        }
        return Files.walk(root).filter(path -> path.toString().endsWith(".json"));
    }

    /** Every {@code model} value in a blockstate variant, or an item model's {@code parent}. */
    private static List<String> modelReferences(Path file) throws IOException {
        JsonObject root = JsonParser.parseString(
            Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> references = new ArrayList<>();
        for (String key : List.of("model", "parent")) {
            JsonElement element = root.get(key);
            if (element != null && element.isJsonPrimitive()) {
                references.add(element.getAsString());
            }
        }
        JsonElement variants = root.get("variants");
        if (variants != null && variants.isJsonObject()) {
            for (var variant : variants.getAsJsonObject().entrySet()) {
                JsonElement model = variant.getValue().getAsJsonObject().get("model");
                if (model != null && model.isJsonPrimitive()) {
                    references.add(model.getAsString());
                }
            }
        }
        JsonElement multipart = root.get("multipart");
        if (multipart != null && multipart.isJsonArray()) {
            for (JsonElement part : multipart.getAsJsonArray()) {
                JsonObject apply = part.getAsJsonObject().getAsJsonObject("apply");
                if (apply != null) {
                    JsonElement model = apply.get("model");
                    if (model != null && model.isJsonPrimitive()) {
                        references.add(model.getAsString());
                    }
                }
            }
        }
        return references;
    }

    private static String relative(Path file) {
        return GENERATED.relativize(file).toString().replace('\\', '/');
    }
}
