// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Bypass count for the #392 resolver. The number is a ratchet: migrating a direct lookup to
 * {@link MaterialIdentityResolver#supportsForm} lowers it, adding one fails the core lane.
 */
class MaterialIdentityResolverBypassTest {
    private static final int BASELINE = 16;
    private static final Pattern BYPASS =
        Pattern.compile("CompleteContentCatalog\\.loadDefault\\(\\)\\.supports\\(");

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
                    List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                    for (int index = 0; index < lines.size(); index++) {
                        if (BYPASS.matcher(stripComment(lines.get(index))).find()) {
                            hits.add(root.relativize(file) + ":" + (index + 1));
                        }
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

    private static String stripComment(String line) {
        int marker = line.indexOf("//");
        String code = marker >= 0 ? line.substring(0, marker) : line;
        String trimmed = code.trim();
        if (trimmed.startsWith("*") || trimmed.startsWith("/*")) return "";
        return code;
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
