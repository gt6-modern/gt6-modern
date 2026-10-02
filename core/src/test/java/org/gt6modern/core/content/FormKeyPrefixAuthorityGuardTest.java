// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S4: {@link MaterialFormKeys} is the only place allowed to spell the form-item prefix.
 *
 * <p>The guard scans every module's {@code src/main/java} and {@code src/test/java} tree, strips
 * comments (string-aware, so a {@code //} inside a literal is not mistaken for a comment) and applies
 * two rules. The authority class itself is exempt, and every needle is built from
 * {@link MaterialFormKeys#FORM_PATH_PREFIX} so this test does not carry the literal either.
 *
 * <ol>
 *   <li><b>Bare prefix literal</b> - a string literal that <em>is</em> the prefix, e.g.
 *   {@code startsWith("form_")}. Scanned in production and test sources.</li>
 *   <li><b>Prefix concatenation</b> (added by the S4 review follow-up) - a string literal that
 *   <em>ends</em> with the prefix, i.e. the prefix is used as a trailing fragment to build a key,
 *   e.g. {@code NamespacedId.parse("gt6modern:form_" + form)}. Scanned in {@code src/main/java}
 *   only, because that is where keys are built; a test that spells
 *   {@code "gt6modern:form_" + "ingot"} is asserting the contract and must stay able to.</li>
 * </ol>
 *
 * <p>Rule 1 alone could not see rule 2's shape: the prefix there is preceded by the namespace, not by
 * an opening quote, so the guard reported green while twelve call sites still built the key by hand.
 * Complete-id literals such as {@code "gt6modern:form_dust"} stay legal in both scopes - they are
 * contract literals, not prefix arithmetic.
 */
class FormKeyPrefixAuthorityGuardTest {
    private static final String AUTHORITY_FILE = "MaterialFormKeys.java";
    private static final String[] MODULE_SOURCE_ROOTS = {
        "core", "neoforge", "tools/localization", "tools/migration",
    };
    private static final String PREFIX = MaterialFormKeys.FORM_PATH_PREFIX;
    private static final String BARE_PREFIX_LITERAL = "\"" + PREFIX + "\"";
    /** A literal whose content ends at the prefix: {@code "…form_"} (namespace or nothing before it). */
    private static final Pattern PREFIX_AT_LITERAL_END =
        Pattern.compile("\"(?:[^\"]*[^A-Za-z0-9_])?" + Pattern.quote(PREFIX) + "\"");

    @Test
    void onlyTheAuthoritySpellsTheBarePrefixLiteral() throws IOException {
        List<String> violations = new ArrayList<>();
        scan(repoRoot(), List.of("src/main/java", "src/test/java"), (file, stripped) -> {
            String[] lines = stripped.split("\n", -1);
            for (int index = 0; index < lines.length; index++) {
                if (isBarePrefixLiteral(lines[index])) {
                    violations.add(location(file, index));
                }
            }
        });
        assertTrue(violations.isEmpty(),
            "spell the form path prefix through MaterialFormKeys instead; found:\n  "
                + String.join("\n  ", violations));
    }

    @Test
    void productionCodeNeverUsesThePrefixAsATrailingFragment() throws IOException {
        List<String> violations = new ArrayList<>();
        scan(repoRoot(), List.of("src/main/java"), (file, stripped) -> {
            String[] lines = stripped.split("\n", -1);
            for (int index = 0; index < lines.length; index++) {
                if (concatenatesPrefix(lines[index])) {
                    violations.add(location(file, index));
                }
            }
        });
        assertTrue(violations.isEmpty(),
            "build the form item key with MaterialFormKeys.formItemId(...) instead of concatenating the"
                + " prefix; found:\n  " + String.join("\n  ", violations));
    }

    /** Positive cases are construction; negative cases are contract literals that must stay legal. */
    @Test
    void theTwoRulesSeparateConstructionFromContractLiterals() {
        assertTrue(concatenatesPrefix(stripComments(
            "NamespacedId.parse(\"gt6modern:form_\" + form)")));
        assertTrue(concatenatesPrefix(stripComments(
            "value.addProperty(\"items\", \"gt6modern:form_\" + rule.inputForm());")));
        assertTrue(concatenatesPrefix(stripComments(
            "ResourceLocation.parse(\"gt6modern:form_\" + form)")));
        assertTrue(concatenatesPrefix(stripComments("call(\"" + PREFIX + "\" + formPath)")));

        assertFalse(concatenatesPrefix(stripComments(
            "NamespacedId.parse(\"gt6modern:form_dust\")")));
        assertFalse(concatenatesPrefix(stripComments(
            "assertEquals(NamespacedId.parse(\"gt6modern:form_scrap_gt\"), stack.itemId())")));
        assertFalse(concatenatesPrefix(stripComments(
            "MaterialFormKeys.formItemId(formPath)")));
        assertFalse(concatenatesPrefix(stripComments(
            "Map.entry(\"form_block_dust\", \"block_dust\")")),
            "a complete form id is a contract literal, not prefix arithmetic");
        assertFalse(concatenatesPrefix(stripComments("// \"gt6modern:form_\" + form")),
            "a dotted-out comment must not be flagged");

        assertTrue(isBarePrefixLiteral(stripComments("path.startsWith(\"" + PREFIX + "\")")));
        assertFalse(isBarePrefixLiteral(stripComments(
            "NamespacedId.parse(\"gt6modern:form_dust\")")));
    }

    /** {@code "…form_"} where the prefix is a trailing fragment: the shape that rule 1 cannot see. */
    static boolean concatenatesPrefix(String strippedLine) {
        return PREFIX_AT_LITERAL_END.matcher(strippedLine).find();
    }

    static boolean isBarePrefixLiteral(String strippedLine) {
        return strippedLine.contains(BARE_PREFIX_LITERAL);
    }

    private interface LineScanner {
        void scan(String relativePath, String strippedSource);
    }

    private static void scan(Path repoRoot, List<String> sourceSets, LineScanner scanner)
            throws IOException {
        for (String module : MODULE_SOURCE_ROOTS) {
            for (String sourceSet : sourceSets) {
                Path root = repoRoot.resolve(module).resolve(sourceSet);
                if (!Files.isDirectory(root)) continue;
                try (Stream<Path> files = Files.walk(root)) {
                    for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                        if (file.getFileName().toString().equals(AUTHORITY_FILE)) continue;
                        String relative = repoRoot.relativize(file).toString().replace('\\', '/');
                        scanner.scan(relative, stripComments(Files.readString(file)));
                    }
                }
            }
        }
    }

    private static String location(String relativePath, int index) {
        return relativePath + ":" + (index + 1);
    }

    /**
     * Blanks comments while preserving line structure and string literals, so reported line numbers
     * stay accurate and a {@code //} or {@code /*} inside a literal is left alone.
     */
    static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        boolean block = false;
        boolean line = false;
        boolean inString = false;
        boolean escaped = false;
        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index);
            char next = index + 1 < source.length() ? source.charAt(index + 1) : '\0';
            if (line) {
                if (character == '\n') {
                    line = false;
                    out.append(character);
                } else {
                    out.append(' ');
                }
                continue;
            }
            if (block) {
                if (character == '*' && next == '/') {
                    block = false;
                    out.append("  ");
                    index++;
                } else {
                    out.append(character == '\n' ? '\n' : ' ');
                }
                continue;
            }
            if (!inString && character == '/' && next == '/') {
                line = true;
                out.append("  ");
                index++;
                continue;
            }
            if (!inString && character == '/' && next == '*') {
                block = true;
                out.append("  ");
                index++;
                continue;
            }
            if (character == '"' && !escaped) {
                inString = !inString;
            }
            escaped = character == '\\' && !escaped;
            out.append(character);
        }
        return out.toString();
    }

    private static Path repoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("core/src/main/java/org/gt6modern/core/content/"
                    + AUTHORITY_FILE))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate the repository root");
    }
}
