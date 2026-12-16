// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Bypass count for the #392 resolver. The number is a ratchet: migrating a direct lookup to
 * {@link MaterialIdentityResolver#supportsForm} lowers it, adding one fails the core lane.
 *
 * <p>The scan is whitespace-tolerant over the whole file, so a call split across lines
 * ({@code CompleteContentCatalog.loadDefault()} followed by {@code .supports(...)}) counts
 * just like the single-line form. Comments are blanked before matching and keep their
 * newlines, so reported line numbers stay correct.</p>
 */
class MaterialIdentityResolverBypassTest {
    /** Current count over core and neoforge main sources; the ratchet only goes down. */
    private static final int BASELINE = 21;
    private static final Pattern BYPASS = Pattern.compile(
        "CompleteContentCatalog\\s*\\.\\s*loadDefault\\s*\\(\\s*\\)\\s*\\.\\s*supports\\s*\\(");
    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LINE_COMMENT = Pattern.compile("(?m)//[^\\n]*");

    @Test
    void directCatalogSupportsCallsDoNotIncrease() throws IOException {
        Path root = repoRoot();
        List<String> hits = new ArrayList<>();
        for (String module : List.of("core", "neoforge")) {
            Path sources = root.resolve(module).resolve("src/main/java");
            if (!Files.isDirectory(sources)) continue;
            try (Stream<Path> files = Files.walk(sources)) {
                for (Path file : files.filter(path -> path.toString().endsWith(".java"))
                        .filter(path -> !path.getFileName().toString().equals("MaterialIdentityResolver.java"))
                        .sorted().toList()) {
                    String source = Files.readString(file, StandardCharsets.UTF_8);
                    for (int line : bypassLines(source)) {
                        hits.add(root.relativize(file) + ":" + line);
                    }
                }
            }
        }
        System.out.println("MaterialIdentityResolver bypass count: " + hits.size()
            + " (baseline " + BASELINE + ")");
        assertTrue(hits.size() <= BASELINE,
            "Direct CompleteContentCatalog.loadDefault().supports( sites rose to " + hits.size()
                + " (baseline " + BASELINE + "); new code must call MaterialIdentityResolver.supportsForm: \n"
                + String.join("\n", hits));
    }

    @Test
    void theDetectorCountsASingleLineCall() {
        String source = "class A {\n"
            + "  boolean b = CompleteContentCatalog.loadDefault().supports(material, form);\n"
            + "}\n";
        assertEquals(List.of(2), bypassLines(source));
    }

    @Test
    void theDetectorCountsASplitLineCall() {
        String source = "class A {\n"
            + "  boolean b = org.gt6modern.core.content.CompleteContentCatalog.loadDefault()\n"
            + "      .supports(material, form);\n"
            + "}\n";
        assertEquals(List.of(2), bypassLines(source),
            "a call whose .supports( is on the next line must still be counted");
    }

    @Test
    void theDetectorIgnoresCommentedMentions() {
        assertEquals(List.of(), bypassLines(
            "// CompleteContentCatalog.loadDefault().supports(material, form)\nclass A {}\n"));
        assertEquals(List.of(), bypassLines(
            "/*\n CompleteContentCatalog.loadDefault().supports(material, form)\n*/\nclass A {}\n"));
    }

    /** 1-based line numbers of every whitespace-tolerant bypass match in {@code source}. */
    static List<Integer> bypassLines(String source) {
        String code = withoutComments(source);
        List<Integer> lines = new ArrayList<>();
        Matcher matcher = BYPASS.matcher(code);
        while (matcher.find()) {
            int line = 1;
            for (int i = 0; i < matcher.start(); i++) {
                if (code.charAt(i) == '\n') line++;
            }
            lines.add(line);
        }
        return lines;
    }

    /** Blanks out comments while preserving their newlines so line numbers stay valid. */
    static String withoutComments(String source) {
        StringBuilder kept = new StringBuilder();
        Matcher block = BLOCK_COMMENT.matcher(source);
        int last = 0;
        while (block.find()) {
            kept.append(source, last, block.start());
            kept.append(block.group().replaceAll("[^\\n]", " "));
            last = block.end();
        }
        kept.append(source, last, source.length());
        return LINE_COMMENT.matcher(kept).replaceAll("");
    }

    private static Path repoRoot() {
        String configured = System.getProperty("gt6modern.repoRoot");
        if (configured != null && !configured.isBlank()) {
            Path root = Path.of(configured).toAbsolutePath().normalize();
            if (Files.isRegularFile(root.resolve("settings.gradle"))) return root;
            throw new IllegalStateException("gt6modern.repoRoot=" + configured + " has no settings.gradle");
        }
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("settings.gradle"))) return current;
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate the gt6modern repository root above "
            + Path.of("").toAbsolutePath());
    }
}
