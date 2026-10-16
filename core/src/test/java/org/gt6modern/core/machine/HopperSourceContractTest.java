// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.machine.storage.HopperProfile;
import org.junit.jupiter.api.Test;

/** Independent pinned Loader L145/L146 and L186–245 source fixture. */
class HopperSourceContractTest {
    private static final String[] EXPECTED = {
        "0|MT.Pb|gt6modern:lead|4.0|4.0|8000190|8200191|1|2|64|false",
        "1|MT.Al|gt6modern:aluminium|2.0|2.0|8001|8201|4|4|16|false",
        "2|MT.Au|gt6modern:gold|3.0|3.0|8002|8202|6|6|16|false",
        "3|MT.Ag|gt6modern:silver|3.0|3.0|8003|8203|6|6|16|false",
        "4|MT.Pt|gt6modern:platinum|2.0|2.0|8004|8204|18|18|16|false",
        "5|MT.TinAlloy|gt6modern:tin_alloy|3.0|3.0|8005|8205|4|4|16|false",
        "6|MT.Invar|gt6modern:invar|4.0|4.0|8006|8206|5|5|16|false",
        "7|MT.Electrum|gt6modern:electrum|3.0|3.0|8007|8207|9|9|16|false",
        "8|MT.Brass|gt6modern:brass|2.5|2.5|8008|8208|4|4|16|false",
        "9|MT.Bronze|gt6modern:bronze|7.0|7.0|8009|8209|3|3|16|false",
        "10|MT.Steel|gt6modern:steel|6.0|6.0|8010|8210|5|5|16|false",
        "11|MT.StainlessSteel|gt6modern:stainless_steel|5.0|5.0|8011|8211|9|9|16|false",
        "12|MT.Ti|gt6modern:titanium|9.0|9.0|8012|8212|12|12|16|false",
        "13|MT.Cr|gt6modern:chromium|4.0|4.0|8013|8213|14|14|16|false",
        "14|MT.TungstenSteel|gt6modern:tungstensteel|12.5|12.5|8014|8214|27|27|16|false",
        "15|MT.Ir|gt6modern:iridium|15.0|15.0|8015|8215|36|36|16|false",
        "16|MT.Bi|gt6modern:bismuth|4.0|4.0|8016|8216|2|2|16|false",
        "17|MT.TungstenCarbide|gt6modern:tungsten_carbide|12.5|12.5|8017|8217|27|27|16|false",
        "18|MT.HSLA|gt6modern:hsla_steel|6.0|6.0|8018|8218|6|6|16|false",
        "19|MT.SteelGalvanized|gt6modern:steel_galvanized|6.0|6.0|8019|8219|7|7|16|false",
        "20|MT.GildedIron|gt6modern:gilded_iron|6.0|6.0|8020|8220|8|8|16|false",
        "21|MT.Co|gt6modern:cobalt|4.0|4.0|8021|8221|4|4|16|false",
        "22|MT.Ni|gt6modern:nickel|4.0|4.0|8022|8222|3|3|16|false",
        "23|MT.Ge|gt6modern:germanium|4.0|4.0|8023|8223|5|5|16|false",
        "24|MT.MeteoricSteel|gt6modern:meteoric_steel|8.0|8.0|8024|8224|8|8|16|false",
        "25|MT.Knightmetal|gt6modern:knightmetal|7.0|7.0|8025|8225|7|7|16|false",
        "26|ANY.W|gt6modern:tungsten|10.0|10.0|8026|8226|36|36|16|false",
        "27|MT.Thaumium|gt6modern:thaumium|9.0|9.0|8027|8227|9|9|16|false",
        "28|MT.VoidMetal|gt6modern:void_metal|30.0|30.0|8028|8228|36|36|16|false",
        "29|MT.Os|gt6modern:osmium_elemental|9.0|9.0|8029|8229|36|36|16|false",
        "30|MT.Desh|gt6modern:desh|15.0|15.0|8030|8230|18|18|16|false",
        "31|MT.DuraniumAlloy|gt6modern:duranium|20.0|20.0|8031|8231|27|27|16|false",
        "32|MT.TritaniumAlloy|gt6modern:tritanium|30.0|30.0|8032|8232|36|36|16|false",
        "33|MT.Ad|gt6modern:adamantium|100.0|100.0|8033|8233|36|36|16|false",
        "34|MT.Bedrock_HSLA_Alloy|gt6modern:bedrock_hsla_alloy|100.0|100.0|8034|8234|36|36|16|false",
        "35|MT.Draconium|gt6modern:draconium|50.0|50.0|8035|8235|27|27|16|false",
        "36|MT.DraconiumAwakened|gt6modern:draconium_awakened|100.0|100.0|8036|8236|36|36|16|true",
        "37|MT.Constantan|gt6modern:constantan|4.0|4.0|8037|8237|3|3|16|false",
        "38|MT.Ardite|gt6modern:ardite|2.0|2.0|8038|8238|4|4|16|false",
        "39|MT.Manyullyn|gt6modern:manyullyn|4.0|4.0|8039|8239|6|6|16|false",
        "40|MT.Manasteel|gt6modern:manasteel|9.0|9.0|8040|8240|9|9|16|false",
        "41|MT.ElvenElementium|gt6modern:elven_elementium|30.0|30.0|8041|8241|36|36|16|false",
        "42|MT.Terrasteel|gt6modern:terrasteel|15.0|15.0|8042|8242|18|18|16|false",
        "43|MT.Meteorite|gt6modern:meteorite|7.0|7.0|8043|8243|7|7|16|false",
        "44|MT.Syrmorite|gt6modern:syrmorite|4.0|4.0|8044|8244|9|9|16|false",
        "45|MT.Octine|gt6modern:octine|8.0|8.0|8045|8245|18|18|16|true",
        "46|MT.Mn|gt6modern:manganese|6.0|6.0|8046|8246|6|6|16|false",
        "47|MT.Sb|gt6modern:antimony|4.0|4.0|8047|8247|2|2|16|false",
        "48|MT.Ultimet|gt6modern:ultimet|12.5|12.5|8048|8248|27|27|16|false",
        "49|MT.Mo|gt6modern:molybdenum|6.0|6.0|8049|8249|8|8|16|false",
        "50|MT.Infinity|gt6modern:infinity|100.0|100.0|8050|8250|36|36|16|true",
        "51|MT.Netherite|gt6modern:netherite|10.0|10.0|8051|8251|12|12|16|false",
        "52|MT.TungstenAlloy|gt6modern:hsla_tungsten_alloy|8.0|8.0|8052|8252|12|12|16|false",
        "53|MT.Efrine|gt6modern:efrine|8.0|8.0|8053|8253|9|9|16|false",
        "54|MT.Lumium|gt6modern:lumium|2.0|2.0|8054|8254|6|6|16|true",
        "55|MT.DeshAlloy|gt6modern:workers_alloy|15.0|15.0|8055|8255|27|27|16|false",
        "56|MT.BismuthBronze|gt6modern:bismuth_bronze|8.0|8.0|8056|8256|5|5|16|false",
        "57|MT.ArsenicCopper|gt6modern:arsenic_copper|7.5|7.5|8057|8257|4|4|16|false",
        "58|MT.ArsenicBronze|gt6modern:arsenic_bronze|8.0|8.0|8058|8258|5|5|16|false",
        "59|MT.Pd|gt6modern:palladium|15.0|15.0|8059|8259|36|36|16|false"
    };

