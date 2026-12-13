// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/**
 * Covers {@link LegacyGitBlobDigests#awaitTerminationUninterruptibly}: on Windows the exited
 * child process is what releases its handle on the working tree, so close() must not return
 * while the child is alive, not even when the caller is interrupted.
 */
class LegacyGitBlobDigestsTerminationTest {
    @Test
    void waitsForTheChildToExitWithoutInterruptingIt() {
        Process child = spawnWorker();
        try {
            // The helper only waits; the exit has to be requested by the caller.
            child.destroy();
            LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ofSeconds(30));
            assertTrue(!child.isAlive(), "the helper returns only once the child is gone");
        } finally {
            child.destroyForcibly();
        }
    }

    @Test
    void anInterruptDoesNotCutTheWaitShort() throws Exception {
        Process child = spawnWorker();
        AtomicBoolean interruptedSeen = new AtomicBoolean();
        AtomicBoolean returned = new AtomicBoolean();
        try {
            Thread waiter = new Thread(() -> {
                LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ofSeconds(30));
                interruptedSeen.set(Thread.currentThread().isInterrupted());
                returned.set(true);
            });
            waiter.start();
            Thread.sleep(300L);
            // Interrupt the waiter while the child is still running, twice: the helper must
            // absorb both and keep waiting instead of returning with the child alive.
            waiter.interrupt();
            Thread.sleep(100L);
            waiter.interrupt();
            Thread.sleep(300L);
            // The decisive assertion: after both interrupts the helper must STILL be blocked.
            // Checking only `child.isAlive()` here would also pass for a helper that returned
            // early, because the test itself kills the child afterwards. Assert the waiter has
            // not returned while the child is alive, before anything destroys the child.
            assertTrue(child.isAlive(), "the child outlives the interrupts");
            assertTrue(!returned.get(),
                "the helper must still be waiting after two interrupts, not have returned");
            assertTrue(waiter.isAlive(), "the waiting thread is still blocked after two interrupts");
            // Only now let the child die, so the helper has something to observe.
            child.destroyForcibly();
            waiter.join(TimeUnit.SECONDS.toMillis(30));
            assertTrue(!waiter.isAlive(), "the waiter completes once the child dies");
            assertTrue(interruptedSeen.get(), "the interrupt status is restored to the caller");
            assertTrue(!child.isAlive(), "the child is gone before the helper returns");
        } finally {
            child.destroyForcibly();
        }
    }

    @Test
    void aChildThatSurvivesTheDeadlineIsReported() {
        Process child = spawnWorker();
        try {
            assertThrows(IllegalStateException.class,
                () -> LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ZERO),
                "a survivor must be reported, not silently ignored");
        } finally {
            child.destroyForcibly();
        }
    }

    @Test
    void anAlreadyExitedChildReturnsImmediately() throws Exception {
        Process child = spawnWorker();
        child.destroyForcibly();
        assertTrue(child.waitFor(30, TimeUnit.SECONDS), "the worker exits after the kill");
        LegacyGitBlobDigests.awaitTerminationUninterruptibly(child, Duration.ofSeconds(1));
        assertEquals(false, child.isAlive(), "an exited child needs no further waiting");
    }

    /**
     * A child that stays alive until killed, so the waiter is genuinely blocked rather
     * than racing a process that already exited (`java -version` exits immediately).
     */
    private static Process spawnWorker() {
        try {
            return new ProcessBuilder("java", "-XX:+UseSerialGC", "-Xshare:off",
                "-cp", System.getProperty("java.class.path"),
                "org.gt6modern.tools.migration.LegacyGitBlobDigestsTerminationTest$Sleeper")
                .redirectErrorStream(true)
                .start();
        } catch (java.io.IOException failed) {
            throw new IllegalStateException("cannot start the worker process", failed);
        }
    }

    /** Runs until killed; only used as a controllable child process. */
    public static final class Sleeper {
        public static void main(String[] args) throws InterruptedException {
            Thread.sleep(60_000L);
        }
    }
}