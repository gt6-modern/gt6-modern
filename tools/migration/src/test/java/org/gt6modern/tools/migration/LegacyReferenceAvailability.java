package org.gt6modern.tools.migration;

import org.junit.jupiter.api.Assumptions;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Skips tests that re-read the read-only legacy-reference sources when those
 * sources are not available (e.g. CI without submodule checkout, see
 * docs/reference/DECISIONS.md D129). Tests verifying only tracked generated artifacts
 * must NOT use this guard.
 */
public final class LegacyReferenceAvailability {

    public static void assumePresent() {
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot")).toAbsolutePath();
        Assumptions.assumeTrue(Files.isDirectory(repoRoot.resolve("legacy-reference/src")),
            () -> "legacy-reference sources not present under " + repoRoot
                + "; skipping legacy re-derivation test");
    }

    private LegacyReferenceAvailability() {
    }
}
