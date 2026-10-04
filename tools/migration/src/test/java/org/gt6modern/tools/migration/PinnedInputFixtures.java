// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Shared helper for the pinned-input regressions: builds an isolated temp git
 * repository whose objects are reachable via a no-checkout shared clone of the
 * pinned legacy repo, and materializes only the requested pinned blobs as
 * working-tree files. Tests may then rewrite those bytes (LF, CRLF, dirty)
 * without ever mutating the real legacy checkout.
 */
final class PinnedInputFixtures {

    private PinnedInputFixtures() {
    }

    /** Copies {@code relativePaths} of the metadata root into {@code dest}. */
    static void copyMetadata(Path repoRoot, Path dest, List<String> relativePaths)
            throws IOException {
        for (String relative : relativePaths) {
            Path target = dest.resolve(relative);
            Files.createDirectories(target.getParent());
            Files.copy(repoRoot.resolve(relative), target);
        }
    }

    /**
     * Creates a shared, no-checkout clone of {@code legacyRoot} at {@code dest}
     * and writes only {@code blobPaths} from the pinned blob content at
     * {@code commit}. The clone shares objects with the source, so no checkout
     * of unrelated repository content occurs; git plumbing still resolves the
     * pinned blobs.
     */
    static void clonePinnedBlobs(Path legacyRoot, Path dest, String commit, List<String> blobPaths)
            throws IOException {
        Files.createDirectories(dest);
        run(dest, "clone", "-q", "--shared", "--no-checkout",
            legacyRoot.toAbsolutePath().toString(), ".");
        try (LegacyGitBlobDigests blobs = LegacyGitBlobDigests.open(legacyRoot)) {
            for (String relative : blobPaths) {
                Path target = dest.resolve(relative);
                Files.createDirectories(target.getParent());
                Files.write(target, blobs.content(commit, relative));
            }
        }
    }

    /** Renders {@code content} with {@code eol} line endings as UTF-8 bytes. */
    static byte[] withLineEndings(byte[] content, String eol) {
        String normalized = new String(content, StandardCharsets.UTF_8)
                .replace("\r\n", "\n").replace("\r", "\n");
        String rendered = "\r\n".equals(eol) ? normalized.replace("\n", "\r\n") : normalized;
        return rendered.getBytes(StandardCharsets.UTF_8);
    }

    private static String run(Path dir, String... args) throws IOException {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(dir.toFile());
        String nullDevice = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT)
                .contains("win") ? "NUL" : "/dev/null";
        pb.environment().put("GIT_CONFIG_GLOBAL", nullDevice);
        pb.environment().put("GIT_CONFIG_SYSTEM", nullDevice);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (process.waitFor() != 0) {
                throw new IOException("git " + String.join(" ", args) + " failed: " + output);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while running git", e);
        }
        return output.trim();
    }
}
