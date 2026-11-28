// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.gametest.framework.TestReporter;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * #442: {@code Gt6GameTestReportSubscriber} produces the evidence every later GameTest
 * verdict is read from, and it had no Java-side test at all — only the Python gate that
 * parses its output.
 *
 * <p>These cases cover the three ways it could silently invalidate that evidence: an
 * incomplete or unsorted manifest, a duplicate id counted twice, and a {@code COMPLETE}
 * marker written before the native reporter actually finished.</p>
 */
class Gt6GameTestReportSubscriberTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void manifestListsEveryTestWithItsRequiredFlagSortedByName() {
        String manifest = Gt6GameTestReportSubscriber.renderDiscoveredManifest(List.of(
            function("zeta_test", true),
            function("alpha_test", false),
            function("middle_test", true)));

        assertEquals(
            "alpha_test\t0\n" + "middle_test\t1\n" + "zeta_test\t1\n",
            manifest,
            "the manifest must be sorted by test name and carry the real required flag");
    }

    /**
     * An empty manifest would let the gate compare a discovered set of zero against a
     * results set of zero and call it a pass, so it has to be a refusal instead.
     */
    @Test
    void emptyRegistryIsRejectedRatherThanWrittenAsAnEmptyManifest() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> Gt6GameTestReportSubscriber.renderDiscoveredManifest(List.of()));
        assertTrue(failure.getMessage().contains("No GameTest functions"),
            "the failure must say the registry was empty: " + failure.getMessage());
    }

    /** A repeated id would be counted twice by the gate and mask a missing test. */
    @Test
    void duplicateTestIdsAreRejectedAndNamedInTheFailure() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> Gt6GameTestReportSubscriber.renderDiscoveredManifest(List.of(
                function("same_test", true),
                function("same_test", false))));
        assertTrue(failure.getMessage().contains("same_test"),
            "the failure must name the duplicate: " + failure.getMessage());
    }

    @Test
    void completionMarkerIsWrittenOnceAndNeverReplaced() throws IOException {
        File marker = temporaryDirectory.resolve("COMPLETE").toFile();
        Gt6GameTestReportSubscriber.writeCompleteMarker(marker);

        assertTrue(marker.isFile(), "the marker must exist after a clean finish");
        assertEquals("complete\n",
            Files.readString(marker.toPath(), StandardCharsets.UTF_8));

        // Prior evidence must never be replaced: a second run into the same directory is a
        // configuration error, not a silent overwrite.
        assertThrows(IllegalStateException.class,
            () -> Gt6GameTestReportSubscriber.writeCompleteMarker(marker));
        assertEquals("complete\n",
            Files.readString(marker.toPath(), StandardCharsets.UTF_8),
            "the original marker content must survive the refusal");
    }

    /**
     * The ordering that matters: if the native reporter throws, {@code finish()} must not
     * leave a marker behind. A marker without complete XML is exactly the state that would
     * make a broken run look finished.
     */
    @Test
    void markerIsNotWrittenWhenTheNativeReporterFails() throws IOException {
        File marker = temporaryDirectory.resolve("COMPLETE").toFile();
        TestReporter logging = noopReporter();
        TestReporter failing = new TestReporter() {
            @Override
            public void onTestSuccess(GameTestInfo testInfo) {
            }

            @Override
            public void onTestFailed(GameTestInfo testInfo) {
            }

            @Override
            public void finish() {
                throw new IllegalStateException("native reporter blew up");
            }
        };

        Gt6GameTestReportSubscriber.CompositeTestReporter composite =
            new Gt6GameTestReportSubscriber.CompositeTestReporter(logging, failing, marker);

        assertThrows(IllegalStateException.class, composite::finish);
        assertFalse(marker.exists(),
            "no COMPLETE marker may exist when the native reporter did not finish");
    }

    /** The happy path still writes the marker, so the ordering test above is not vacuous. */
    @Test
    void markerIsWrittenWhenEveryReporterFinishes() throws IOException {
        File marker = temporaryDirectory.resolve("COMPLETE").toFile();
        Gt6GameTestReportSubscriber.CompositeTestReporter composite =
            new Gt6GameTestReportSubscriber.CompositeTestReporter(
                noopReporter(), noopReporter(), marker);

        composite.finish();

        assertTrue(marker.isFile(), "a clean finish must produce the marker");
    }

    private static TestReporter noopReporter() {
        return new TestReporter() {
            @Override
            public void onTestSuccess(GameTestInfo testInfo) {
            }

            @Override
            public void onTestFailed(GameTestInfo testInfo) {
            }

            @Override
            public void finish() {
            }
        };
    }

    @Test
    void discoveredManifestIsWrittenOnceWithTheRenderedText() throws IOException {
        File dir = temporaryDirectory.toFile();
        List<TestFunction> functions = java.util.List.of(
            function("beta_test", true), function("alpha_test", false));

        Gt6GameTestReportSubscriber.writeDiscoveredManifest(dir, functions);

        File written = new File(dir, "discovered.tsv");
        assertTrue(written.isFile(), "manifest should exist after the write");
        assertEquals(
            Gt6GameTestReportSubscriber.renderDiscoveredManifest(functions),
            Files.readString(written.toPath(), StandardCharsets.UTF_8),
            "the file must be exactly the rendered manifest, in sorted order");
    }

    @Test
    void discoveredManifestRefusesToOverwriteExistingEvidence() throws IOException {
        File dir = temporaryDirectory.toFile();
        File existing = new File(dir, "discovered.tsv");
        Files.writeString(existing.toPath(), "prior evidence\n", StandardCharsets.UTF_8);

        IllegalStateException raised = assertThrows(
            IllegalStateException.class,
            () -> Gt6GameTestReportSubscriber.writeDiscoveredManifest(
                dir, java.util.List.of(function("alpha_test", true))));

        assertTrue(raised.getMessage().contains("Refusing to overwrite"),
            "the refusal must name the reason: " + raised.getMessage());
        assertEquals(
            "prior evidence\n",
            Files.readString(existing.toPath(), StandardCharsets.UTF_8),
            "existing evidence must survive the refusal");
    }

    private static TestFunction function(String testName, boolean required) {
        return new TestFunction(
            "gt6modern_manifest_test",
            testName,
            "gt6modern:empty",
            Rotation.NONE,
            20,
            0L,
            required,
            false,
            1,
            1,
            false,
            (Consumer<net.minecraft.gametest.framework.GameTestHelper>) helper -> {
            });
    }
}
