// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class HandlerRecipeRuleAuditPinnedInputTest {

    private static final List<String> METADATA = List.of(
        "migration/generated/legacy-inventory.json",
        "migration/generated/form-item-block-catalog.json",
        "migration/reviewed/batch-014-handler-rules.json"
    );
    private static final String SOURCE = HandlerCraftingRuleCatalog.LEGACY_SOURCE;

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void auditUsesPinnedSourceAcrossLfCrlfAndDirtyWorkingTree(@TempDir(cleanup = CleanupMode.NEVER) Path temp)
            throws IOException {
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path legacyRoot = Path.of(System.getProperty("gt6modern.handlerLegacyRoot"));
        String commit = BlobDigestTestSupport.legacyCommit(repoRoot);

        Path fixture = temp.resolve("fixture");
        PinnedInputFixtures.copyMetadata(repoRoot, fixture, METADATA);
        PinnedInputFixtures.clonePinnedBlobs(
            legacyRoot, fixture.resolve("legacy-reference"), commit, List.of(SOURCE));

        Path source = fixture.resolve("legacy-reference").resolve(SOURCE);
        byte[] pinned = Files.readAllBytes(source);
        byte[] lfBytes = PinnedInputFixtures.withLineEndings(pinned, "\n");
        byte[] crlfBytes = PinnedInputFixtures.withLineEndings(pinned, "\r\n");
        assertTrue(new String(crlfBytes, StandardCharsets.UTF_8).contains("\r"),
            "CRLF fixture must contain carriage returns");
        assertNotEquals(new String(lfBytes, StandardCharsets.UTF_8),
            new String(crlfBytes, StandardCharsets.UTF_8),
            "LF and CRLF fixture bytes must differ");

        // Baseline is the real repo's generator output on the untouched checkout.
        String expected = HandlerRecipeRuleAuditGenerator.generate(
            repoRoot, legacyRoot, BlobDigestTestSupport.legacyCommit(repoRoot));
        assertFalse(expected.contains("\r"), "rendered audit must be LF-only");

        Files.write(source, lfBytes);
        assertEquals(expected, HandlerRecipeRuleAuditGenerator.generate(
            fixture, fixture.resolve("legacy-reference"), commit),
            "LF checkout must not change generated audit");

        Files.write(source, crlfBytes);
        assertEquals(expected, HandlerRecipeRuleAuditGenerator.generate(
            fixture, fixture.resolve("legacy-reference"), commit),
            "CRLF working-tree bytes must not change generated audit");

        // Destructive dirty write: if working-tree bytes leaked into the parse
        // or fingerprint, the rule count / digest would change or fail here.
        Files.writeString(source, "dirty working tree sentinel\n", StandardCharsets.UTF_8);
        assertEquals(expected, HandlerRecipeRuleAuditGenerator.generate(
            fixture, fixture.resolve("legacy-reference"), commit),
            "Dirty working-tree source must not change generated audit");
    }
}