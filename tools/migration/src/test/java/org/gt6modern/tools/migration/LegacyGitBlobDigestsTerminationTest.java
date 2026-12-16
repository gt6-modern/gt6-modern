// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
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
        return new ProcessBuilder(javaExecutable(), "-XX:+UseSerialGC", "-Xshare:off",
            "-cp", sleeperClasspath(),
            LegacyGitBlobDigestsTerminationTest.class.getName() + "$Sleeper")
            .directory(cwd.toFile())
            .redirectErrorStream(true)
            .start();
    }

    /** The test output that actually contains Sleeper; Gradle's worker classpath is not java.class.path. */
    private static String sleeperClasspath() {
        try {
            return Path.of(LegacyGitBlobDigestsTerminationTest.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).toString();
        } catch (java.net.URISyntaxException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** The JVM that is running this test, not whatever `java` happens to be first on PATH. */
    private static String javaExecutable() {
        String name = System.getProperty("os.name", "").toLowerCase().startsWith("win")
            ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", name).toString();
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

    /** destroy() is a no-op here; only destroyForcibly() ends the child. */
    private static final class StubbornProcess extends Process {
        private final ByteArrayOutputStream sink = new ByteArrayOutputStream();
        private final ByteArrayInputStream source = new ByteArrayInputStream(new byte[0]);
        volatile boolean alive = true;
        volatile boolean destroyCalled;
        volatile boolean forcedCalled;

        @Override public OutputStream getOutputStream() { return sink; }
        @Override public InputStream getInputStream() { return source; }
        @Override public InputStream getErrorStream() { return source; }
        @Override public int exitValue() {
            if (alive) throw new IllegalThreadStateException();
            return 0;
        }
        @Override public boolean isAlive() { return alive; }
        @Override public void destroy() { destroyCalled = true; }
        @Override public Process destroyForcibly() { forcedCalled = true; alive = false; return this; }

        @Override public int waitFor() throws InterruptedException {
            while (alive) Thread.sleep(5);
            return 0;
        }

        @Override public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
            long deadline = System.nanoTime() + unit.toNanos(timeout);
            while (alive && System.nanoTime() < deadline) Thread.sleep(5);
            return !alive;
        }
    }

    @Test
    void aChildThatSurvivesTheDeadlineIsReportedAfterTheFullWait() {
        StubbornProcess child = new StubbornProcess();
        long start = System.nanoTime();
        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ofMillis(150)));
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertTrue(elapsedMs >= 130, "must wait for the whole deadline before reporting, was " + elapsedMs);
        assertTrue(failure.getMessage().contains("survived"), failure.getMessage());
        assertTrue(child.isAlive(), "the report is about a child that is still alive");
    }

    @Test
    void repeatedInterruptsDoNotEndTheWaitEarlyAndTheFlagIsRestored() throws Exception {
        StubbornProcess child = new StubbornProcess();
        Thread target = Thread.currentThread();
        AtomicBoolean stop = new AtomicBoolean();
        Thread interrupter = new Thread(() -> {
            while (!stop.get()) {
                try {
                    Thread.sleep(40);
                } catch (InterruptedException e) {
                    return;
                }
                target.interrupt();
            }
        }, "repeated-interrupter");
        interrupter.setDaemon(true);
        interrupter.start();
        long start = System.nanoTime();
        try {
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ofMillis(500)));
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            assertTrue(elapsedMs >= 450, "an interrupt must not end the wait early, waited " + elapsedMs);
            assertTrue(failure.getMessage().contains("survived"), failure.getMessage());
            assertTrue(Thread.currentThread().isInterrupted(),
                "the interrupt status must be restored once the wait is over");
            assertTrue(Thread.interrupted(), "clear the restored flag before returning to the pool");
        } finally {
            stop.set(true);
            boolean joined = false;
            while (!joined) {
                try {
                    interrupter.join();
                    joined = true;
                } catch (InterruptedException stillShuttingDown) {
                    // keep joining until the interrupter has actually stopped
                }
            }
            Thread.interrupted();
        }
    }

    @Test
    void closeEscalatesToDestroyForciblyWhenDestroyAloneDoesNotEndTheChild() throws Exception {
        StubbornProcess child = new StubbornProcess();
        LegacyGitBlobDigests digests = LegacyGitBlobDigests.forTesting(child, "unused");
        long start = System.nanoTime();
        digests.close();
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertTrue(child.destroyCalled, "close() calls destroy() first");
        assertTrue(child.forcedCalled, "close() must reach destroyForcibly() when the child survives destroy()");
        assertFalse(child.isAlive(), "close() must not return with the child still alive");
        assertTrue(elapsedMs >= 4900, "the graceful wait must have run before escalating, was " + elapsedMs);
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