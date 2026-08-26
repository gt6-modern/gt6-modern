// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class WorldgenAuditDriverClassificationTest {
    private static final Pattern QUOTED_GT6_ID = Pattern.compile(
        "'(gt6modern:[^']+)'"
    );

    @Test
    void shellAndPowerShellDriversClassifyEveryTrackedDecorationOutsideOreTotal()
            throws IOException {
        Path repository = repositoryRoot();
        Set<String> expected = WorldgenAuditPolicy.GT6_DECOR_BLOCKS.stream()
            .map(Object::toString)
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new));

        assertEquals(
            expected,
            quotedIds(
                Files.readString(repository.resolve("qa/run-worldgen-audit.sh")),
                "my @decor_ids = (",
                ");"
            )
        );
        assertEquals(
            expected,
            quotedIds(
                Files.readString(repository.resolve("qa/run-worldgen-audit.ps1")),
                "$decorBlockIds = @(",
                ")"
            )
        );
    }

    private static Set<String> quotedIds(String source, String start, String end) {
        int startIndex = source.indexOf(start);
        assertTrue(startIndex >= 0, "Missing decoration-list start: " + start);
        int endIndex = source.indexOf(end, startIndex + start.length());
        assertTrue(endIndex >= 0, "Missing decoration-list end: " + end);

        TreeSet<String> ids = new TreeSet<>();
        var matcher = QUOTED_GT6_ID.matcher(source.substring(startIndex, endIndex));
        while (matcher.find()) {
            ids.add(matcher.group(1));
        }
        return Set.copyOf(ids);
    }

    private static Path repositoryRoot() {
        Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(workingDirectory.resolve("qa"))) {
            return workingDirectory;
        }
        Path parent = workingDirectory.getParent();
        assertTrue(parent != null && Files.isDirectory(parent.resolve("qa")));
        return parent;
    }
}
