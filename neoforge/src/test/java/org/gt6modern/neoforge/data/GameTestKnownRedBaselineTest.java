// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Format guard for the machine-readable known-red baseline of the full-server
 * gametest run (docs/reports/data/P12-GAMETEST-KNOWN-RED-BASELINE.tsv,
 * issue #325). The baseline is hand-curated from {@code :neoforge:runGameTest}
 * runs; this guard pins its structure so later edits (adding/removing rows,
 * refreshing the observed commit) cannot silently corrupt the schema that
 * downstream diff tooling and PR reviewers rely on.
 *
 * <p>File layout: a meta section of key<TAB>value lines, then the data header
 * row starting with "gametest_name", then one row per known-red test sorted
 * by name. The guard deliberately does not cross-check row names against
 * {@code @GameTest} methods: the run reports stripped camelCase template
 * names, which are not mechanically derivable from the source. Name
 * correctness is enforced by the refresh workflow (run, diff, commit).</p>
 */
class GameTestKnownRedBaselineTest {

    private static final String BASELINE_RELATIVE_PATH =
        "docs/reports/data/P12-GAMETEST-KNOWN-RED-BASELINE.tsv";

    private static final String EXPECTED_HEADER =
        "gametest_name\tlast_observed_commit\tlast_observed_date\tcluster"
            + "\tassertion_message\tclassification";

    private static final Set<String> META_KEYS = Set.of(
        "schema_version", "baseline_commit", "baseline_date",
        "run_command", "total_tests", "red_count", "summary_line");

    private static final Set<String> CLASSIFICATIONS = Set.of(
        "harness-environment",
        "test-stale-expectation",
        "test-code-bug",
        "test-design-unsatisfiable",
        "product-defect-candidate",
        "flaky-probabilistic",
        "needs-stacktrace");

    private static Path findRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve(BASELINE_RELATIVE_PATH))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException(
            "Could not locate repository root holding " + BASELINE_RELATIVE_PATH);
    }

    @Test
    void baselineStructureIsIntact() throws IOException {
        Path baseline = findRepoRoot().resolve(BASELINE_RELATIVE_PATH);
        String raw = Files.readString(baseline, StandardCharsets.UTF_8);

        assertFalse(raw.startsWith("\uFEFF"), "baseline must not carry a UTF-8 BOM");
        assertTrue(raw.endsWith("\n"), "baseline must end with a trailing LF");
        assertFalse(raw.contains("\r"), "baseline must be LF-only (no CR bytes)");

        List<String> failures = new ArrayList<>();
        String[] lines = raw.split("\n", -1);

        // Meta section: key<TAB>value lines until the data header row.
        Set<String> seenMetaKeys = new HashSet<>();
        Integer declaredRed = null;
        int headerLine = -1;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.startsWith("gametest_name\t")) {
                headerLine = i;
                break;
            }
            if (line.isEmpty()) {
                continue;
            }
            String[] kv = line.split("\t", -1);
            if (kv.length != 2) {
                failures.add("meta line " + (i + 1) + ": expected key<TAB>value, got "
                    + kv.length + " fields");
                continue;
            }
            if (!META_KEYS.contains(kv[0]) || !seenMetaKeys.add(kv[0])) {
                failures.add("meta line " + (i + 1) + ": unknown or duplicate meta key '"
                    + kv[0] + "'");
                continue;
            }
            if ("red_count".equals(kv[0])) {
                try {
                    declaredRed = Integer.parseInt(kv[1].trim());
                } catch (NumberFormatException e) {
                    failures.add("meta red_count is not an integer: '" + kv[1] + "'");
                }
            }
        }
        if (headerLine < 0) {
            failures.add("baseline has no data header row starting with 'gametest_name'");
        } else {
            assertEquals(EXPECTED_HEADER, lines[headerLine],
                "baseline header drifted; update the guard together with the ledger");
        }
        Set<String> missing = new HashSet<>(META_KEYS);
        missing.removeAll(seenMetaKeys);
        if (!missing.isEmpty()) {
            failures.add("missing meta keys: " + String.join(", ", missing));
        }

        // Data rows: sorted, unique, well-formed.
        List<String> names = new ArrayList<>();
        String previousName = null;
        for (int i = headerLine + 1; headerLine >= 0 && i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            int lineNo = i + 1;
            if (fields.length != 6) {
                failures.add("line " + lineNo + ": expected 6 fields, found " + fields.length);
                continue;
            }
            String name = fields[0];
            if (!name.matches("[a-z0-9_]+")) {
                failures.add("line " + lineNo + ": gametest_name '" + name
                    + "' is not a stripped-camelCase id ([a-z0-9_]+)");
            }
            if (previousName != null && name.compareTo(previousName) <= 0) {
                failures.add("line " + lineNo + ": rows must be sorted and unique ('"
                    + name + "' after '" + previousName + "')");
            }
            previousName = name;
            names.add(name);
            if (!fields[1].matches("[0-9a-f]{7,40}")) {
                failures.add("line " + lineNo + ": commit '" + fields[1] + "' is not a git sha");
            }
            if (!fields[2].matches("\\d{4}-\\d{2}-\\d{2}")) {
                failures.add("line " + lineNo + ": date '" + fields[2]
                    + "' is not ISO yyyy-MM-dd");
            }
            if (fields[3].isBlank()) {
                failures.add("line " + lineNo + ": empty cluster");
            }
            if (fields[4].isBlank()) {
                failures.add("line " + lineNo + ": empty assertion_message");
            }
            if (!CLASSIFICATIONS.contains(fields[5])) {
                failures.add("line " + lineNo + ": unknown classification '" + fields[5]
                    + "'; allowed: " + String.join(", ", CLASSIFICATIONS));
            }
        }
        if (declaredRed != null && names.size() != declaredRed) {
            failures.add("red_count meta says " + declaredRed + " but the data section has "
                + names.size() + " rows; refresh the meta after every run-based update");
        }
        assertTrue(failures.isEmpty(),
            () -> "known-red baseline violations:\n" + String.join("\n", failures));
    }
}
