// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class HandlerRecipeRuleAuditGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void trackedAuditIsDeterministicAndKeepsAmbiguousOneToYNonTerminal() throws IOException {
        Path root = repoRoot();
        String generated = HandlerRecipeRuleAuditGenerator.generate(root, legacyRoot(), legacyCommit(root));
        assertEquals(Files.readString(root.resolve(HandlerRecipeRuleAuditGenerator.OUTPUT), StandardCharsets.UTF_8), generated);

        // Regression guard (CONVENTIONS 8.5, .gitattributes *.json eol=lf): the
        // tracked audit is LF-only regardless of OS defaults, so generation must
        // never embed the platform line separator.
        assertFalse(generated.contains("\r"),
            "rendered audit must use LF only, found CR (System.lineSeparator leak)");
        JsonObject audit = JsonParser.parseString(generated).getAsJsonObject();
        assertEquals(64, audit.get("sourceEntryCount").getAsInt());
        assertEquals(64, audit.get("ruleCount").getAsInt());
        assertEquals(45, audit.get("runtimeRuleCount").getAsInt());
        assertEquals(19, audit.get("auditOnlyRuleCount").getAsInt());
        assertEquals("NOT_MODELED", audit.getAsJsonObject("auditOnlyBlocker")
            .get("legacyEmptySlotModuloSelector").getAsString());
        assertFalse(audit.getAsJsonObject("auditOnlyBlocker").get("terminalEligible").getAsBoolean());
        assertEquals(19, audit.getAsJsonObject("auditOnlyBlocker").getAsJsonArray("sourceLines").size());
    }

    @Test
    void missingPinnedBlobRepoFailsParity(@TempDir(cleanup = CleanupMode.NEVER) Path temp) throws IOException {
        // D165 blob contract: the generator fingerprints the pinned revision's
        // git blob content, so a legacy root that is not a resolvable git
        // repository must fail the audit instead of silently falling back to
        // working-tree bytes.
        assertThrows(IOException.class, () -> HandlerRecipeRuleAuditGenerator.generate(
            repoRoot(), temp, legacyCommit(repoRoot())
        ));
    }

    @Test
    void pinnedSourceFingerprintIsBlobContentAndCheckoutIndependent() throws IOException {
        // D165 / issue #355 regression: the fingerprint equals the pinned
        // revision's blob content SHA-256 on every checkout (LF or CRLF), so
        // the committed ledger reproduces across environments. Working-tree
        // bytes (which differ under core.autocrlf=true) must never leak in.
        String fingerprint;
        try (LegacyGitBlobDigests blobs = LegacyGitBlobDigests.open(legacyRoot())) {
            String commit = legacyCommit(repoRoot());
            fingerprint = blobs.sha256(commit, HandlerCraftingRuleCatalog.LEGACY_SOURCE);
            assertEquals(fingerprint,
                blobs.sha256(commit, HandlerCraftingRuleCatalog.LEGACY_SOURCE));
        }
        assertEquals("b6e4973cd8fe16038868f6fafd28528234b8299c6da8f448aad18414055c382b",
            fingerprint);
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private static Path legacyRoot() {
        return Path.of(System.getProperty("gt6modern.handlerLegacyRoot"));
    }

    private static String legacyCommit(Path root) throws IOException {
        return Files.readString(root.resolve("gradle.properties"), StandardCharsets.UTF_8).lines()
            .filter(line -> line.startsWith("legacy_reference_commit="))
            .map(line -> line.substring("legacy_reference_commit=".length()).trim())
            .findFirst().orElseThrow();
    }
}