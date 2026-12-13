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

    // Mutation check, recorded because it changed what this file may claim: replacing
    // close() with `process.destroy()` leaves these three tests GREEN (Java's destroy()
    // is asynchronous, and the sleep/delete window is long enough for the child to die
    // anyway). The behaviour that actually distinguishes a fixed close() is the real
    // git-cat-file round trip in LegacyInventoryGeneratorTest, which fails 8/9 against
    // the pre-fix close(). These tests are kept as documentation of the close() contract,
    // NOT as the regression guard.
    @Test
    void closeKillsTheChildAndReleasesItsWorkingDirectory(@TempDir Path cwd) throws Exception {
        Process child = spawnSleeper(cwd);
        LegacyGitBlobDigests digests = LegacyGitBlobDigests.forTesting(child, cwd.toString());

        digests.close();

        // `destroy()` alone is asynchronous: the child is often still alive on the next
        // line, so assert the durable consequence instead — a surviving child keeps a
        // handle on its cwd and the directory cannot be removed on Windows.
        deleteRecursively(cwd);
        assertFalse(Files.exists(cwd),
            "the working directory must be deletable after close() (a live child holds it)");
        assertFalse(child.isAlive(), "close() must not leave a live child behind");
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