// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Test support for the D165 blob contract (issue #355): expected legacy
 * fingerprints are computed over the pinned revision's git blob content, never
 * over working-tree bytes, so tests pass identically on LF and CRLF checkouts.
 */
final class BlobDigestTestSupport {

    private BlobDigestTestSupport() {
    }

    static String legacyCommit(Path repoRoot) {
        try {
            return Files.readString(repoRoot.resolve("gradle.properties"), StandardCharsets.UTF_8)
                .lines()
                .filter(line -> line.startsWith("legacy_reference_commit="))
                .map(line -> line.substring("legacy_reference_commit=".length()).trim())
                .findFirst().orElseThrow();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** SHA-256 of the pinned blob content of {@code legacyRelativePath}. */
    static String legacyBlobSha256(Path repoRoot, String legacyRelativePath) {
        try (LegacyGitBlobDigests blobs =
                 LegacyGitBlobDigests.open(repoRoot.resolve("legacy-reference"))) {
            return blobs.sha256(legacyCommit(repoRoot), legacyRelativePath);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
