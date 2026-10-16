// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class MaterialChestLockerVariantTest {
    // Independently transcribed pinned Loader L186–245 plus static MT property declarations.
    private static final String[] EXPECTED = {
            "0|MT.Pb|lead|4.0|4.0|false|false",
            "1|MT.Al|aluminium|2.0|2.0|false|false",
            "2|MT.Au|gold|3.0|3.0|false|false",
            "3|MT.Ag|silver|3.0|3.0|false|false",
            "4|MT.Pt|platinum|2.0|2.0|false|false",
            "5|MT.TinAlloy|tin_alloy|3.0|3.0|false|false",
            "6|MT.Invar|invar|4.0|4.0|false|false",
            "7|MT.Electrum|electrum|3.0|3.0|false|false",
            "8|MT.Brass|brass|2.5|2.5|false|false",
            "9|MT.Bronze|bronze|7.0|7.0|false|false",
            "10|MT.Steel|steel|6.0|6.0|false|false",
            "11|MT.StainlessSteel|stainless_steel|5.0|5.0|false|false",
            "12|MT.Ti|titanium|9.0|9.0|false|false",
            "13|MT.Cr|chromium|4.0|4.0|false|false",
            "14|MT.TungstenSteel|tungstensteel|12.5|12.5|false|false",
            "15|MT.Ir|iridium|15.0|15.0|false|false",
            "16|MT.Bi|bismuth|4.0|4.0|false|false",
            "17|MT.TungstenCarbide|tungsten_carbide|12.5|12.5|false|false",
            "18|MT.HSLA|hsla_steel|6.0|6.0|false|false",
            "19|MT.SteelGalvanized|steel_galvanized|6.0|6.0|false|false",
            "20|MT.GildedIron|gilded_iron|6.0|6.0|false|false",
            "21|MT.Co|cobalt|4.0|4.0|false|false",
            "22|MT.Ni|nickel|4.0|4.0|false|false",
            "23|MT.Ge|germanium|4.0|4.0|false|false",
            "24|MT.MeteoricSteel|meteoric_steel|8.0|8.0|false|false",
            "25|MT.Knightmetal|knightmetal|7.0|7.0|true|false",
            "26|ANY.W|tungsten|10.0|10.0|false|false",
            "27|MT.Thaumium|thaumium|9.0|9.0|true|false",
            "28|MT.VoidMetal|void_metal|30.0|30.0|true|false",
            "29|MT.Os|osmium_elemental|9.0|9.0|false|false",
            "30|MT.Desh|desh|15.0|15.0|false|false",
            "31|MT.DuraniumAlloy|duranium|20.0|20.0|false|false",
            "32|MT.TritaniumAlloy|tritanium|30.0|30.0|false|false",
            "33|MT.Ad|adamantium|100.0|100.0|true|false",
            "34|MT.Bedrock_HSLA_Alloy|bedrock_hsla_alloy|100.0|100.0|false|false",
            "35|MT.Draconium|draconium|50.0|50.0|false|false",
            "36|MT.DraconiumAwakened|draconium_awakened|100.0|100.0|false|true",
            "37|MT.Constantan|constantan|4.0|4.0|false|false",
            "38|MT.Ardite|ardite|2.0|2.0|false|false",
            "39|MT.Manyullyn|manyullyn|4.0|4.0|false|false",
            "40|MT.Manasteel|manasteel|9.0|9.0|true|false",
            "41|MT.ElvenElementium|elven_elementium|30.0|30.0|true|false",
            "42|MT.Terrasteel|terrasteel|15.0|15.0|true|false",
            "43|MT.Meteorite|meteorite|7.0|7.0|false|false",
            "44|MT.Syrmorite|syrmorite|4.0|4.0|false|false",
            "45|MT.Octine|octine|8.0|8.0|true|true",
            "46|MT.Mn|manganese|6.0|6.0|false|false",
            "47|MT.Sb|antimony|4.0|4.0|false|false",
            "48|MT.Ultimet|ultimet|12.5|12.5|false|false",
            "49|MT.Mo|molybdenum|6.0|6.0|false|false",
            "50|MT.Infinity|infinity|100.0|100.0|true|true",
            "51|MT.Netherite|netherite|10.0|10.0|false|false",
            "52|MT.TungstenAlloy|hsla_tungsten_alloy|8.0|8.0|false|false",
            "53|MT.Efrine|efrine|8.0|8.0|false|false",
            "54|MT.Lumium|lumium|2.0|2.0|false|true",
            "55|MT.DeshAlloy|workers_alloy|15.0|15.0|false|false",
            "56|MT.BismuthBronze|bismuth_bronze|8.0|8.0|false|false",
            "57|MT.ArsenicCopper|arsenic_copper|7.5|7.5|false|false",
            "58|MT.ArsenicBronze|arsenic_bronze|8.0|8.0|false|false",
            "59|MT.Pd|palladium|15.0|15.0|false|false",
    };

    @Test void complete180IdentitiesKeepOriginalStrengthMaterialFlagsAndOldStacks() {
        var all = MaterialChestLockerVariant.all(); assertEquals(180, all.size());
        assertEquals(120, all.stream().filter(MaterialChestLockerVariant::chest).count());
        assertEquals(60, all.stream().filter(MaterialChestLockerVariant::metalChest).count());
        assertEquals(60, all.stream().filter(MaterialChestLockerVariant::woodChest).count());
        assertEquals(60, all.stream().filter(MaterialChestLockerVariant::locker).count());
        Set<String> seen = new HashSet<>();
        for (String row : EXPECTED) {
            String[] f = row.split("\\|"); int offset = Integer.parseInt(f[0]);
            for (int base : new int[]{0, 500, 7300}) {
                var entry = MachineCatalog.loadDefault().getByLegacyId(base + offset).stream()
                    .filter(e -> e.sourceLine() == (base == 0 ? 132 : base == 500 ? 133 : 138)).findFirst().orElseThrow();
                var variant = MaterialChestLockerVariant.forEntry(entry).orElseThrow();
                assertTrue(seen.add(entry.id().toString()));
                assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? (base == 0 ? "0177" : base == 500 ? "500178" : "7300183") : Integer.toString(base + offset)), entry.id().toString());
                assertEquals(f[1], entry.materialExpression());
                assertEquals("gt6modern:" + f[2], entry.materialId());
                assertEquals(base == 500 ? Float.toString(Float.parseFloat(f[3]) / 2) : f[3], entry.hardness());
                assertEquals(base == 500 ? Float.toString(Float.parseFloat(f[4]) / 2) : f[4], entry.resistance());
                assertEquals(base == 7300 && Boolean.parseBoolean(f[6]), variant.glowing(), row);
                assertEquals(offset == 0 ? 64 : 16, variant.maxItemStack());
                assertEquals(base != 7300, variant.chest());
                assertEquals(base == 0, variant.metalChest()); assertEquals(base == 500, variant.woodChest());
                assertEquals(base == 7300, variant.locker());
            }
        }
    }

    @Test void rejectsOtherFamiliesAndMismatchedMaterialIdentity() throws Exception {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.sourceLine() != 132 && entry.sourceLine() != 133 && entry.sourceLine() != 138) assertTrue(MaterialChestLockerVariant.forEntry(entry).isEmpty(), entry.id().toString());
        }
        var entry = MaterialChestLockerVariant.all().getFirst().entry();
        for (var change : java.util.Map.of("materialId", "gt6modern:diamond", "legacyClass", "MultiTileEntityLockerCharging",
                "materialExpression", "MT.Diamond", "sourceLine", 184, "legacyId", 9000).entrySet()) {
            assertTrue(MaterialChestLockerVariant.forEntry(copy(entry, change.getKey(), change.getValue())).isEmpty(), change.getKey());
        }
        assertTrue(MaterialChestLockerVariant.forEntry(null).isEmpty());
    }
    @Test void everySourceMaterialHasAllFiveRegisteredFormsIncludingEachAnyWMember() {
        var catalog = org.gt6modern.core.content.CompleteContentCatalog.loadDefault();
        var materials = new java.util.HashSet<org.gt6modern.core.material.MaterialId>();
        MaterialChestLockerVariant.all().forEach(variant -> materials.add(variant.materialId()));
        assertEquals(60, materials.size());
        var tungstenMembers = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members("W").stream()
            .map(profile -> profile.materialId()).collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of(org.gt6modern.core.material.MaterialId.parse("gt6modern:tungsten"),
            org.gt6modern.core.material.MaterialId.parse("gt6modern:tungsten_sintered")), tungstenMembers);
        materials.addAll(tungstenMembers);
        for (var material : materials) for (String form : java.util.List.of("plate", "ring", "stick", "screw", "casing_machine")) {
            assertTrue(catalog.supports(material, form), material + "/" + form);
        }
    }

    private static MachineCatalogEntry copy(MachineCatalogEntry entry, String field, Object value) throws Exception {
        var fields = MachineCatalogEntry.class.getRecordComponents();
        Object[] values = new Object[fields.length]; Class<?>[] types = new Class<?>[fields.length];
        for (int i = 0; i < fields.length; i++) { types[i] = fields[i].getType(); values[i] = fields[i].getName().equals(field) ? value : fields[i].getAccessor().invoke(entry); }
        return MachineCatalogEntry.class.getDeclaredConstructor(types).newInstance(values);
    }
}
