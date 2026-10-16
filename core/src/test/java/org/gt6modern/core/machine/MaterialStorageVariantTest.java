// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class MaterialStorageVariantTest {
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

    @Test void complete120IdentitiesKeepOriginalStrengthMaterialFlagsAndOldStacks() {
        var all = MaterialStorageVariant.all(); assertEquals(120, all.size());
        assertEquals(60, all.stream().filter(MaterialStorageVariant::bookshelf).count());
        Set<String> seen = new HashSet<>();
        for (String row : EXPECTED) {
            String[] f = row.split("\\|"); int offset = Integer.parseInt(f[0]);
            for (int base : new int[]{7100, 8600}) {
                var entry = MachineCatalog.loadDefault().getByLegacyId(base + offset).stream()
                    .filter(e -> e.sourceLine() == (base == 7100 ? 143 : 144)).findFirst().orElseThrow();
                var variant = MaterialStorageVariant.forEntry(entry).orElseThrow();
                assertTrue(seen.add(entry.id().toString()));
                assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? (base == 7100 ? "7100188" : "8600189") : Integer.toString(base + offset)), entry.id().toString());
                assertEquals(f[1], entry.materialExpression());
                assertEquals("gt6modern:" + f[2], entry.materialId());
                assertEquals(base == 7100 ? f[3] : "0.5", entry.hardness());
                assertEquals(f[4], entry.resistance());
                assertEquals(Boolean.parseBoolean(f[5]), variant.magical(), row);
                assertEquals(Boolean.parseBoolean(f[6]), variant.glowing(), row);
                assertEquals(offset == 0 ? 64 : 16, variant.maxItemStack());
                assertEquals(base == 7100, variant.bookshelf());
            }
        }
    }

    @Test void rejectsWoodOtherFamiliesAndMismatchedMaterialIdentity() throws Exception {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.sourceLine() != 143 && entry.sourceLine() != 144) assertTrue(MaterialStorageVariant.forEntry(entry).isEmpty(), entry.id().toString());
        }
        var entry = MaterialStorageVariant.all().getFirst().entry();
        for (var change : java.util.Map.of("materialId", "gt6modern:diamond", "legacyClass", "MultiTileEntityChest",
                "materialExpression", "MT.Diamond", "sourceLine", 184, "legacyId", 9000).entrySet()) {
            assertTrue(MaterialStorageVariant.forEntry(copy(entry, change.getKey(), change.getValue())).isEmpty(), change.getKey());
        }
        assertTrue(MaterialStorageVariant.forEntry(null).isEmpty());
    }
    private static MachineCatalogEntry copy(MachineCatalogEntry entry, String field, Object value) throws Exception {
        var fields = MachineCatalogEntry.class.getRecordComponents();
        Object[] values = new Object[fields.length]; Class<?>[] types = new Class<?>[fields.length];
        for (int i = 0; i < fields.length; i++) { types[i] = fields[i].getType(); values[i] = fields[i].getName().equals(field) ? value : fields[i].getAccessor().invoke(entry); }
        return MachineCatalogEntry.class.getDeclaredConstructor(types).newInstance(values);
    }
}
