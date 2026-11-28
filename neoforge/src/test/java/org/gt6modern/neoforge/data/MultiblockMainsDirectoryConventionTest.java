// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * #403: the multiblock main asset sets are snake_case.
 *
 * <p>These twelve directories used to follow the legacy {@code NBT_TEXTURE} spelling
 * ({@code largeheatexchanger}, {@code bedrockdrill}, …), which contradicts the resource-path
 * rule in {@code AGENTS.md}. They were renamed; this pins the result so a later batch cannot
 * quietly reintroduce a concatenated name, and so the set itself is explicit rather than
 * whatever happens to be on disk.</p>
 */
class MultiblockMainsDirectoryConventionTest {
    /** The twelve sets, all snake_case. crucible and vondagraagg are single words. */
    private static final List<String> EXPECTED = List.of(
        "bedrock_drill",
        "crucible",
        "gas_turbine",
        "large_boiler",
        "large_dynamo",
        "large_heat_exchanger",
        "large_turbine",
        "lightning_rod",
        "logistics_core",
        "tank_metal",
        "tank_wood",
        "vondagraagg");

    private static final Pattern SNAKE_CASE = Pattern.compile("[a-z0-9]+(_[a-z0-9]+)*");

    @Test
    void theDirectorySetIsExactlyTheTwelveSnakeCaseSets() throws IOException {
        Path directory = locateSetRoot();
        Assumptions.assumeTrue(directory != null, "multiblockmains resources not present");

        var actual = new TreeSet<String>();
        try (Stream<Path> entries = Files.list(directory)) {
            entries.filter(Files::isDirectory)
                .forEach(path -> actual.add(path.getFileName().toString()));
        }
        assertEquals(new TreeSet<>(EXPECTED), actual,
            "the multiblock main asset sets changed; update EXPECTED deliberately");
    }

    @Test
    void everyDirectoryNameIsSnakeCase() throws IOException {
        Path directory = locateSetRoot();
        Assumptions.assumeTrue(directory != null, "multiblockmains resources not present");

        try (Stream<Path> entries = Files.list(directory)) {
            entries.filter(Files::isDirectory).forEach(path -> {
                String name = path.getFileName().toString();
                assertTrue(SNAKE_CASE.matcher(name).matches(),
                    "not snake_case: " + name);
            });
        }
    }

    private static Path locateSetRoot() {
        Path directory = Path.of("").toAbsolutePath();
        while (directory != null) {
            Path candidate = directory.resolve(
                "neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            directory = directory.getParent();
        }
        return null;
    }
}
