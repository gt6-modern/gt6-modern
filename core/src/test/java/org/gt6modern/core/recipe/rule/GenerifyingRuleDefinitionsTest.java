// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialCatalogEntry;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link GenerifyingRuleDefinitions}: the Handlers731-735 generifier rows,
 * which iterate the full material catalog and map each simplifiable material to its direct final
 * target. The row set is catalog-derived, so the exact input-to-target map is derived independently
 * here and compared as a whole instead of pinning a brittle hard-coded count. */
class GenerifyingRuleDefinitionsTest {
    private static List<GenerifyingRuleDefinitions.SourceRule> all() {
        return GenerifyingRuleDefinitions.all();
    }

    private static FormCatalogEntry form(String path, Set<String> legacyTags) {
        return new FormCatalogEntry(path, path, true, "ingot", "ingot", "ingot", "rule", "U", 64,
                ContentKind.ITEM, legacyTags, "source/test#L1");
    }

    @Test
    void provenanceIsTheExactPinnedLegacyCall() {
        String expectedKey = "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L735#RM.Generifier.add@"
                + FormingRuleCatalog.LEGACY_COMMIT;
        List<GenerifyingRuleDefinitions.SourceRule> rules = all();
        assertFalse(rules.isEmpty(), "the catalog has simplifiable materials");
        for (GenerifyingRuleDefinitions.SourceRule rule : rules) {
            // Loader_Recipes_Handlers.java:735 is the RM.Generifier.add call; 734 is the enclosing if.
            assertEquals(735, rule.sourceLine());
            assertEquals("RM.Generifier.add", rule.legacySymbol());
            assertEquals(expectedKey, rule.sourceEntryKey());
            assertEquals("new And(SIMPLIFIABLE, ingotHot.NOT)", rule.conditionSource());
            MaterialRecipeRule template = rule.template();
            assertEquals("generifier", template.map().value().path());
            assertEquals("forming/handlers_735/" + template.inputMaterial().value().path(),
                    template.idPrefix().value().path());
            assertTrue(template.additionalInputs().isEmpty());
            assertTrue(template.fluidInputsPerUnit().isEmpty());
            assertTrue(template.fluidOutputsPerUnit().isEmpty());
            assertEquals(1L, template.durationPerUnit());
            assertEquals(0L, template.energy().unitsPerTick());
        }
    }

    @Test
    void rowSetEqualsTheIndependentlyDerivedCatalogTargetMap() {
        Map<MaterialId, MaterialId> expected = new LinkedHashMap<>();
        for (MaterialCatalogEntry material : MaterialCatalog.loadDefault().entries()) {
            // MT52-55: these factory labels all create(-1), hence never enter the array.
            if (Set.of("tier", "unused", "deprecated", "invalid").contains(material.factory())) continue;
            // OreDictMaterial143/326: only valid numeric IDs are placed in MATERIAL_ARRAY.
            int sourceId = Integer.parseInt(material.legacyId());
            if (sourceId < 0 || sourceId >= 32767) continue;
            MaterialId target = RuleMaterialProfiles.generifying(material.id());
            if (target.equals(material.id())) continue;
            expected.put(material.id(), target);
        }
        Map<MaterialId, MaterialId> actual = new LinkedHashMap<>();
        for (GenerifyingRuleDefinitions.SourceRule rule : all()) {
            assertTrue(actual.put(rule.template().inputMaterial(), rule.template().outputMaterial()) == null,
                    "duplicate input material: " + rule.template().inputMaterial());
        }
        assertEquals(expected, actual, "every catalog material maps to exactly its derived target");
        assertEquals(expected.size(), all().size());
    }

