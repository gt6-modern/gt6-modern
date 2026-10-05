// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Regression lock for issue #367: a resource path that resolves through a
 * {@code ResourceLocation} must be all lowercase. A {@code ResourceLocation}
 * may contain only lowercase letters, digits, underscores, dots and hyphens
 * (paths may additionally contain forward slashes); uppercase is illegal and
 * throws {@code ResourceLocationException: Non [a-z0-9/._-] character in path
 * of location}. See AGENTS.md "Resource paths and form names".
 *
 * <p>The defect this locks: {@code textures/block/machine/placeables/plateGem}
 * was imported with the legacy capitalisation, and
 * {@code MachineBlockAssetsProvider} fed that segment into a model texture id,
 * so {@code placeables/plate_gem/...} resolved on a case-insensitive filesystem
 * and failed on Linux servers and case-sensitive CI. The check therefore scans
 * paths RELATIVE to the resource root; matching the absolute path would be
 * polluted by the drive letter and the user name.
 *
 * <p>The check is fail-closed. A declared root that is missing fails the test
 * instead of being silently skipped, and a scan that found no files at all also
 * fails, so a green result cannot be vacuous: it certifies that every declared
 * root was present and non-empty. (A silently skipped root was how this check
 * could previously pass while inspecting nothing.)
 */
class ResourcePathLowercaseTest {
    /** Resource roots whose relative paths become ResourceLocation paths. */
    private static final List<String> RESOURCE_ROOTS = List.of(
        "neoforge/src/main/resources/assets",
        "neoforge/src/main/resources/data",
        "neoforge/src/generated/resources/assets",
        "neoforge/src/generated/resources/data");

    @Test
    void everyResourcePathIsLowercase() throws IOException {
        Path repoRoot = repoRoot();
        List<String> offenders = new ArrayList<>();
        List<String> missingRoots = new ArrayList<>();
        int scanned = 0;
        for (String root : RESOURCE_ROOTS) {
            Path base = repoRoot.resolve(root);
            if (!Files.isDirectory(base)) {
                missingRoots.add(root);
                continue;
            }
            try (Stream<Path> walk = Files.walk(base)) {
                for (Path file : walk.filter(Files::isRegularFile).toList()) {
                    scanned++;
                    String relative = base.relativize(file).toString().replace('\\', '/');
                    String lowered = relative.toLowerCase(Locale.ROOT);
                    if (!relative.equals(lowered)) {
                        offenders.add(root + "/" + relative);
                    }
                }
            }
        }
        assertTrue(missingRoots.isEmpty(),
            "declared resource roots are missing, so the lowercase check would silently "
                + "cover less than it claims (issue #367): " + missingRoots);
        assertTrue(scanned > 0,
            "the lowercase check scanned no files, so a passing result would be vacuous; "
                + "resource roots were: " + RESOURCE_ROOTS);
        assertTrue(offenders.isEmpty(),
            "resource paths must be lowercase (issue #367); uppercase breaks ResourceLocation "
                + "resolution on case-sensitive filesystems. Offenders: " + offenders);
    }

    /**
     * Walks up from the working directory until the repository root is found.
     * Tests may run from the module directory, so the root is located by the
     * presence of both module directories rather than assumed.
     */
    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("core")) && Files.isDirectory(dir.resolve("neoforge"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("repository root not found from the working directory");
    }
}
