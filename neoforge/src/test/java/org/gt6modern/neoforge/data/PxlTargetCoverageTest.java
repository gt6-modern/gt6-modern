// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * D191/D193: the committed {@code targets.tsv} is the contract between the pixel
 * sources and the PNG artifacts, so it must stay total and one-to-one.
 *
 * <p>This exists because the source/artifact mapping was previously checked by
 * enumerating directories by hand, and two whole groups slipped through — the
 * nineteen non-{@code ring} {@code item/form_shape} PNGs and the four clay PNGs
 * that sit directly in {@code textures/block/} rather than in a subdirectory.</p>
 */
class PxlTargetCoverageTest {
    // Resolved on use, never in a static initializer: a missing checkout must surface as a
    // readable IllegalStateException from the test that needs it, not as an
    // ExceptionInInitializerError that hides the reason.
    private static volatile Path repoRoot;

    /**
     * Repository root: the build passes {@code gt6modern.repoRoot}; otherwise walk up to the
     * {@code settings.gradle} marker. The pinned {@code legacy-reference} submodule is not
     * required here, so an uninitialized submodule must not break the resolution.
     */
    private static Path repositoryRoot() {
        Path known = repoRoot;
        if (known != null) {
            return known;
        }
        String configured = System.getProperty("gt6modern.repoRoot");
        if (configured != null && !configured.isBlank()) {
            Path root = Path.of(configured).toAbsolutePath().normalize();
            if (Files.isDirectory(root.resolve("neoforge/src/main/pxl"))) {
                repoRoot = root;
                return root;
            }
            throw new IllegalStateException(
                "gt6modern.repoRoot=" + configured + " has no neoforge/src/main/pxl directory");
        }
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("settings.gradle"))) {
                repoRoot = current;
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate the gt6modern repository root above "
            + Path.of("").toAbsolutePath()
            + "; pass -Dgt6modern.repoRoot=<repository root> or run through Gradle");
    }

    private static Path pxlRoot() {
        return repositoryRoot().resolve("neoforge/src/main/pxl");
    }

    private static Path targetsFile() {
        return pxlRoot().resolve("targets.tsv");
    }

    private static Path textures() {
        return repositoryRoot().resolve("neoforge/src/main/resources/assets/gt6modern/textures");
    }

    private record Target(String name, String entry, String out) {
    }

    private static List<Target> targets() throws IOException {
        List<Target> targets = new ArrayList<>();
        for (String line : Files.readAllLines(targetsFile(), StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.charAt(0) == '#' || line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            assertTrue(fields.length >= 3, "malformed target row: " + line);
            targets.add(new Target(fields[0].trim(), fields[1].trim(), fields[2].trim()));
        }
        assertFalse(targets.isEmpty(), "targets.tsv is empty");
        return targets;
    }

    private static boolean isLegacy(String textureRelativePath) {
        for (String segment : textureRelativePath.split("/")) {
            if (segment.equals("legacy")) {
                return true;
            }
        }
        return false;
    }

    @Test
    void everyTargetNamesItsShapeAndResolvesToARealSourceAndArtifact() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Target target : targets()) {
            if (!Files.isRegularFile(pxlRoot().resolve(target.entry()))) {
                problems.add("missing source: " + target.entry());
            }
            if (!Files.isRegularFile(
                    repositoryRoot().resolve("neoforge/src/main/resources").resolve(target.out()))) {
                problems.add("missing artifact: " + target.out());
            }
            if (isLegacy(target.out()) || isLegacy(target.entry())) {
                problems.add("legacy path in the PXL pipeline: " + target.out());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void everyTargetHasExactlyOneArtifactAndOneName() throws IOException {
        Map<String, Integer> outCounts = new LinkedHashMap<>();
        Set<String> names = new LinkedHashSet<>();
        for (Target target : targets()) {
            outCounts.merge(target.out(), 1, Integer::sum);
            assertTrue(names.add(target.name()), "duplicate target name: " + target.name());
        }
        List<String> duplicated = outCounts.entrySet().stream()
            .filter(entry -> entry.getValue() > 1)
            .map(Map.Entry::getKey)
            .toList();
        assertTrue(duplicated.isEmpty(), "more than one target writes " + duplicated);
    }

    @Test
    void everyNonLegacyTextureHasExactlyOneTarget() throws IOException {
        Set<String> declared = new LinkedHashSet<>();
        for (Target target : targets()) {
            declared.add(target.out().replace("assets/gt6modern/textures/", ""));
        }
        Set<String> uncovered = new LinkedHashSet<>();
        try (Stream<Path> files = Files.walk(textures())) {
            files.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".png"))
                .forEach(path -> {
                    String relative = textures().relativize(path)
                        .toString().replace('\\', '/');
                    if (!isLegacy(relative) && !declared.contains(relative)) {
                        uncovered.add(relative);
                    }
                });
        }
        assertEquals(Set.of(), uncovered, "non-legacy textures without a PXL target");
    }
}
