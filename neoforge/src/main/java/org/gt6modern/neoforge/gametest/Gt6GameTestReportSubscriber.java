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

        File file = new File(dir, DISCOVERED_FILE);
        if (file.exists()) {
            throw new IllegalStateException("Refusing to overwrite existing GameTest evidence: " + file);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
            for (TestFunction function : sorted) {
                writer.write(function.testName() + "\t" + (function.required() ? "1" : "0") + "\n");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write GameTest manifest: " + file, exception);
        }
    }

    /**
     * Delegates to both the default logging reporter and the native JUnit reporter, adds
     * full failure stack traces, and writes the completion marker only after the native
     * reporter finished cleanly.
     */
    private static final class CompositeTestReporter implements TestReporter {
        private final TestReporter logging;
        private final TestReporter nativeReporter;
        private final File marker;

        private CompositeTestReporter(TestReporter logging, TestReporter nativeReporter, File marker) {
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
    }
}
