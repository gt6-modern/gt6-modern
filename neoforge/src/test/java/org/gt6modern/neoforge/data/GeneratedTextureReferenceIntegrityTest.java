// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guards that every {@code gt6modern:} texture id a generated model references either
 * exists in the packaged texture tree or belongs to a directory that is known not to be
 * imported yet.
 *
 * <p>A model naming a texture that is in no layer set renders as the missing-texture
 * checkerboard, and nothing else in the build catches it: datagen is stable, the models
 * are valid JSON, and the absent id only surfaces when a client loads the pack. The H03
 * S9 machine batches shipped several generator name mismatches this way (reactor-core
 * overlay faces, solar/absorber overlay front/back, the burning_* "side" face,
 * steam-engine overlay pipes, and the long item pipeline endpoint), each producing ids
 * that resolved nowhere.
 *
 * <p>{@link #KNOWN_UNIMPORTED_PREFIXES} is a pinned baseline, not an excuse: those nine
 * legacy directories were never imported (tracked by issue #377). Anything outside that
 * list that fails to resolve is a new defect and fails this test. When the import lands,
 * delete the corresponding prefix so the guard tightens automatically.
 *
 * <p>Only {@code gt6modern:} ids are checked, and only values inside a {@code textures}
 * object: vanilla references live in the vanilla jar, and {@code parent}/{@code model}
 * fields point at models rather than textures.
 */
class GeneratedTextureReferenceIntegrityTest {
    /** Texture roots of the two source sets, relative to the repository root. */
    private static final List<String> TEXTURE_ROOTS = List.of(
        "neoforge/src/main/resources/assets/gt6modern/textures",
        "neoforge/src/generated/resources/assets/gt6modern/textures");

    /** Roots whose JSON may reference a texture. */
    private static final List<String> MODEL_ROOTS = List.of(
        "neoforge/src/generated/resources/assets/gt6modern/models",
        "neoforge/src/generated/resources/assets/gt6modern/blockstates");

    /**
     * Texture-id prefixes that resolve to nothing because the legacy directory was never
     * imported into this module. Pinned from issue #377; each entry must be deleted once
     * its assets land.
     */
    private static final List<String> KNOWN_UNIMPORTED_PREFIXES = List.of(
        "block/machine/endergarbage/bin/",
        "block/machine/extenders/inv/",
        "block/machine/extenders/inv_tank/",
        "block/machine/extenders/tank/",
        "block/machine/extenders/universal/",
        "block/machine/extenders/bridge_inv/",
        "block/machine/extenders/bridge_inv_tank/",
        "block/machine/extenders/bridge_tank/",
        "block/machine/extenders/bridge_universal/");

    private static final String MOD_PREFIX = "gt6modern:";

    /** Build-provided absolute repository root; see neoforge/build.gradle. */
    private static final String REPO_ROOT_PROPERTY = "gt6modern.repoRoot";

    @Test
    void everyReferencedTextureExistsOrIsAKnownUnimportedDirectory() throws IOException {
        Path repoRoot = repoRoot();
        TreeSet<String> available = new TreeSet<>();
        for (String root : TEXTURE_ROOTS) {
            Path base = repoRoot.resolve(root);
            for (Path file : filesUnder(base, ".png")) {
                String relative = base.relativize(file).toString().replace('\\', '/');
                available.add(relative.substring(0, relative.length() - 4));
            }
        }
        assertTrue(!available.isEmpty(), "no textures found under " + TEXTURE_ROOTS);

        TreeSet<String> unexplained = new TreeSet<>();
        int references = 0;
        for (String root : MODEL_ROOTS) {
            Path base = repoRoot.resolve(root);
            for (Path file : filesUnder(base, ".json")) {
                JsonElement parsed;
                try {
                    parsed = JsonParser.parseString(Files.readString(file));
                } catch (RuntimeException exception) {
                    continue;
                }
                for (String textureId : textureValues(parsed)) {
                    if (!textureId.startsWith(MOD_PREFIX)) {
                        continue;
                    }
                    references++;
                    String wanted = textureId.substring(MOD_PREFIX.length());
                    if (available.contains(wanted) || isKnownUnimported(wanted)) {
                        continue;
                    }
                    unexplained.add(root + "/" + base.relativize(file) + " -> " + textureId);
                }
            }
        }
        assertTrue(references > 0, "no gt6modern texture references found to check");
        assertEquals(List.of(), List.copyOf(unexplained),
            "generated models reference textures that exist in no layer set and are not in the "
                + "pinned unimported baseline (issue #377)");
    }

    private static boolean isKnownUnimported(String wanted) {
        for (String prefix : KNOWN_UNIMPORTED_PREFIXES) {
            if (wanted.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** String values inside every {@code textures} object, nested at any depth. */
    private static List<String> textureValues(JsonElement element) {
        List<String> found = new ArrayList<>();
        collect(element, found);
        return found;
    }

    private static void collect(JsonElement element, List<String> found) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                collect(child, found);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
            if ("textures".equals(entry.getKey()) && entry.getValue().isJsonObject()) {
                for (Map.Entry<String, JsonElement> texture : entry.getValue().getAsJsonObject().entrySet()) {
                    JsonElement value = texture.getValue();
                    if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                        found.add(value.getAsString());
                    }
                }
            } else {
                collect(entry.getValue(), found);
            }
        }
    }

    private static List<Path> filesUnder(Path base, String suffix) throws IOException {
        if (!Files.isDirectory(base)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(base)) {
            return walk.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(suffix))
                .toList();
        }
    }

    /** Same resolution as {@code ResourcePathLowercaseTest.repoRoot()}. */
    private static Path repoRoot() {
        String provided = System.getProperty(REPO_ROOT_PROPERTY);
        if (provided != null) {
            if (provided.isBlank()) {
                throw new IllegalStateException(REPO_ROOT_PROPERTY + " is set but blank");
            }
            Path root = Path.of(provided).toAbsolutePath();
            if (!isRepositoryRoot(root)) {
                throw new IllegalStateException(
                    REPO_ROOT_PROPERTY + " does not point at the repository root: " + provided);
            }
            return root;
        }
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (isRepositoryRoot(dir)) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("repository root not found from the working directory");
    }

    /** True when the directory is this repository: both modules and the first texture root. */
    private static boolean isRepositoryRoot(Path dir) {
        return Files.isDirectory(dir.resolve("core"))
            && Files.isDirectory(dir.resolve("neoforge"))
            && Files.isDirectory(dir.resolve(TEXTURE_ROOTS.get(0)));
    }
}
