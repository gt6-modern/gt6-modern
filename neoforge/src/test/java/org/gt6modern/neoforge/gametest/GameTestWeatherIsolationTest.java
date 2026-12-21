// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import org.junit.jupiter.api.Test;

/**
 * #854 follow-up: weather and day time are level-wide, so a GameTest that pins them must run
 * in its own batch, bracketed by snapshot/restore. Two tests in one default batch run
 * concurrently: the solar panel test's clear-weather pin silenced the mixing bowl's rain, and
 * the mixing bowl's rain leaked into solar assertions, which is why those tests passed alone
 * and failed only in combined runs.
 *
 * <p>This test scans the production sources. A {@code @GameTest} counts as weather-mutating
 * when its body calls a weather setter directly <em>or</em> calls a helper of the same class
 * that (transitively) does; the helper body is part of the closure so {@code weather(...)}
 * style fixtures are covered too. Such a test must name a dedicated batch and either carry
 * {@code @BeforeBatch}/{@code @AfterBatch} for it, or restore through {@code cleanup(...)},
 * {@code registerCleanup(...)} or a {@code finally} block inside the same closure.</p>
 */
class GameTestWeatherIsolationTest {
    private static final List<String> WEATHER_MUTATORS = List.of(
        "setWeatherParameters(", "setRainLevel(", "setThunderLevel(", "setDayTime("
    );
    private static final List<String> RESTORE_MARKERS = List.of(
        "cleanup(", "registerCleanup(", "finally"
    );