    @Test
    void conditionAcceptsSimplifiableNonHotFormsOnly() {
        var template = all().get(0).template();
        assertTrue(template.condition().test(form("ingot", Set.of("SIMPLIFIABLE"))),
                "a simplifiable non-hot form is accepted");
        assertFalse(template.condition().test(form("ingot_hot", Set.of("SIMPLIFIABLE"))),
                "ingot_hot is excluded even when simplifiable");
        assertFalse(template.condition().test(form("ingot", Set.of())),
                "a non-simplifiable form is rejected");
    }

    @Test
    void rowListIsImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }

    /** The complete legacy source-to-target map (MT.java Generifier row, line 735 at the pinned
     * commit). Literal on purpose: deriving it from RuleMaterialProfiles would let a shared
     * mapping regression pass. */
    private static final Map<String, String> EXPECTED_TARGETS = Map.ofEntries(
        Map.entry("gt6modern:amethyst_ender", "gt6modern:amethyst"),
        Map.entry("gt6modern:andesite", "gt6modern:stone"),
        Map.entry("gt6modern:annealed_copper", "gt6modern:copper"),
        Map.entry("gt6modern:aredrite", "gt6modern:ardite"),
        Map.entry("gt6modern:astral_silver", "gt6modern:silver"),
        Map.entry("gt6modern:basalt", "gt6modern:stone"),
        Map.entry("gt6modern:bedrock", "gt6modern:stone"),
        Map.entry("gt6modern:betweenstone", "gt6modern:stone"),
        Map.entry("gt6modern:blackstone", "gt6modern:stone"),
        Map.entry("gt6modern:blaze_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:blueschist", "gt6modern:stone"),
        Map.entry("gt6modern:bluestone", "gt6modern:stone"),
        Map.entry("gt6modern:blue_topaz", "gt6modern:topaz"),
        Map.entry("gt6modern:callisto_rock", "gt6modern:stone"),
        Map.entry("gt6modern:cast_iron", "gt6modern:iron"),
        Map.entry("gt6modern:castlerock", "gt6modern:stone"),
        Map.entry("gt6modern:ceres_rock", "gt6modern:stone"),
        Map.entry("gt6modern:certus_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:charged_certus_quartz", "gt6modern:certus_quartz"),
        Map.entry("gt6modern:chert", "gt6modern:stone"),
        Map.entry("gt6modern:chimerite", "gt6modern:vinteum"),
        Map.entry("gt6modern:concrete", "gt6modern:stone"),
        Map.entry("gt6modern:cragrock", "gt6modern:stone"),
        Map.entry("gt6modern:dacite", "gt6modern:stone"),
        Map.entry("gt6modern:dark_thaumium", "gt6modern:thaumium"),
        Map.entry("gt6modern:deadrock", "gt6modern:stone"),
        Map.entry("gt6modern:deepslate", "gt6modern:stone"),
        Map.entry("gt6modern:deimos_rock", "gt6modern:stone"),
        Map.entry("gt6modern:diamantine", "gt6modern:diamond"),
        Map.entry("gt6modern:diorite", "gt6modern:stone"),
        Map.entry("gt6modern:dominican_amber", "gt6modern:amber"),
        Map.entry("gt6modern:eclogite", "gt6modern:stone"),
        Map.entry("gt6modern:elven_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:emeradic", "gt6modern:emerald"),
        Map.entry("gt6modern:endstone", "gt6modern:white_end_sand"),
        Map.entry("gt6modern:enori", "gt6modern:iron"),
        Map.entry("gt6modern:epidote", "gt6modern:stone"),
        Map.entry("gt6modern:eris_rock", "gt6modern:stone"),
        Map.entry("gt6modern:europa_rock", "gt6modern:stone"),
        Map.entry("gt6modern:fiery_steel", "gt6modern:steel"),
        Map.entry("gt6modern:fireleaf", "gt6modern:steeleaf"),
        Map.entry("gt6modern:flamascus_steel", "gt6modern:damascus_steel"),
        Map.entry("gt6modern:gabbro", "gt6modern:stone"),
        Map.entry("gt6modern:ganymede_rock", "gt6modern:stone"),
        Map.entry("gt6modern:gloomstone", "gt6modern:glowstone"),
        Map.entry("gt6modern:glowstone_ceres", "gt6modern:glowstone"),
        Map.entry("gt6modern:glowstone_enceladus", "gt6modern:glowstone"),
        Map.entry("gt6modern:glowstone_io", "gt6modern:glowstone"),
        Map.entry("gt6modern:glowstone_pluto", "gt6modern:glowstone"),
        Map.entry("gt6modern:glowstone_proteus", "gt6modern:glowstone"),
        Map.entry("gt6modern:gneiss", "gt6modern:stone"),
        Map.entry("gt6modern:golden_amber", "gt6modern:amber"),
        Map.entry("gt6modern:granite", "gt6modern:stone"),
        Map.entry("gt6modern:granite_black", "gt6modern:stone"),
        Map.entry("gt6modern:granite_red", "gt6modern:stone"),
        Map.entry("gt6modern:grayschist", "gt6modern:stone"),
        Map.entry("gt6modern:greenschist", "gt6modern:stone"),
        Map.entry("gt6modern:greenstone", "gt6modern:stone"),
        Map.entry("gt6modern:greywacke", "gt6modern:stone"),
        Map.entry("gt6modern:holystone", "gt6modern:stone"),
        Map.entry("gt6modern:iapetus_rock", "gt6modern:stone"),
        Map.entry("gt6modern:io_rock", "gt6modern:stone"),
        Map.entry("gt6modern:iron_compressed", "gt6modern:iron"),
        Map.entry("gt6modern:iron_magnetic", "gt6modern:iron"),
        Map.entry("gt6modern:jupiter_rock", "gt6modern:stone"),
        Map.entry("gt6modern:kepler22b_rock", "gt6modern:stone"),
        Map.entry("gt6modern:kimberlite", "gt6modern:stone"),
        Map.entry("gt6modern:knightmetal", "gt6modern:steel"),
        Map.entry("gt6modern:komatiite", "gt6modern:stone"),
        Map.entry("gt6modern:lavender_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:limestone", "gt6modern:stone"),
        Map.entry("gt6modern:livingrock", "gt6modern:stone"),
        Map.entry("gt6modern:mana_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:manasteel", "gt6modern:iron"),
        Map.entry("gt6modern:marble", "gt6modern:stone"),
        Map.entry("gt6modern:mars_sand", "gt6modern:stone"),
        Map.entry("gt6modern:mars_stone", "gt6modern:stone"),
        Map.entry("gt6modern:mazestone", "gt6modern:stone"),
        Map.entry("gt6modern:mercury_rock", "gt6modern:stone"),
        Map.entry("gt6modern:meteoflame_black_steel", "gt6modern:meteoric_black_steel"),
        Map.entry("gt6modern:meteoflame_blue_steel", "gt6modern:meteoric_blue_steel"),
        Map.entry("gt6modern:meteoflame_red_steel", "gt6modern:meteoric_red_steel"),
        Map.entry("gt6modern:meteoflame_steel", "gt6modern:meteoric_steel"),
        Map.entry("gt6modern:meteoric_black_steel", "gt6modern:black_steel"),
        Map.entry("gt6modern:meteoric_blue_steel", "gt6modern:blue_steel"),
        Map.entry("gt6modern:meteoric_iron", "gt6modern:iron"),
        Map.entry("gt6modern:meteoric_red_steel", "gt6modern:red_steel"),
        Map.entry("gt6modern:meteoric_steel", "gt6modern:steel"),
        Map.entry("gt6modern:meteorite", "gt6modern:iron"),
        Map.entry("gt6modern:midasium", "gt6modern:gold"),
        Map.entry("gt6modern:migmatite", "gt6modern:stone"),
        Map.entry("gt6modern:mithril", "gt6modern:platinum"),
        Map.entry("gt6modern:moon_stone", "gt6modern:stone"),
        Map.entry("gt6modern:moon_turf", "gt6modern:stone"),
        Map.entry("gt6modern:neodymium_magnetic", "gt6modern:neodymium"),
        Map.entry("gt6modern:neptune_rock", "gt6modern:stone"),
        Map.entry("gt6modern:nether_brick", "gt6modern:netherrack"),
        Map.entry("gt6modern:nether_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:oberon_rock", "gt6modern:stone"),
        Map.entry("gt6modern:oil_shale", "gt6modern:shale"),
        Map.entry("gt6modern:orichalcum", "gt6modern:brass"),
        Map.entry("gt6modern:palis", "gt6modern:lapis"),
        Map.entry("gt6modern:phobos_rock", "gt6modern:stone"),
        Map.entry("gt6modern:pig_iron", "gt6modern:iron"),
        Map.entry("gt6modern:pinkschist", "gt6modern:stone"),
        Map.entry("gt6modern:pitstone", "gt6modern:stone"),
        Map.entry("gt6modern:pluto_rock", "gt6modern:stone"),
        Map.entry("gt6modern:pumice", "gt6modern:stone"),
        Map.entry("gt6modern:quartz_black", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:quartzite", "gt6modern:stone"),
        Map.entry("gt6modern:red_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:redrock", "gt6modern:stone"),
        Map.entry("gt6modern:redstonia", "gt6modern:redstone"),
        Map.entry("gt6modern:rhea_rock", "gt6modern:stone"),
        Map.entry("gt6modern:rhyolite", "gt6modern:stone"),
        Map.entry("gt6modern:saturn_rock", "gt6modern:stone"),
        Map.entry("gt6modern:shale", "gt6modern:stone"),
        Map.entry("gt6modern:siltstone", "gt6modern:stone"),
        Map.entry("gt6modern:sky_stone", "gt6modern:stone"),
        Map.entry("gt6modern:slate", "gt6modern:stone"),
        Map.entry("gt6modern:smokey_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:space_stone", "gt6modern:stone"),
        Map.entry("gt6modern:spectre_iron", "gt6modern:iron"),
        Map.entry("gt6modern:steel_magnetic", "gt6modern:steel"),
        Map.entry("gt6modern:sunny_quartz", "gt6modern:milky_quartz"),
        Map.entry("gt6modern:templerock", "gt6modern:stone"),
        Map.entry("gt6modern:thaumium", "gt6modern:iron"),
        Map.entry("gt6modern:titania_rock", "gt6modern:stone"),
        Map.entry("gt6modern:titan_rock", "gt6modern:stone"),
        Map.entry("gt6modern:triton_rock", "gt6modern:stone"),
        Map.entry("gt6modern:tungsten_sintered", "gt6modern:tungsten"),
        Map.entry("gt6modern:umber", "gt6modern:stone"),
        Map.entry("gt6modern:uranus_rock", "gt6modern:stone"),
        Map.entry("gt6modern:venus_rock", "gt6modern:stone"),
        Map.entry("gt6modern:void_crystal", "gt6modern:coal"),
        Map.entry("gt6modern:void_quartz", "gt6modern:nether_quartz"),
        Map.entry("gt6modern:wrought_iron", "gt6modern:iron"),
        Map.entry("gt6modern:zanite", "gt6modern:tanzanite")
        );

    @Test
    void everySourceMapsToItsExpectedTarget() {
        var actual = new java.util.TreeMap<String, String>();
        for (var rule : GenerifyingRuleDefinitions.all()) {
            actual.put(rule.template().inputMaterial().toString(), rule.template().outputMaterial().toString());
        }
        var expected = new java.util.TreeMap<String, String>(EXPECTED_TARGETS);
        assertEquals(expected.keySet(), actual.keySet(), "no source may appear or disappear");
        assertEquals(expected, actual, "every source keeps its exact generified target");
    }
}
