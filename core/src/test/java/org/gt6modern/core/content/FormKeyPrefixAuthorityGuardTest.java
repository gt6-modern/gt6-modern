// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S4: {@link MaterialFormKeys} is the only place allowed to spell the form-item prefix.
 *
 * <p>The guard scans every module's {@code src/main/java} and {@code src/test/java} tree, strips
 * comments (string-aware, so a {@code //} inside a literal is not mistaken for a comment) and flags
 * any remaining spelled-out prefix. The authority class itself is exempt, and the needle is built
 * from {@link MaterialFormKeys#FORM_PATH_PREFIX} so this test does not carry the literal either.
 */
class FormKeyPrefixAuthorityGuardTest {
    private static final String AUTHORITY_FILE = "MaterialFormKeys.java";
    private static final String[] MODULE_SOURCE_ROOTS = {
        "core", "neoforge", "tools/localization", "tools/migration",
    };

    @Test
    void onlyTheAuthoritySpellsTheFormPathPrefix() throws IOException {
        Path repoRoot = repoRoot();
        String needle = "\"" + MaterialFormKeys.FORM_PATH_PREFIX + "\"";
        List<String> violations = new ArrayList<>();
        for (String module : MODULE_SOURCE_ROOTS) {
            for (String sourceSet : List.of("src/main/java", "src/test/java")) {
                Path root = repoRoot.resolve(module).resolve(sourceSet);
                if (!Files.isDirectory(root)) continue;
                try (Stream<Path> files = Files.walk(root)) {
                    for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                        if (file.getFileName().toString().equals(AUTHORITY_FILE)) continue;
                        collectViolations(repoRoot, file, needle, violations);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
            "spell the form path prefix through MaterialFormKeys instead; found:\n  "
                + String.join("\n  ", violations));
    }

    private static void collectViolations(Path repoRoot, Path file, String needle,
            List<String> violations) throws IOException {
        String[] lines = stripComments(Files.readString(file)).split("\n", -1);
        for (int index = 0; index < lines.length; index++) {
            if (lines[index].contains(needle)) {
                violations.add(repoRoot.relativize(file) + ":" + (index + 1));
            }
        }
    }

    /**
     * Blanks comments while preserving line structure and string literals, so reported line numbers
     * stay accurate and a {@code //} or {@code /*} inside a literal is left alone.
     */
    private static String stripComments(String source) {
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
