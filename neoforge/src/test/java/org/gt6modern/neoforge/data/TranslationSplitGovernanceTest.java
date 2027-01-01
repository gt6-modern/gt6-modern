// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * B10 (#393 phase 1): {@code StarterTranslations} was split by domain into sibling
 * package-private classes and now only delegates. This guard pins the phase-one acceptance:
 * the public class stays a small delegating shell (&lt; 500 lines), every domain class exists
 * as its own source file, and the generated {@code en_us} / {@code zh_cn} catalogs are
 * byte-identical to the reviewed outputs, including authorized additions (their SHA-256 is recorded here).
 */
class TranslationSplitGovernanceTest {
    /**
     * SHA-256 of reviewed catalogs including the two authorized B03 Transformer direction
     * keys, the four B06 bumble tooltip/thermometer keys, the 33 B06 bumble bee tooltip
     * keys and the fourteen B06 Bumbliary/Bumblelyzer GUI state keys.
     */
    private static final String EN_US_SHA256 =
        "7130fcb3cf1ff54ed25e13e27c46d71d4825d1b13a2b12a4a63aa967e3d7e484";
    private static final String ZH_CN_SHA256 =
        "5cd46b6f0ed8225b8c98712ef6e43a9bff7896ee3bbbeafbd11172dffae57c52";
    private static final String[] DOMAIN_CLASSES = {
        "StarterInterfaceTranslations", "StarterBumbleTranslations", "StarterWorldTranslations",
        "StarterCatalogTranslations", "StarterMachineNameTranslations", "StarterMaterialTerms",
        "StarterBootstrapTranslations"
    };

    @Test
    void publicCatalogClassIsASmallDelegatingShell() throws IOException {
        Path source = repoRoot().resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java");
        assertTrue(Files.isRegularFile(source), "StarterTranslations.java exists");
        long lines = Files.readAllLines(source, StandardCharsets.UTF_8).size();
        assertTrue(lines < 500, "phase 1 acceptance: main class must stay below 500 lines, was " + lines);
        String text = Files.readString(source, StandardCharsets.UTF_8);
        assertTrue(text.contains("public static Map<String, String> catalog(String locale)"),
            "public catalog entry point retained");
        assertTrue(text.contains("StarterBootstrapTranslations.addBootstrapTranslations(translations, locale)"),
            "catalog delegates to the split classes");
    }

    @Test
    void everyDomainClassExistsAsItsOwnSourceFile() throws IOException {
        Path dir = repoRoot().resolve("neoforge/src/main/java/org/gt6modern/neoforge/data");
        for (String name : DOMAIN_CLASSES) {
            Path source = dir.resolve(name + ".java");
            assertTrue(Files.isRegularFile(source), "missing split class " + name);
            String text = Files.readString(source, StandardCharsets.UTF_8);
            assertTrue(text.contains("final class " + name), name + " declares its own class");
            assertTrue(text.contains("private " + name + "()"), name + " keeps a private constructor");
        }
    }

    @Test
    void generatedCatalogsAreByteIdenticalToThePreSplitOutputs() throws IOException, NoSuchAlgorithmException {
        Path lang = repoRoot().resolve("neoforge/src/generated/resources/assets/gt6modern/lang");
        assertEquals(EN_US_SHA256, sha256(lang.resolve("en_us.json")),
            "en_us.json drifted after the translation split");
        assertEquals(ZH_CN_SHA256, sha256(lang.resolve("zh_cn.json")),
            "zh_cn.json drifted after the translation split");
    }

    /**
     * The committed JSON hashes only catch a regenerated-file change. This compares the live
     * {@link StarterTranslations#catalog(String)} output with the committed language files entry
     * by entry, so a missed delegation or a changed value fails even when {@code runData} was
     * not re-run (the compiled catalog is what the client actually serves).
     */
    @Test
    void liveCatalogMatchesTheCommittedLanguageFilesEntryForEntry() throws IOException {
        for (String locale : new String[] {StarterTranslations.EN_US, StarterTranslations.ZH_CN}) {
            Path lang = repoRoot().resolve("neoforge/src/generated/resources/assets/gt6modern/lang")
                .resolve(locale + ".json");
            Map<String, String> live = StarterTranslations.catalog(locale);
            Map<String, String> committed;
            try (var reader = Files.newBufferedReader(lang, StandardCharsets.UTF_8)) {
                com.google.gson.JsonObject object = com.google.gson.JsonParser.parseReader(reader)
                    .getAsJsonObject();
                committed = new java.util.TreeMap<>();
                for (var entry : object.entrySet()) {
                    committed.put(entry.getKey(), entry.getValue().getAsString());
                }
            }
            assertEquals(committed.size(), live.size(),
                locale + ": live catalog and committed language file have different key counts");
            assertEquals(committed, live,
                locale + ": live catalog differs from the committed language file (missed delegation or changed value)");
        }
    }

    @Test
    void splitKeepsBothLocalesAndDistinctTranslations() {
        Map<String, String> english = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        assertTrue(english.size() > 1000, "en_us catalog non-trivial");
        assertEquals(english.keySet(), chinese.keySet(), "en_us and zh_cn key sets stay aligned");
        assertNotEquals(english, chinese, "the two locales stay distinct");
        assertEquals("GT6 Modern", english.get("itemGroup.gt6modern"));
        assertEquals("GT6 现代机械", chinese.get("itemGroup.gt6modern"));
    }

    private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(Files.readAllBytes(file)));
    }

    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found above " + System.getProperty("user.dir"));
        }
        return dir;
    }
}
