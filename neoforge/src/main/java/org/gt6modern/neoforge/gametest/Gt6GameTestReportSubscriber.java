// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.xml.parsers.ParserConfigurationException;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.LogTestReporter;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.gametest.framework.TestReporter;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import org.slf4j.Logger;

/**
 * Opt-in native GameTest reporter wiring (manual only).
 *
 * <p>Only activates when {@code -Dgt6modern.gameTestReportDir} is set and the current
 * server is a GameTest server. Installs the vanilla {@link JUnitLikeTestReporter} via a
 * small composite that keeps the default {@link LogTestReporter} console logging and adds
 * full failure stack traces. Writes {@code discovered.tsv} (actual registry test IDs and
 * their real required flag, before tests run) and a {@code COMPLETE} marker only after the
 * native reporter's {@code finish()} returned successfully. Refuses to overwrite prior
 * evidence. No custom XML format is produced.</p>
 */
@EventBusSubscriber(modid = "gt6modern")
public final class Gt6GameTestReportSubscriber {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String REPORT_DIR_PROPERTY = "gt6modern.gameTestReportDir";
    private static final String DISCOVERED_FILE = "discovered.tsv";
    private static final String RESULTS_FILE = "results.xml";
    private static final String COMPLETE_MARKER = "COMPLETE";

    private Gt6GameTestReportSubscriber() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        String reportDir = System.getProperty(REPORT_DIR_PROPERTY);
        if (reportDir == null || reportDir.isBlank()) {
            return; // opt-in only
        }
        if (!GameTestHooks.isGametestServer()) {
            return;
        }

        File dir = new File(reportDir).getAbsoluteFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IllegalStateException("Cannot create GameTest report dir: " + dir);
        }

        File results = new File(dir, RESULTS_FILE);
        File marker = new File(dir, COMPLETE_MARKER);
        File manifest = new File(dir, DISCOVERED_FILE);
        if (results.exists() || marker.exists() || manifest.exists()) {
            throw new IllegalStateException(
                    "Refusing to overwrite existing GameTest evidence in: " + dir);
        }

        writeDiscovered(dir);

        TestReporter nativeReporter;
        try {
            nativeReporter = new JUnitLikeTestReporter(results);
        } catch (ParserConfigurationException exception) {
            // JUnitLikeTestReporter's constructor declares a checked parser exception.
            throw new IllegalStateException("Failed to create native GameTest reporter", exception);
        }
        TestReporter loggingReporter = new LogTestReporter();
        GlobalTestReporter.replaceWith(new CompositeTestReporter(loggingReporter, nativeReporter, marker));
    }

    /**
     * Snapshot the actually-registered TestFunctions so the gate can require that every
     * registered test is accounted for exactly once. Uses the TestFunction required
     * flag directly. Fails clearly on empty/duplicate IDs and never overwrites evidence.
     */
    private static void writeDiscovered(File dir) {
        List<TestFunction> functions = new ArrayList<>();
        GameTestRegistry.getAllTestFunctions().forEach(functions::add);
        writeDiscoveredManifest(dir, functions);
    }

    /**
     * Write the discovered manifest for an explicit set of functions.
     *
     * <p>Split out of {@link #writeDiscovered(File)} so the two properties that protect every
     * later verdict - refuse to overwrite existing evidence, and write the rendered manifest
     * exactly once - can be asserted without a GameTest server (#442).</p>
     */
    static void writeDiscoveredManifest(File dir, List<TestFunction> functions) {
        File file = new File(dir, DISCOVERED_FILE);
        if (file.exists()) {
            throw new IllegalStateException("Refusing to overwrite existing GameTest evidence: " + file);
        }
        String manifest = renderDiscoveredManifest(functions);
        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
            writer.write(manifest);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write GameTest manifest: " + file, exception);
        }
    }

    /**
     * The manifest text for a discovered set: one {@code name<TAB>required} line per test,
     * sorted by test name.
     *
     * <p>Pure so the shape can be asserted without a GameTest server (#442). The two failure
     * modes that would silently corrupt every later verdict — an empty registry and a
     * duplicate id — are rejections here rather than writes.</p>
     *
     * @throws IllegalStateException when the set is empty or contains a duplicate id
     */
    static String renderDiscoveredManifest(List<TestFunction> functions) {
        if (functions.isEmpty()) {
            throw new IllegalStateException("No GameTest functions registered; refusing empty manifest");
        }

        Set<String> seen = new LinkedHashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (TestFunction function : functions) {
            if (!seen.add(function.testName())) {
                duplicates.add(function.testName());
            }
        }
        if (!duplicates.isEmpty()) {
            throw new IllegalStateException("Duplicate registered GameTest IDs: " + duplicates);
        }

        List<TestFunction> sorted = new ArrayList<>(functions);
        sorted.sort(Comparator.comparing(TestFunction::testName));

        StringBuilder manifest = new StringBuilder();
        for (TestFunction function : sorted) {
            manifest.append(function.testName())
                .append('\t')
                .append(function.required() ? '1' : '0')
                .append('\n');
        }
        return manifest.toString();
    }

    /**
     * Writes the completion marker, refusing to replace an existing one.
     *
     * <p>Separate from the reporter so a test can drive the ordering directly: the marker
     * must only appear after the native reporter returned, because its presence is what the
     * gate reads as "this run finished and its XML is complete".</p>
     */
    static void writeCompleteMarker(File marker) {
        try {
            Files.writeString(
                marker.toPath(),
                "complete\n",
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write completion marker: " + marker, exception);
        }
    }

    /**
     * Delegates to both the default logging reporter and the native JUnit reporter, adds
     * full failure stack traces, and writes the completion marker only after the native
     * reporter finished cleanly.
     */
    static final class CompositeTestReporter implements TestReporter {
        private final TestReporter logging;
        private final TestReporter nativeReporter;
        private final File marker;

        CompositeTestReporter(TestReporter logging, TestReporter nativeReporter, File marker) {
            this.logging = logging;
            this.nativeReporter = nativeReporter;
            this.marker = marker;
        }

        @Override
        public void onTestSuccess(GameTestInfo testInfo) {
            logging.onTestSuccess(testInfo);
            nativeReporter.onTestSuccess(testInfo);
        }

        @Override
        public void onTestFailed(GameTestInfo testInfo) {
            // Preserve the full failure stack trace (the native reporters only carry the
            // assertion message). testInfo.getError() is a Throwable.
            LOGGER.error("GameTest failed: {}", testInfo.getTestName(), testInfo.getError());
            logging.onTestFailed(testInfo);
            nativeReporter.onTestFailed(testInfo);
        }

        @Override
        public void finish() {
            logging.finish();
            nativeReporter.finish();
            writeCompleteMarker(marker);
        }
    }
}
