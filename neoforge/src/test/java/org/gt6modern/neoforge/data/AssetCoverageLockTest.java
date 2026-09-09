// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * T127H-ASSET-COVERAGE lock: every GT6-owned block/item registration must
 * have a non-empty generated blockstate (blocks), item model and a
 * resolvable translation in BOTH en_us and zh_cn. Machine and transport
 * registrations resolve through their designed parameterized family keys
 * ({@code machine.gt6modern.<family>} / {@code transport.gt6modern.<family>});
 * everything else through the per-id {@code block./item.gt6modern.<path>}
 * keys. This is the regression lock for the issue #38/#39 asset-surface
 * class of defects (missing sprite/blockstate/translation discovered only
 * at render time).
 *
 * <p>Known semantic backlog locked here on purpose: exactly 1354
 * {@code material.gt6modern.*} keys currently have zh_cn == en_us
 * (untranslated legacy proper nouns); the count and the key-domain are
 * asserted so any new untranslated surface beyond that backlog fails this
 * test. The nine world-placed LiquidBlocks (six D096 fluid-spring bodies
 * via {@link Gt6Blocks#fluidBodyBlocks()} and three D097 surface waters via
 * {@link Gt6Blocks#surfaceWaterBlocks()}, blockstates fixed by #46/#47) are
 * part of the census and each resolve through a per-id
 * {@code block.gt6modern.<path>} key.</p>
 */
class AssetCoverageLockTest {
    private static final Map<String, String> EN = loadLang("en_us");
    private static final Map<String, String> ZH = loadLang("zh_cn");

    @Test
    void everyRegisteredBlockHasABlockstateAndATranslation() {
        Map<String, String> blocks = new LinkedHashMap<>();
        putAll(blocks, "bedrockOreFloorBlocks", Gt6Blocks.bedrockOreFloorBlocks());
        putAll(blocks, "oreBlocks", Gt6Blocks.oreBlocks());
        putAll(blocks, "stoneLayerBlocks", Gt6Blocks.stoneLayerBlocks());
        putAll(blocks, "stoneLayerOreBlocks", Gt6Blocks.stoneLayerOreBlocks());
        putAll(blocks, "decorBlocks", Gt6Blocks.decorBlocks());
        putAll(blocks, "fluidBodyBlocks", Gt6Blocks.fluidBodyBlocks());
        putAll(blocks, "surfaceWaterBlocks", Gt6Blocks.surfaceWaterBlocks());
        putAll(blocks, "coloredClayPitBlocks", Gt6Blocks.coloredClayPitBlocks());
        putAll(blocks, "netherCrystalBlocks", Gt6Blocks.netherCrystalBlocks());
        putAll(blocks, "catalogFormBlocks", Gt6Blocks.catalogFormBlocks());
        putAll(blocks, "catalogStandaloneBlocks", Gt6Blocks.catalogStandaloneBlocks());
        putAll(blocks, "catalogTransportBlocks", Gt6Blocks.catalogTransportBlocks());
        putAll(blocks, "machineBlocks", Gt6Blocks.machineBlocks());
        for (var entry : blocks.entrySet()) {
            String path = entry.getKey();
            assertTrue(
                resourceNonEmpty("assets/gt6modern/blockstates/" + path + ".json"),
                () -> "missing/empty blockstate for " + path + " (" + entry.getValue() + ")"
            );
            assertTranslatable(path, true, entry.getValue());
        }
    }

    @Test
    void everyRegisteredItemHasAModelAndATranslation() {
        Map<String, String> items = new LinkedHashMap<>();
        putAll(items, "materialFormItems", Gt6Items.materialFormItems());
        putAll(items, "oreBlockItems", Gt6Items.oreBlockItems());
        putAll(items, "stoneLayerBlockItems", Gt6Items.stoneLayerBlockItems());
        putAll(items, "decorBlockItems", Gt6Items.decorBlockItems());
        putAll(items, "coloredClayPitBlockItems", Gt6Items.coloredClayPitBlockItems());
        putAll(items, "netherCrystalBlockItems", Gt6Items.netherCrystalBlockItems());
        putAll(items, "catalogFormItems", Gt6Items.catalogFormItems());
        putAll(items, "catalogStandaloneItems", Gt6Items.catalogStandaloneItems());
        putAll(items, "catalogTransportItems", Gt6Items.catalogTransportItems());
        putAll(items, "catalogMachineBlockItems", Gt6Items.catalogMachineBlockItems());
        putAll(items, "fluidBuckets", Gt6Items.fluidBuckets());
        for (var entry : items.entrySet()) {
            String path = entry.getKey();
            assertTrue(
                resourceNonEmpty("assets/gt6modern/models/item/" + path + ".json"),
                () -> "missing/empty item model for " + path + " (" + entry.getValue() + ")"
            );
        }
        // Item translation resolution needs the block/item prefix split:
        // block items are named through the block.* domain.
        Map<String, String> blocks = new LinkedHashMap<>();
        putAll(blocks, "blocks", Gt6Blocks.oreBlocks());
        putAll(blocks, "blocks", Gt6Blocks.stoneLayerBlocks());
        putAll(blocks, "blocks", Gt6Blocks.stoneLayerOreBlocks());
        putAll(blocks, "blocks", Gt6Blocks.decorBlocks());
        putAll(blocks, "blocks", Gt6Blocks.fluidBodyBlocks());
        putAll(blocks, "blocks", Gt6Blocks.surfaceWaterBlocks());
        putAll(blocks, "blocks", Gt6Blocks.coloredClayPitBlocks());
        putAll(blocks, "blocks", Gt6Blocks.netherCrystalBlocks());
        putAll(blocks, "blocks", Gt6Blocks.catalogFormBlocks());
        putAll(blocks, "blocks", Gt6Blocks.catalogStandaloneBlocks());
        putAll(blocks, "blocks", Gt6Blocks.catalogTransportBlocks());
        putAll(blocks, "blocks", Gt6Blocks.machineBlocks());
        for (var entry : items.entrySet()) {
            assertTranslatable(entry.getKey(), blocks.containsKey(entry.getKey()), entry.getValue());
        }
    }

    @Test
    void languageCatalogsAreKeyIdenticalAndNonBlank() {
        assertEquals(EN.size(), ZH.size(), "en_us/zh_cn key counts must match");
        assertEquals(EN.keySet(), ZH.keySet(), "en_us/zh_cn key sets must be identical");
        EN.forEach((key, value) -> assertTrue(
            value != null && !value.isBlank(),
            () -> "blank en_us value: " + key
        ));
        ZH.forEach((key, value) -> assertTrue(
            value != null && !value.isBlank(),
            () -> "blank zh_cn value: " + key
        ));
    }

    @Test
    void untranslatedChineseBacklogIsExactlyTheLegacyMaterialProperNouns() {
        Map<String, String> identical = new TreeMap<>();
        EN.forEach((key, value) -> {
            if (value.equals(ZH.get(key))) {
                identical.put(key, value);
            }
        });
        // T127H-TERMS terminal state after five batches (214 + 300 + 300 +
        // 300 + 226 = 1340 translated): the zh==en surface is EXACTLY the
        // 14-element superheavy whitelist. Their standard Simplified Chinese
        // names need CJK-extension glyphs that the vanilla font cannot
        // render (tofu), so they keep the English fallback per the captain
        // font-safety ruling (2026-08-30, recorded with the batch-5 PR);
        // upgrade when a client CJK-ext font policy exists.
        java.util.Set<String> superheavyWhitelist = java.util.Set.of(
            "material.gt6modern.bohrium", "material.gt6modern.dubnium",
            "material.gt6modern.seaborgium", "material.gt6modern.rutherfordium",
            "material.gt6modern.hassium", "material.gt6modern.darmstadtium",
            "material.gt6modern.roentgenium", "material.gt6modern.meitnerium",
            "material.gt6modern.nihonium", "material.gt6modern.flerovium",
            "material.gt6modern.flerovium_298", "material.gt6modern.livermorium",
            "material.gt6modern.moscovium", "material.gt6modern.oganesson"
        );
        assertEquals(
            superheavyWhitelist,
            identical.keySet(),
            "zh_cn==en_us must be exactly the 14-element superheavy font whitelist"
        );
        long translatedMaterials = EN.keySet().stream()
            .filter(key -> key.startsWith("material.gt6modern."))
            .filter(key -> !EN.get(key).equals(ZH.get(key)))
            .count();
        assertTrue(
            translatedMaterials >= 1300,
            () -> "translated material.gt6modern.* floor 1300, measured " + translatedMaterials
        );
    }

    @Test
    void vanillaAlignedAndCollisionFreeTermsStayStable() {
        // R1 review finding: flint must use the vanilla zh name 燧石 (the
        // fix lands with the batch-1 rework); firestone must never collide
        // with flint, so it renders 火焰石; chert stays distinct as 燧石岩.
        assertEquals("火焰石", ZH.get("material.gt6modern.firestone"), "firestone zh name");
        if (ZH.containsKey("material.gt6modern.flint")) {
            assertEquals("燧石", ZH.get("material.gt6modern.flint"), "flint vanilla zh name");
            assertEquals("燧石岩", ZH.get("material.gt6modern.chert"), "chert distinct zh name");
            assertTrue(
                !ZH.get("material.gt6modern.firestone").equals(ZH.get("material.gt6modern.flint")),
                "firestone/flint display-name collision"
            );
        }
    }

    @Test
    void materialCatalogHasNoDuplicateSimplifiedChineseDisplayNames() {
        // R2 review finding: the R1 collision guard only covered
        // firestone/flint. This scans the WHOLE material.gt6modern.*
        // surface: any two different ids rendering the same zh display name
        // fail the build unless the pair is a documented true synonym
        // (legacy same-substance alias). The synonym whitelist is empty
        // today - R2 proved the four collisions (salted_water/saltwater,
        // enderium/endium, infinite/infinity, sequoia/giganteumwood) were
        // distinct legacy substances and gave them distinct names; add an
        // entry ONLY with the legacy MT.java alias evidence cited.
        Map<String, List<String>> byName = new java.util.TreeMap<>();
        ZH.forEach((key, value) -> {
            if (key.startsWith("material.gt6modern.")) {
                byName.computeIfAbsent(value, ignored -> new ArrayList<>())
                    .add(key.substring("material.gt6modern.".length()));
            }
        });
        List<String> collisions = new ArrayList<>();
        byName.forEach((name, ids) -> {
            if (ids.size() > 1) {
                collisions.add(name + " <- " + String.join(", ", ids));
            }
        });
        assertTrue(
            collisions.isEmpty(),
            () -> "duplicate zh display names need distinct terms or a documented "
                + "synonym entry: " + String.join("; ", collisions)
        );
    }

    @Test
    void curatedMaterialPathAgreesWithTheBroadMaterialCatalogPath() {
        // R1 review finding: chineseMaterialName (material.* keys) and
        // simplifiedChineseMaterialName (item names) previously disagreed
        // for efrine/gloomstone/void_quartz/firestone (one Chinese, one
        // English fallback). Both paths now render the same reviewed term.
        java.util.Map<String, String> expected = java.util.Map.of(
            "efrine", "艾弗林",
            "gloomstone", "幽暗石",
            "void_quartz", "虚空石英",
            "firestone", "火焰石"
        );
        expected.forEach((id, term) -> assertEquals(
            term, ZH.get("material.gt6modern." + id), "broad path for " + id
        ));
        // The curated path feeds item names like "<material>粉"; where a
        // dust form key exists it must contain the same material term (no
        // English fallback leaking through the second switch).
        expected.forEach((id, term) -> {
            String dust = ZH.get("item.gt6modern." + id + "_dust");
            if (dust != null) {
                assertTrue(dust.contains(term), "curated path for " + id + ": " + dust);
            }
        });
    }

    /**
     * Asserts the registration resolves a non-blank translation in both
     * locales, through the per-id key or the parameterized machine/
     * transport family key. The nine world-placed LiquidBlocks (six
     * fluid-spring bodies and three surface waters) are registered blocks
     * without BlockItems and resolve through their per-id block keys.
     */
    private static void assertTranslatable(String path, boolean blockItem, String source) {
        String perId = (blockItem ? "block." : "item.") + "gt6modern." + path;
        String familyKey = familyKey(path);
        String resolved = null;
        if (nonBlank(EN.get(perId)) && nonBlank(ZH.get(perId))) {
            resolved = perId;
        } else if (familyKey != null
                && nonBlank(EN.get(familyKey)) && nonBlank(ZH.get(familyKey))) {
            resolved = familyKey;
        }
        assertTrue(resolved != null, () -> "no translation for " + path + " (" + source
            + "); tried " + perId
            + (familyKey == null ? "" : " and " + familyKey));
    }

    private static String familyKey(String path) {
        if (path.startsWith("machine/")) {
            return "machine.gt6modern." + path.split("/")[1];
        }
        if (path.startsWith("transport/")) {
            return "transport.gt6modern." + path.split("/")[1];
        }
        return null;
    }

    private static boolean nonBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static void putAll(Map<String, String> target, String source, Map<ResourceLocation, ?> map) {
        map.keySet().forEach(id -> target.putIfAbsent(id.getPath(), source));
    }

    private static boolean resourceNonEmpty(String path) {
        try (InputStream input = AssetCoverageLockTest.class.getResourceAsStream("/" + path)) {
            if (input == null) {
                return false;
            }
            String text = new String(input.readAllBytes(), StandardCharsets.UTF_8).trim();
            if (text.isEmpty()) {
                return false;
            }
            JsonObject object = JsonParser.parseString(text).getAsJsonObject();
            return !object.entrySet().isEmpty();
        } catch (IOException | com.google.gson.JsonParseException exception) {
            return false;
        }
    }

    private static Map<String, String> loadLang(String locale) {
        Map<String, String> values = new LinkedHashMap<>();
        try (InputStream input = AssetCoverageLockTest.class.getResourceAsStream(
                "/assets/gt6modern/lang/" + locale + ".json"
        )) {
            if (input == null) {
                throw new IllegalStateException("Missing lang file: " + locale);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)
            )) {
                JsonObject object = JsonParser.parseReader(reader).getAsJsonObject();
                object.entrySet().forEach(entry -> values.put(
                    entry.getKey(), entry.getValue().getAsString()
                ));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read lang file: " + locale, exception);
        }
        return values;
    }
}
