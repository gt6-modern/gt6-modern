// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Independent pinned L140/L141/L186–245 identity and material-strength fixture. */
class DrawerMassSourceContractTest {
    private static final String[] EXPECTED = {
        "0|MT.Pb|gt6modern:lead|4.0|4.0|4000185|6000186|0177|64|false",
        "1|MT.Al|gt6modern:aluminium|2.0|2.0|4001|6001|1|16|false",
        "2|MT.Au|gt6modern:gold|3.0|3.0|4002|6002|2|16|false",
        "3|MT.Ag|gt6modern:silver|3.0|3.0|4003|6003|3|16|false",
        "4|MT.Pt|gt6modern:platinum|2.0|2.0|4004|6004|4|16|false",
        "5|MT.TinAlloy|gt6modern:tin_alloy|3.0|3.0|4005|6005|5|16|false",
        "6|MT.Invar|gt6modern:invar|4.0|4.0|4006|6006|6|16|false",
        "7|MT.Electrum|gt6modern:electrum|3.0|3.0|4007|6007|7|16|false",
        "8|MT.Brass|gt6modern:brass|2.5|2.5|4008|6008|8|16|false",
        "9|MT.Bronze|gt6modern:bronze|7.0|7.0|4009|6009|9|16|false",
        "10|MT.Steel|gt6modern:steel|6.0|6.0|4010|6010|10|16|false",
        "11|MT.StainlessSteel|gt6modern:stainless_steel|5.0|5.0|4011|6011|11|16|false",
        "12|MT.Ti|gt6modern:titanium|9.0|9.0|4012|6012|12|16|false",
        "13|MT.Cr|gt6modern:chromium|4.0|4.0|4013|6013|13|16|false",
        "14|MT.TungstenSteel|gt6modern:tungstensteel|12.5|12.5|4014|6014|14|16|false",
        "15|MT.Ir|gt6modern:iridium|15.0|15.0|4015|6015|15|16|false",
        "16|MT.Bi|gt6modern:bismuth|4.0|4.0|4016|6016|16|16|false",
        "17|MT.TungstenCarbide|gt6modern:tungsten_carbide|12.5|12.5|4017|6017|17|16|false",
        "18|MT.HSLA|gt6modern:hsla_steel|6.0|6.0|4018|6018|18|16|false",
        "19|MT.SteelGalvanized|gt6modern:steel_galvanized|6.0|6.0|4019|6019|19|16|false",
        "20|MT.GildedIron|gt6modern:gilded_iron|6.0|6.0|4020|6020|20|16|false",
        "21|MT.Co|gt6modern:cobalt|4.0|4.0|4021|6021|21|16|false",
        "22|MT.Ni|gt6modern:nickel|4.0|4.0|4022|6022|22|16|false",
        "23|MT.Ge|gt6modern:germanium|4.0|4.0|4023|6023|23|16|false",
        "24|MT.MeteoricSteel|gt6modern:meteoric_steel|8.0|8.0|4024|6024|24|16|false",
        "25|MT.Knightmetal|gt6modern:knightmetal|7.0|7.0|4025|6025|25|16|false",
        "26|ANY.W|gt6modern:tungsten|10.0|10.0|4026|6026|26|16|false",
        "27|MT.Thaumium|gt6modern:thaumium|9.0|9.0|4027|6027|27|16|false",
        "28|MT.VoidMetal|gt6modern:void_metal|30.0|30.0|4028|6028|28|16|false",
        "29|MT.Os|gt6modern:osmium_elemental|9.0|9.0|4029|6029|29|16|false",
        "30|MT.Desh|gt6modern:desh|15.0|15.0|4030|6030|30|16|false",
        "31|MT.DuraniumAlloy|gt6modern:duranium|20.0|20.0|4031|6031|31|16|false",
        "32|MT.TritaniumAlloy|gt6modern:tritanium|30.0|30.0|4032|6032|32|16|false",
        "33|MT.Ad|gt6modern:adamantium|100.0|100.0|4033|6033|33|16|false",
        "34|MT.Bedrock_HSLA_Alloy|gt6modern:bedrock_hsla_alloy|100.0|100.0|4034|6034|34|16|false",
        "35|MT.Draconium|gt6modern:draconium|50.0|50.0|4035|6035|35|16|false",
        "36|MT.DraconiumAwakened|gt6modern:draconium_awakened|100.0|100.0|4036|6036|36|16|true",
        "37|MT.Constantan|gt6modern:constantan|4.0|4.0|4037|6037|37|16|false",
        "38|MT.Ardite|gt6modern:ardite|2.0|2.0|4038|6038|38|16|false",
        "39|MT.Manyullyn|gt6modern:manyullyn|4.0|4.0|4039|6039|39|16|false",
        "40|MT.Manasteel|gt6modern:manasteel|9.0|9.0|4040|6040|40|16|false",
        "41|MT.ElvenElementium|gt6modern:elven_elementium|30.0|30.0|4041|6041|41|16|false",
        "42|MT.Terrasteel|gt6modern:terrasteel|15.0|15.0|4042|6042|42|16|false",
        "43|MT.Meteorite|gt6modern:meteorite|7.0|7.0|4043|6043|43|16|false",
        "44|MT.Syrmorite|gt6modern:syrmorite|4.0|4.0|4044|6044|44|16|false",
        "45|MT.Octine|gt6modern:octine|8.0|8.0|4045|6045|45|16|true",
        "46|MT.Mn|gt6modern:manganese|6.0|6.0|4046|6046|46|16|false",
        "47|MT.Sb|gt6modern:antimony|4.0|4.0|4047|6047|47|16|false",
        "48|MT.Ultimet|gt6modern:ultimet|12.5|12.5|4048|6048|48|16|false",
        "49|MT.Mo|gt6modern:molybdenum|6.0|6.0|4049|6049|49|16|false",
        "50|MT.Infinity|gt6modern:infinity|100.0|100.0|4050|6050|50|16|true",
        "51|MT.Netherite|gt6modern:netherite|10.0|10.0|4051|6051|51|16|false",
        "52|MT.TungstenAlloy|gt6modern:hsla_tungsten_alloy|8.0|8.0|4052|6052|52|16|false",
        "53|MT.Efrine|gt6modern:efrine|8.0|8.0|4053|6053|53|16|false",
        "54|MT.Lumium|gt6modern:lumium|2.0|2.0|4054|6054|54|16|true",
        "55|MT.DeshAlloy|gt6modern:workers_alloy|15.0|15.0|4055|6055|55|16|false",
        "56|MT.BismuthBronze|gt6modern:bismuth_bronze|8.0|8.0|4056|6056|56|16|false",
        "57|MT.ArsenicCopper|gt6modern:arsenic_copper|7.5|7.5|4057|6057|57|16|false",
        "58|MT.ArsenicBronze|gt6modern:arsenic_bronze|8.0|8.0|4058|6058|58|16|false",
        "59|MT.Pd|gt6modern:palladium|15.0|15.0|4059|6059|59|16|false",
    };

