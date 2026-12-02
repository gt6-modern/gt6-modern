// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * #403: the multiblock part asset sets are snake_case.
 *
 * <p>Same rule as the multiblock main sets, applied to the other half of the S9 batch. These
 * twenty directories named {@code firebricks}, {@code metalwalldense},
 * {@code distillationtowerparts} and so on — concatenations that mirror the legacy
 * {@code NBT_TEXTURE} value rather than the resource-path rule.</p>
 */
class MultiblockPartsDirectoryConventionTest {
    /** The twenty sets. Only {@code coil} was already a single word. */
    private static final List<String> EXPECTED = List.of(
        "bedrock_drill",
        "centrifuge_parts",
        "coil",
        "crusher_wheels",
        "distillation_tower_parts",
        "electrolyzer_parts",
        "fire_bricks",
        "heat_acceptor",
        "lightning_rod",
        "metal_wall",
        "metal_wall_dense",
        "processor_control",
        "processor_conversion",
        "processor_logic",
        "processor_storage",
        "processor_versatile",
        "shredder_blades",
        "sluice_parts",
        "ventilation_unit",
        "wood_wall");

    private static final Pattern SNAKE_CASE = Pattern.compile("[a-z0-9]+(_[a-z0-9]+)*");

    @Test
    void theDirectorySetIsExactlyTheTwentySnakeCaseSets() throws IOException {
        Path directory = locateSetRoot();
        Assumptions.assumeTrue(directory != null, "multiblockparts resources not present");

        var actual = new TreeSet<String>();
        try (Stream<Path> entries = Files.list(directory)) {
            entries.filter(Files::isDirectory)
                .forEach(path -> actual.add(path.getFileName().toString()));
        }
        assertEquals(new TreeSet<>(EXPECTED), actual,
            "the multiblock part asset sets changed; update EXPECTED deliberately");
    }

    @Test
    void everyDirectoryNameIsSnakeCase() throws IOException {
        Path directory = locateSetRoot();
        Assumptions.assumeTrue(directory != null, "multiblockparts resources not present");

        try (Stream<Path> entries = Files.list(directory)) {
            entries.filter(Files::isDirectory).forEach(path -> {
                String name = path.getFileName().toString();
                assertTrue(SNAKE_CASE.matcher(name).matches(), "not snake_case: " + name);
            });
        }
    }

    private static Path locateSetRoot() {
        Path directory = Path.of("").toAbsolutePath();
        while (directory != null) {
            Path candidate = directory.resolve(
                "neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            directory = directory.getParent();
        }
        return null;
    }
}
