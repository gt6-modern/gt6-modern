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
 * <p>The check is fail-closed per declared root. A root that is missing fails
 * the test instead of being silently skipped, and a root that exists but holds
 * no files also fails, so a green result cannot be vacuous: it certifies that
 * every declared root was present and non-empty. (A silently skipped root, and
 * a global "scanned something" count that let one empty root hide behind three
 * populated ones, were how this check could previously pass while covering less
 * than it claimed.)
 */
class ResourcePathLowercaseTest {
    /** Build-provided absolute repository root; see neoforge/build.gradle. */
    private static final String REPO_ROOT_PROPERTY = "gt6modern.repoRoot";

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
        List<String> emptyRoots = new ArrayList<>();
        for (String root : RESOURCE_ROOTS) {
            Path base = repoRoot.resolve(root);
            if (!Files.isDirectory(base)) {
                missingRoots.add(root);
                continue;
            }
            int scannedInRoot = 0;
            try (Stream<Path> walk = Files.walk(base)) {
                for (Path file : walk.filter(Files::isRegularFile).toList()) {
                    scannedInRoot++;
                    String relative = base.relativize(file).toString().replace('\\', '/');
                    String lowered = relative.toLowerCase(Locale.ROOT);
                    if (!relative.equals(lowered)) {
                        offenders.add(root + "/" + relative);
                    }
                }
            }
            if (scannedInRoot == 0) {
                emptyRoots.add(root);
            }
        }
        assertTrue(missingRoots.isEmpty(),
            "declared resource roots are missing, so the lowercase check would silently "
                + "cover less than it claims (issue #367): " + missingRoots);
        assertTrue(emptyRoots.isEmpty(),
            "declared resource roots hold no files, so their coverage would be vacuous "
                + "(issue #367): " + emptyRoots);
        assertTrue(offenders.isEmpty(),
            "resource paths must be lowercase (issue #367); uppercase breaks ResourceLocation "
                + "resolution on case-sensitive filesystems. Offenders: " + offenders);
    }

    /**
     * Resolves the repository root. The build already hands the absolute root to
     * every NeoForge test as {@value #REPO_ROOT_PROPERTY} (see
     * {@code neoforge/build.gradle}), which is the convention the other
     * resource-reading tests use, so prefer it and fail closed if it is set but
     * wrong: a set-but-blank or unreadable value is treated as an error, not as
     * "unset", so a CI that exports an empty variable cannot silently fall back.
     * Only a genuinely absent property (an IDE run outside Gradle) falls back to
     * walking up from the working directory, and that result is accepted only
     * when it also holds a declared resource root, so a shadow directory with
     * bare {@code core}/ + {@code neoforge}/ directories cannot be mistaken for
     * the root while the declared roots are missing from it.
     */
    private static Path repoRoot() {
        String provided = System.getProperty(REPO_ROOT_PROPERTY);
        if (provided != null) {
            if (provided.isBlank()) {
                throw new IllegalStateException(REPO_ROOT_PROPERTY + " is set but blank");
            }
            Path root;
            try {
                root = Path.of(provided).toAbsolutePath();
            } catch (java.nio.file.InvalidPathException exception) {
                throw new IllegalStateException(
                    REPO_ROOT_PROPERTY + " is not a usable path: " + provided, exception);
            }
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

    /** True when the directory is this repository: both modules and a declared root present. */
    private static boolean isRepositoryRoot(Path dir) {
        return Files.isDirectory(dir.resolve("core"))
            && Files.isDirectory(dir.resolve("neoforge"))
            && Files.isDirectory(dir.resolve(RESOURCE_ROOTS.get(0)));
    }
}
