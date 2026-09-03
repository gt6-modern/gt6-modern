// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyRecipeCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    private static final String SAMPLE = """
        public class Loader_Sample {
            void run() {
                // RM.Mortar.addRecipe1(T, 16, 16, IL.Comment_Only.get(0), NI);
                RM.Mortar.addRecipe1(T, 16, 16, IL.Stick.get(1),
                    OM.dust(MT.Wood, 2));
                RM.Crusher.addRecipe1(T, 16, 64,
                    new long[] {10000, 1500},
                    OP.rockGt.mat(MT.Stone, 4),
                    OP.dustSmall.mat(MT.Stone, 1));
                RM.Sifting.addRecipe1(F, 16, 200, aOreStack, aDust);
                for (int i = 0; i < 10; i++) {
                    RM.Mixer.addRecipe1(T, 16, 32, ST.tag(i), NI);
                }
                tRecipeMap.addRecipe1(T, T, F, F, F, tEUt, 128, ST.tag(0), NF, NI);
                RM.Smelter.addRecipe0(T, 16, 16, FL.make("molten.copper", 1),
                    FL.make("molten.annealedcopper", 1), ZL_IS);
                RM.Canner.addFakeRecipe(T, 16, 16, NI);
                for (FluidStack tDye : DYE_FLUIDS[1]) RM.Bath.addRecipe1(T, 0, 16, ST.make(Blocks.grass, 1, W), FL.mul(tDye, 1, 24, T), NF, ST.make(BlocksGT.Grass, 1, 0));
                GameRegistry.addRecipe(new AdvancedCraftingTool(), new Object[] {a, b});
                RM.Crusher.addRecipe(T, ST.array(tInput), tOutput, NI, ZL_LONG, ZL_FS, ZL_FS, 64, 16, 0);
            }
        }
        """;

    @Test
    void commentCallsAreIgnoredAndMultiLineCallsAreJoined() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        assertEquals(9, entries.size(), "commented and fake calls must not produce entries");
        LegacyRecipeCatalogGenerator.RecipeEntry mortar = entries.get(0);
        assertEquals("src/main/java/gregtech/loaders/c/Loader_Sample.java", mortar.sourcePath());
        assertEquals(4, mortar.sourceLine());
        assertEquals("Mortar", mortar.mapSymbol());
        assertEquals("simple", mortar.family());
        assertEquals(16L, mortar.eut());
        assertEquals(16L, mortar.duration());
        assertEquals("resolved", mortar.status());
        // The multi-line argument list was joined and normalized.
        assertEquals("OM.dust(MT.Wood, 2)", mortar.args().get(4).text());
    }

    @Test
    void chanceArraysAndFluidArgumentsAreParsed() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        LegacyRecipeCatalogGenerator.RecipeEntry crusher = entries.get(1);
        assertEquals("Crusher", crusher.mapSymbol());
        assertEquals(List.of(10000L, 1500L), crusher.chanceParse().chances());
        assertEquals("resolved", crusher.status());
        assertTrue(crusher.args().get(3).kind().equals("chance-array"));

        LegacyRecipeCatalogGenerator.RecipeEntry smelter = entries.get(5);
        assertEquals("Smelter", smelter.mapSymbol());
        assertEquals("resolved", smelter.status());
        assertEquals("symbol", smelter.args().get(3).kind());
        assertTrue(smelter.args().get(3).text().startsWith("FL.make(\"molten.copper\""));
    }

    @Test
    void unresolvedClassificationsCarryReasons() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        LegacyRecipeCatalogGenerator.RecipeEntry dynamic = entries.get(2);
        assertEquals("Sifting", dynamic.mapSymbol());
        assertEquals("unresolved", dynamic.status());
        assertEquals("dynamic-argument", dynamic.reason());
        assertNull(dynamic.chanceParse().chances());

        LegacyRecipeCatalogGenerator.RecipeEntry loop = entries.get(3);
        assertEquals("Mixer", loop.mapSymbol());
        assertEquals("unresolved", loop.status());
        assertEquals("loop-context", loop.reason());

        LegacyRecipeCatalogGenerator.RecipeEntry passThrough = entries.get(4);
        assertEquals("", passThrough.mapSymbol());
        assertEquals("tRecipeMap", passThrough.receiver());
        assertEquals("unresolved", passThrough.status());
        assertEquals("non-rm-receiver", passThrough.reason());
        assertEquals("extended", passThrough.family());
        assertNull(passThrough.eut());
        assertEquals(128L, passThrough.duration());
    }

    @Test
    void braceLessLoopBodiesAreLoopContext() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        // Mirrors Loader_Recipes_Other.java L467: for (...) RM.Bath.addRecipe1(...);
        LegacyRecipeCatalogGenerator.RecipeEntry bath = entries.get(6);
        assertEquals("Bath", bath.mapSymbol());
        assertEquals("unresolved", bath.status());
        assertEquals("loop-context", bath.reason(),
            "brace-less single-statement loop body must classify as loop-context");
    }

    @Test
    void nonRmRawReceiverIsUnknownWithoutSignatureFields() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        // Vanilla GameRegistry.addRecipe: not an RM map — must not inherit the
        // raw template (flags.optimize shows argument 0, eut from index 8...).
        LegacyRecipeCatalogGenerator.RecipeEntry vanilla = entries.get(7);
        assertEquals("GameRegistry", vanilla.receiver());
        assertEquals("", vanilla.mapSymbol());
        assertEquals("unresolved", vanilla.status());
        assertEquals("non-rm-receiver", vanilla.reason());
        assertEquals("unknown", vanilla.family());
        assertNull(vanilla.eut());
        assertNull(vanilla.duration());
        assertNull(vanilla.specialValue());
        assertTrue(vanilla.flags().get("optimize").isJsonNull(),
            "non-RM receiver must not extract signature flags");

        // RM raw addRecipe still gets the raw template.
        LegacyRecipeCatalogGenerator.RecipeEntry rmRaw = entries.get(8);
        assertEquals("Crusher", rmRaw.mapSymbol());
        assertEquals("raw", rmRaw.family());
        assertEquals(64L, rmRaw.duration());
        assertEquals(16L, rmRaw.eut());
        assertEquals(0L, rmRaw.specialValue());
        assertEquals("unresolved", rmRaw.status());
        assertEquals("dynamic-argument", rmRaw.reason());
    }

    @Test
    void symbolResolutionUsesArbitrationTablesOnly() {
        List<LegacyRecipeCatalogGenerator.RecipeEntry> entries = entries();
        // OM/IL have no arbitration table: symbol recorded, resolution unresolved.
        LegacyRecipeCatalogGenerator.ArgInfo omArg = entries.get(0).args().get(4);
        assertEquals("unresolved", omArg.resolution().get("status").getAsString());
        // FL.make resolves through the real fluid catalog table.
        JsonObject fluidResolution = entries().get(5).args().get(3).resolution();
        assertEquals("resolved", fluidResolution.get("status").getAsString());
        assertTrue(fluidResolution.get("target").getAsString().startsWith("gt6modern:"));
    }

    @Test
    void fullCatalogGenerationIsDeterministic() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyRecipeCatalogGenerator.generate(root);
        var second = LegacyRecipeCatalogGenerator.generate(root);
        assertEquals(first.files(), second.files());

        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/recipe-catalog-summary.json")).getAsJsonObject();
        assertTrue(summary.get("totalCalls").getAsLong() > 2800,
            "legacy loaders contain thousands of addRecipe-family calls");
        assertTrue(summary.get("extractedEntries").getAsLong() > 1000);
        assertTrue(summary.get("skippedFakeCalls").getAsLong() >= 21);
        assertTrue(summary.get("skippedCompatCalls").getAsLong() > 0);
        assertTrue(summary.get("skippedRmHelperCalls").getAsLong() > 0);
        JsonObject byStatus = summary.getAsJsonObject("byStatus");
        assertTrue(byStatus.get("resolved").getAsLong() > 0);
        assertTrue(byStatus.get("unresolved").getAsLong() > 0);
        assertTrue(summary.getAsJsonObject("unresolvedReasons").size() >= 2);
        assertTrue(summary.getAsJsonObject("unresolvedByFile").size() >= 2);

        JsonObject catalog = JsonParser.parseString(first.files().get(
            "migration/generated/recipe-catalog.json")).getAsJsonObject();
        catalog.getAsJsonArray("recipeCalls").forEach(element -> {
            JsonObject entry = element.getAsJsonObject();
            String status = entry.get("status").getAsString();
            if (status.equals("resolved")) {
                assertTrue(!entry.get("euPerTick").isJsonNull(), "resolved needs euPerTick");
                assertTrue(!entry.get("duration").isJsonNull(), "resolved needs duration");
            } else {
                assertTrue(entry.has("unresolvedReason"),
                    "unresolved needs a reason: " + entry.get("source"));
            }
        });
    }

    private static List<LegacyRecipeCatalogGenerator.RecipeEntry> entries() {
        String sanitized = JavaSourceSanitizer.stripComments(SAMPLE);
        List<Integer> lineStarts = LegacyRecipeCatalogGenerator.lineStarts(sanitized);
        List<int[]> loops = LegacyRecipeCatalogGenerator.loopRegions(sanitized);
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
            "([A-Za-z_$][A-Za-z0-9_$.]*)\\s*\\.\\s*(addRecipe\\d*|addFakeRecipe)\\s*\\("
        ).matcher(sanitized);
        List<LegacyRecipeCatalogGenerator.RecipeEntry> result = new java.util.ArrayList<>();
        while (matcher.find()) {
            if (matcher.group(2).equals("addFakeRecipe")) continue;
            int open = sanitized.indexOf('(', matcher.end() - 1);
            int close = LegacyRecipeCatalogGenerator.closeParen(sanitized, open);
            List<String> args = LegacyRecipeCatalogGenerator.splitArguments(
                sanitized.substring(open + 1, close));
            LegacyRecipeCatalogGenerator.RecipeEntry entry =
                LegacyRecipeCatalogGenerator.classify(
                    "src/main/java/gregtech/loaders/c/Loader_Sample.java",
                    LegacyRecipeCatalogGenerator.line(lineStarts, matcher.start()),
                    matcher.group(1), matcher.group(2), args,
                    LegacyRecipeCatalogGenerator.inLoop(loops, matcher.start()),
                    realTables());
            if (entry != null) result.add(entry);
        }
        return result;
    }

    private static LegacyRecipeCatalogGenerator.SymbolTables realTables() {
        try {
            Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
            return LegacyRecipeCatalogGenerator.SymbolTables.from(
                JsonParser.parseString(java.nio.file.Files.readString(
                    root.resolve("migration/generated/material-catalog.json"))).getAsJsonObject(),
                JsonParser.parseString(java.nio.file.Files.readString(
                    root.resolve("migration/generated/form-item-block-catalog.json"))).getAsJsonObject(),
                JsonParser.parseString(java.nio.file.Files.readString(
                    root.resolve("migration/generated/fluid-catalog.json"))).getAsJsonObject());
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