    @Test void sixtyMaterialCallsProduceBothExactIdentitiesStrengthSlotsStackAndGlow() {
        Set<String> seen = new HashSet<>(); Set<String> glowing = new HashSet<>();
        Set<Integer> capacities = new HashSet<>();
        for (String row : EXPECTED) {
            String[] f = row.split("\\|"); int offset = Integer.parseInt(f[0]);
            for (boolean queue : new boolean[]{false, true}) {
                String id = "gt6modern:machine/storage_item/" + f[queue ? 6 : 5];
                var entry = MachineCatalog.loadDefault().get(NamespacedId.parse(id)).orElseThrow();
                var variant = MaterialHopperVariant.forEntry(entry).orElseThrow();
                assertTrue(seen.add(id), row);
                assertEquals((queue ? 8200 : 8000) + offset, entry.legacyId(), id);
                assertEquals(queue ? 146 : 145, entry.sourceLine(), id);
                assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", entry.sourcePath(), id);
                assertEquals(queue ? "MultiTileEntityQueueHopper" : "MultiTileEntityHopper", entry.legacyClass(), id);
                assertEquals(MachineFamily.STORAGE_ITEM, entry.family(), id);
                assertEquals(f[1], entry.materialExpression(), id); assertEquals(f[2], entry.materialId(), id);
                assertEquals(f[3], entry.hardness(), id); assertEquals(f[4], entry.resistance(), id);
                assertEquals(8010, entry.creativeTabId(), id);
                assertEquals("", entry.flammability(), id); assertFalse(entry.hidden(), id);
                assertEquals(queue, variant.queue(), id); assertEquals(!queue, variant.ordinary(), id);
                int slots = Integer.parseInt(f[queue ? 8 : 7]); capacities.add(slots);
                assertEquals(slots, variant.slots(), id);
                assertEquals(new HopperProfile(queue, slots), HopperProfile.forEntry(entry).orElseThrow(), id);
                assertEquals(Integer.parseInt(f[9]), variant.maxItemStack(), id);
                assertEquals(Boolean.parseBoolean(f[10]), variant.glowing(), id);
                if (variant.glowing()) glowing.add(f[2]);
            }
        }
        assertEquals(120, seen.size());
        assertEquals(Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 12, 14, 18, 27, 36), capacities);
        assertEquals(Set.of("gt6modern:draconium_awakened", "gt6modern:octine", "gt6modern:infinity", "gt6modern:lumium"), glowing);
    }
}