    @Test
    void everyWeatherMutatingGameTestIsInAnIsolatedBatch() throws Exception {
        List<String> offenders = new ArrayList<>();
        int scanned = 0;
        for (Class<?> holder : gameTestHolders()) {
            Map<String, String> bodies = methodBodies(readSource(holder));
            Set<String> mutating = mutatingMethods(bodies);
            Set<String> restoring = restoringMethods(bodies);
            for (Method method : holder.getDeclaredMethods()) {
                var annotation = method.getAnnotation(GameTest.class);
                if (annotation == null) continue;
                String body = bodies.get(method.getName());
                if (body == null) continue;
                scanned++;
                if (!mutating.contains(method.getName())) continue;
                if (annotation.batch().equals("defaultBatch")) {
                    offenders.add(holder.getSimpleName() + "." + method.getName()
                        + " mutates weather but uses the shared defaultBatch");
                    continue;
                }
                String batch = annotation.batch();
                boolean batchHooks = hasBatchHook(holder, BeforeBatch.class, batch)
                    && hasBatchHook(holder, AfterBatch.class, batch);
                if (!batchHooks && !restoring.contains(method.getName())) {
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
            Map<String, String> bodies = methodBodies(readSource(holder));
            Set<String> mutating = mutatingMethods(bodies);
            for (Method method : holder.getDeclaredMethods()) {
                var annotation = method.getAnnotation(GameTest.class);
                if (annotation == null) continue;
                if (mutating.contains(method.getName())
                    && !annotation.batch().equals("defaultBatch")) {
                    covered.add(holder.getSimpleName() + "." + method.getName());
                }
            }
        }
        for (String expected : List.of(
            "ToolMixingBowlRainDisplayGameTests.mixingBowlOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase",
            "FluidContainerWorldGameTests.rainFillsExposedJugButNotRoofedJug",
            "ToolSmelteryRainGameTests.smelteryOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase",
            "SolarPanelGameTests.frontReceiverConsumesAndRoofNeighbourImmediatelyBlocksThenRestores",
            "SolarPanelGameTests.nonFrontReceiverNeverConsumesAndRejectedOfferStaysBuffered",
            "B04DrainCoverWorldGameTests.b04drain_known_water_lava_full_only_and_bronze_short_preserves_source"
        )) {
            assertTrue(covered.contains(expected), "weather test must be in a dedicated batch: " + expected);
        }
    }

    // ------------------------------------------------------------------
    // Negative cases for the source analysis itself
    // ------------------------------------------------------------------

    @Test
    void helperThatMutatesWeatherCountsAsMutatingTheCaller() {
        String source = String.join("\n",
            "class Fixture {",
            "    void aTest(GameTestHelper h) { weather(h, true); }",
            "    static void weather(GameTestHelper h, boolean rain) {",
            "        h.getLevel().setWeatherParameters(0, 2000, rain, false);",
            "    }",
            "}");
        var bodies = GameTestWeatherIsolationTest.methodBodies(source);
        assertTrue(GameTestWeatherIsolationTest.mutatingMethods(bodies).contains("aTest"),
            "a test that calls a weather helper mutates weather too");
    }

    @Test
    void aBraceInsideACommentOrStringDoesNotTruncateTheBody() {
        String source = String.join("\n",
            "class Fixture {",
            "    void aTest(GameTestHelper h) {",
            "        String brace = \"}\"; // } trailing brace in a comment",
            "        h.getLevel().setDayTime(6000L);",
            "    }",
            "}");
        var bodies = GameTestWeatherIsolationTest.methodBodies(source);
        assertTrue(bodies.get("aTest").contains("setDayTime("),
            "a brace in a string or comment must not end the body early");
        assertTrue(GameTestWeatherIsolationTest.mutatingMethods(bodies).contains("aTest"));
    }

    @Test
    void aBraceCharacterLiteralDoesNotTruncateTheBody() {
        String source = String.join("\n",
            "class Fixture {",
            "    void aTest(GameTestHelper h) {",
            "        char close = '}'; // a brace as a char literal",
            "        h.getLevel().setDayTime(6000L);",
            "    }",
            "}");
        var bodies = GameTestWeatherIsolationTest.methodBodies(source);
        assertTrue(bodies.get("aTest").contains("setDayTime("),
            "a brace character literal must not end the body early");
        assertTrue(GameTestWeatherIsolationTest.mutatingMethods(bodies).contains("aTest"));
    }

    @Test
    void aCleanupElsewhereInTheClassDoesNotCountAsRestoringThisTest() {
        String source = String.join("\n",
            "class Fixture {",
            "    void aTest(GameTestHelper h) {",
            "        h.getLevel().setDayTime(6000L);",
            "    }",
            "    void otherTest(GameTestHelper h) {",
            "        cleanup(h, () -> {});",
            "    }",
            "}");
        var bodies = GameTestWeatherIsolationTest.methodBodies(source);
        assertTrue(GameTestWeatherIsolationTest.mutatingMethods(bodies).contains("aTest"));
        assertFalse(GameTestWeatherIsolationTest.restoringMethods(bodies).contains("aTest"),
            "another method's cleanup() must not excuse this test");
    }

    // ------------------------------------------------------------------
    // Pure source analysis, also exercised directly by the negative cases
    // ------------------------------------------------------------------

    /**
     * Method name to code-only body. Comments, string and char literals are blanked out so a
     * brace or call spelled inside them can neither break the brace match nor count as a call.
     */
    static Map<String, String> methodBodies(String source) {
        String code = stripNonCode(source);
        Map<String, String> bodies = new LinkedHashMap<>();
        int at = 0;
        while (true) {
            int open = code.indexOf('{', at);
            if (open < 0) break;
            int close = matching(code, open, '{', '}');
            if (close < 0) break;
            String before = code.substring(0, open);
            String name = declaredName(before);
            if (name != null) bodies.put(name, code.substring(open, close + 1));
            at = open + 1;
        }
        return bodies;
    }

    /** Method names whose own body or any helper they call contains a weather setter. */
    static Set<String> mutatingMethods(Map<String, String> bodies) {
        return closure(bodies, WEATHER_MUTATORS);
    }

    /** Method names whose closure restores state through cleanup(), registerCleanup() or finally. */
    static Set<String> restoringMethods(Map<String, String> bodies) {
        return closure(bodies, RESTORE_MARKERS);
    }

    private static Set<String> closure(Map<String, String> bodies, List<String> needles) {
        Set<String> hit = new HashSet<>();
        for (var entry : bodies.entrySet()) {
            if (needles.stream().anyMatch(entry.getValue()::contains)) hit.add(entry.getKey());
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (var entry : bodies.entrySet()) {
                if (hit.contains(entry.getKey())) continue;
                for (String callee : hit) {
                    if (entry.getValue().contains(callee + "(")) {
                        hit.add(entry.getKey());
                        changed = true;
                        break;
                    }
                }
            }
        }
        return hit;
    }

    /** Keywords that take a parenthesised condition, not a method declaration. */
    private static final Set<String> KEYWORDS = Set.of(
        "if", "for", "while", "switch", "catch", "synchronized", "try", "else", "do");

    /** The method name declared right before the given brace, or null for a block or a type. */
    private static String declaredName(String before) {
        int i = before.length() - 1;
        while (i >= 0 && Character.isWhitespace(before.charAt(i))) i--;
        if (i < 0 || before.charAt(i) != ')') return null;
        int depth = 0;
        int paren = -1;
        while (i >= 0) {
            char c = before.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') {
                depth--;
                if (depth == 0) { paren = i; break; }
            }
            i--;
        }
        if (paren < 0) return null;
        int j = paren - 1;
        while (j >= 0 && Character.isWhitespace(before.charAt(j))) j--;
        int end = j + 1;
        while (j >= 0 && Character.isJavaIdentifierPart(before.charAt(j))) j--;
        if (end == j + 1) return null;
        String name = before.substring(j + 1, end);
        return KEYWORDS.contains(name) ? null : name;
    }

    private static int matching(String code, int open, char o, char c) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch == o) depth++;
            else if (ch == c) {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    /** Blanks comments and literals, preserving offsets and newlines. */
    static String stripNonCode(String source) {
        char[] out = source.toCharArray();
        int i = 0;
        while (i < out.length) {
            char c = out[i];
            if (c == '/' && i + 1 < out.length && out[i + 1] == '/') {
                while (i < out.length && out[i] != '\n') { out[i] = ' '; i++; }
            } else if (c == '/' && i + 1 < out.length && out[i + 1] == '*') {
                out[i] = ' '; out[i + 1] = ' '; i += 2;
                while (i < out.length && !(out[i] == '*' && i + 1 < out.length && out[i + 1] == '/')) {
                    if (out[i] != '\n') out[i] = ' ';
                    i++;
                }
                if (i < out.length) { out[i] = ' '; out[i + 1] = ' '; i += 2; }
            } else if (c == '"') {
                boolean text = i + 2 < out.length && out[i + 1] == '"' && out[i + 2] == '"';
                if (text) { out[i] = ' '; out[i + 1] = ' '; out[i + 2] = ' '; i += 3; }
                else { out[i] = ' '; i++; }
                while (i < out.length) {
                    char d = out[i];
                    if (text && d == '"' && i + 2 < out.length && out[i + 1] == '"' && out[i + 2] == '"') {
                        out[i] = ' '; out[i + 1] = ' '; out[i + 2] = ' '; i += 3; break;
                    }
                    if (!text && d == '\\') { out[i] = ' '; if (i + 1 < out.length) out[i + 1] = ' '; i += 2; continue; }
                    if (!text && d == '"') { out[i] = ' '; i++; break; }
                    if (d != '\n') out[i] = ' ';
                    i++;
                }
            } else if (c == '\'') {
                out[i] = ' '; i++;
                while (i < out.length) {
                    char d = out[i];
                    if (d == '\\') { out[i] = ' '; if (i + 1 < out.length) out[i + 1] = ' '; i += 2; continue; }
                    if (d == '\'') { out[i] = ' '; i++; break; }
                    // Blank the character itself too: '}' must not reach the brace matcher.
                    out[i] = ' '; i++;
                }
            } else i++;
        }
        return new String(out);
    }

    // ------------------------------------------------------------------

    private static String readSource(Class<?> holder) throws IOException {
        Path file = repoRoot().resolve("neoforge/src/main/java")
            .resolve(holder.getName().replace('.', '/') + ".java");
        return Files.readString(file);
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
                if (type.isInterface()) continue;
                holders.add(type);
            }
        }
        assertTrue(!holders.isEmpty(), "no @GameTestHolder classes found under " + root);
        return holders;
    }

    private static boolean hasBatchHook(Class<?> holder, Class<? extends java.lang.annotation.Annotation> hook,
                                        String batch) {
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
