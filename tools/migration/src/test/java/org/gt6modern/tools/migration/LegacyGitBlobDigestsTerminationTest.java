// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The close-path contract of {@link LegacyGitBlobDigests}: releasing the child
 * must release its handles too. Issue #372 saw @TempDir cleanup fail because
 * close() left a live git child holding the working directory, so these tests
 * assert the child is gone and the directory is deletable afterwards.
 */
class LegacyGitBlobDigestsTerminationTest {

    /** A child that stays alive until killed, so close() has something to terminate. */
    private static Process spawnSleeper(Path cwd) throws java.io.IOException {
        return new ProcessBuilder("java", "-XX:+UseSerialGC", "-Xshare:off",
            "-cp", System.getProperty("java.class.path"),
            LegacyGitBlobDigestsTerminationTest.class.getName() + "$Sleeper")
            .directory(cwd.toFile())
            .redirectErrorStream(true)
            .start();
    }

    /** Runs until killed; exists only to be a controllable child process. */
    public static final class Sleeper {
        public static void main(String[] args) throws InterruptedException {
            Thread.sleep(120_000L);
        }
    }

    @Test
    void closeKillsTheChildAndReleasesItsWorkingDirectory(@TempDir Path cwd) throws Exception {
        Process child = spawnSleeper(cwd);
        LegacyGitBlobDigests digests = LegacyGitBlobDigests.forTesting(child, cwd.toString());

        digests.close();

        assertFalse(child.isAlive(), "close() must not return while the child is alive");
        // The original defect: a live child holds its cwd, so deleting it fails on Windows.
        deleteRecursively(cwd);
        assertFalse(Files.exists(cwd), "the working directory must be deletable after close()");
    }

    @Test
    void closeIsIdempotentAndStillLeavesTheChildDead(@TempDir Path cwd) throws Exception {
        Process child = spawnSleeper(cwd);
        LegacyGitBlobDigests digests = LegacyGitBlobDigests.forTesting(child, cwd.toString());

        digests.close();
        digests.close();

        assertFalse(child.isAlive(), "a second close() must not resurrect the child");
        deleteRecursively(cwd);
        assertFalse(Files.exists(cwd), "the working directory stays deletable");
    }

    @Test
    void theSleeperChildIsActuallyAliveBeforeClose(@TempDir Path cwd) throws Exception {
        // Guards the two tests above: if the child died on its own, they would pass
        // without exercising termination at all.
        Process child = spawnSleeper(cwd);
        try {
            Thread.sleep(300L);
            assertTrue(child.isAlive(), "the fixture child must outlive the assertion window");
            assertNotNull(child.getOutputStream(), "the stdin pipe is open before close()");
        } finally {
            child.destroyForcibly();
            child.waitFor();
        }
    }

    private static void deleteRecursively(Path root) throws java.io.IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (java.io.IOException kept) {
                    throw new IllegalStateException("cannot delete " + path, kept);
                }
            });
        }
    }
}
