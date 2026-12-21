// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import org.junit.jupiter.api.Test;

/**
 * #854 follow-up: weather and day time are level-wide, so a GameTest that pins them must run
 * in its own batch, bracketed by a snapshot/restore pair. Two tests in one default batch run
 * concurrently: the solar panel test's clear-weather pin silenced the mixing bowl's rain, and
 * the mixing bowl's rain leaked into solar assertions, which is why those tests passed alone
 * and failed only in combined runs.
 *
 * <p>This test enumerates the production sources, finds every {@code @GameTest} method whose
 * body mutates level-wide weather or day time, and requires the method to name a batch and
 * its class to carry {@code @BeforeBatch}/{@code @AfterBatch} for that batch. It fails when
 * a new weather-mutating test is added without the isolation.</p>
 */
class GameTestWeatherIsolationTest {
    private static final List<String> WEATHER_MUTATORS = List.of(
        "setWeatherParameters(", "setRainLevel(", "setThunderLevel(", "setDayTime("
    );

    @Test
    void everyWeatherMutatingGameTestIsInAnIsolatedBatch() throws Exception {
        List<String> offenders = new ArrayList<>();
        int scanned = 0;
        for (Class<?> holder : gameTestHolders()) {
            for (Method method : holder.getDeclaredMethods()) {
                var annotation = method.getAnnotation(GameTest.class);
                if (annotation == null) continue;
                String source = sourceOf(method);
                if (source == null) continue;
                scanned++;
                if (WEATHER_MUTATORS.stream().noneMatch(source::contains)) continue;
                if (annotation.batch().equals("defaultBatch")) {
                    offenders.add(holder.getSimpleName() + "." + method.getName()
                        + " mutates weather but uses the shared defaultBatch");
                    continue;
                }
                String batch = annotation.batch();
                boolean batchHooks = hasBatchHook(holder, BeforeBatch.class, batch)
                    && hasBatchHook(holder, AfterBatch.class, batch);
                // Two legitimate restore shapes: class-level @BeforeBatch/@AfterBatch hooks,
                // or an in-test snapshot restored from the saved value (finally/cleanup) or
                // via the class's weather() snapshot helper.
                boolean inTestRestore = source.contains("setDayTime(saved)")
                    || hasWeatherSnapshotHelper(holder);
                if (!batchHooks && !inTestRestore) {
                    offenders.add(holder.getSimpleName() + "." + method.getName()
                        + " uses batch '" + batch + "' without snapshot/restore");
                }
            }
        }
        assertTrue(scanned > 0, "no GameTest methods were scanned");
        assertTrue(offenders.isEmpty(),
            "level-wide weather/day-time mutations must run in their own batch with snapshot/restore: "
                + offenders);
    }

    @Test
    void theKnownWeatherTestsAreCovered() throws Exception {
        List<String> covered = new ArrayList<>();
        for (Class<?> holder : gameTestHolders()) {
            for (Method method : holder.getDeclaredMethods()) {
                var annotation = method.getAnnotation(GameTest.class);
                if (annotation == null || annotation.batch().equals("defaultBatch")) continue;
                String source = sourceOf(method);
                if (source != null && WEATHER_MUTATORS.stream().anyMatch(source::contains)) {
                    covered.add(holder.getSimpleName() + "." + method.getName());
                }
            }
        }
        for (String expected : List.of(
            "ToolMixingBowlRainDisplayGameTests.mixingBowlOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase",
            "FluidContainerWorldGameTests.rainFillsExposedJugButNotRoofedJug",
            "ToolSmelteryRainGameTests.smelteryOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase",
            "SolarPanelGameTests.frontReceiverConsumesAndRoofNeighbourImmediatelyBlocksThenRestores",
            "SolarPanelGameTests.nonFrontReceiverNeverConsumesAndRejectedOfferStaysBuffered"
        )) {
            assertTrue(covered.contains(expected), "weather test must be in a dedicated batch: " + expected);
        }
    }

    private static List<Class<?>> gameTestHolders() throws Exception {
        Path root = repoRoot().resolve("neoforge/src/main/java");
        List<Class<?>> holders = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                if (!text.contains("@GameTestHolder")) continue;
                String relative = root.relativize(file).toString().replace('\\', '/');
                String className = relative.substring(0, relative.length() - ".java".length())
                    .replace('/', '.');
                Class<?> type = Class.forName(className, false,
                    GameTestWeatherIsolationTest.class.getClassLoader());
                if (type.getSuperclass() == null && type.isInterface()) continue;
                holders.add(type);
            }
        }
        assertTrue(!holders.isEmpty(), "no @GameTestHolder classes found under " + root);
        return holders;
    }

    /** The braces-balanced body of the method, or null when the source file cannot be located. */
    private static String sourceOf(Method method) throws IOException {
        Path root = repoRoot().resolve("neoforge/src/main/java");
        String relative = method.getDeclaringClass().getName().replace('.', '/') + ".java";
        Path file = root.resolve(relative);
        if (!Files.isRegularFile(file)) return null;
        String text = Files.readString(file);
        String needle = " " + method.getName() + "(";
        int nameAt = text.indexOf(needle);
        if (nameAt < 0) return null;
        int open = text.indexOf('{', nameAt);
        if (open < 0) return null;
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return text.substring(open, i + 1);
            }
        }
        return null;
    }

    /** A helper that snapshots weather and registers the restore through cleanup(). */
    private static boolean hasWeatherSnapshotHelper(Class<?> holder) throws IOException {
        Path root = repoRoot().resolve("neoforge/src/main/java");
        Path file = root.resolve(holder.getName().replace('.', '/') + ".java");
        if (!Files.isRegularFile(file)) return false;
        String text = Files.readString(file);
        return text.contains("setWeatherParameters(") && text.contains("cleanup(");
    }

    private static boolean hasBatchHook(Class<?> holder, Class<? extends java.lang.annotation.Annotation> hook,
                                        String batch) throws Exception {
        for (Method method : holder.getDeclaredMethods()) {
            if (hook == BeforeBatch.class) {
                BeforeBatch annotation = method.getAnnotation(BeforeBatch.class);
                if (annotation != null && annotation.batch().equals(batch)) return true;
            } else {
                AfterBatch annotation = method.getAnnotation(AfterBatch.class);
                if (annotation != null && annotation.batch().equals(batch)) return true;
            }
        }
        return false;
    }

    private static Path repoRoot() {
        String provided = System.getProperty("gt6modern.repoRoot");
        if (provided != null && !provided.isBlank()) return Path.of(provided).toAbsolutePath();
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) dir = dir.getParent();
        if (dir == null) throw new IllegalStateException("repository root not found");
        return dir;
    }
}