    @Test void everySourceMaterialHasBothExactProductsSameMaterialChestAndOriginalStrength() {
        Set<String> seen = new HashSet<>();
        Set<String> glowing = new HashSet<>();
        for (String row : EXPECTED) {
            String[] f = row.split("\\|"); int offset = Integer.parseInt(f[0]);
            for (boolean drawer : new boolean[]{true, false}) {
                String id = "gt6modern:machine/storage_item/" + f[drawer ? 5 : 6];
                var entry = MachineCatalog.loadDefault().get(NamespacedId.parse(id)).orElseThrow();
                var variant = MaterialDrawerMassVariant.forEntry(entry).orElseThrow();
                assertTrue(seen.add(id), row);
                assertEquals((drawer ? 4000 : 6000) + offset, entry.legacyId(), id);
                assertEquals(drawer ? 140 : 141, entry.sourceLine(), id);
                assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", entry.sourcePath(), id);
                assertEquals(drawer ? "MultiTileEntityDrawerQuad" : "MultiTileEntityMassStorageStandard", entry.legacyClass(), id);
                assertEquals(MachineFamily.STORAGE_ITEM, entry.family(), id);
                assertEquals(f[1], entry.materialExpression(), id);
                assertEquals(f[2], entry.materialId(), id);
                assertEquals(f[3], entry.hardness(), id); assertEquals(f[4], entry.resistance(), id);
                assertEquals(32751, entry.creativeTabId(), id);
                assertEquals("", entry.flammability(), "No NBT fire override: " + id);
                assertFalse(entry.hidden(), id);
                assertEquals(drawer, variant.drawer(), id);
                assertEquals(!drawer, variant.standardMassStorage(), id);
                assertEquals(Integer.parseInt(f[8]), variant.maxItemStack(), id);
                assertEquals(Boolean.parseBoolean(f[9]), variant.glowing(), id);
                if (variant.glowing()) glowing.add(f[2]);
                assertEquals("gt6modern:machine/storage_item/" + f[7], variant.metalChestId().toString(), id);
                var chest = MachineCatalog.loadDefault().get(variant.metalChestId()).orElseThrow();
                assertEquals(132, chest.sourceLine(), id);
                assertEquals(offset, chest.legacyId(), id);
                assertEquals(f[1], chest.materialExpression(), id); assertEquals(f[2], chest.materialId(), id);
                assertTrue(MaterialChestLockerVariant.forEntry(chest).orElseThrow().metalChest(), id);
            }
        }
        assertEquals(120, seen.size());
        assertEquals(Set.of("gt6modern:draconium_awakened", "gt6modern:octine", "gt6modern:infinity", "gt6modern:lumium"), glowing);
    }
}
