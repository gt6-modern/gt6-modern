// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.Test;

/** Independent L133/L186–245 fixture. Declared NBT is intentionally not the runtime fire hook. */
class ReinforcedWoodChestSourceContractTest {
    private static final String[] EXPECTED = {
        "0|500178|MT.Pb|lead|2|100",
        "1|501|MT.Al|aluminium|1|100",
        "2|502|MT.Au|gold|1.5|100",
        "3|503|MT.Ag|silver|1.5|100",
        "4|504|MT.Pt|platinum|1|100",
        "5|505|MT.TinAlloy|tin_alloy|1.5|100",
        "6|506|MT.Invar|invar|2|100",
        "7|507|MT.Electrum|electrum|1.5|100",
        "8|508|MT.Brass|brass|1.25|100",
        "9|509|MT.Bronze|bronze|3.5|100",
        "10|510|MT.Steel|steel|3|100",
        "11|511|MT.StainlessSteel|stainless_steel|2.5|100",
        "12|512|MT.Ti|titanium|4.5|100",
        "13|513|MT.Cr|chromium|2|100",
        "14|514|MT.TungstenSteel|tungstensteel|6.25|0",
        "15|515|MT.Ir|iridium|7.5|100",
        "16|516|MT.Bi|bismuth|2|100",
        "17|517|MT.TungstenCarbide|tungsten_carbide|6.25|0",
        "18|518|MT.HSLA|hsla_steel|3|100",
        "19|519|MT.SteelGalvanized|steel_galvanized|3|100",
        "20|520|MT.GildedIron|gilded_iron|3|100",
        "21|521|MT.Co|cobalt|2|100",
        "22|522|MT.Ni|nickel|2|100",
        "23|523|MT.Ge|germanium|2|100",
        "24|524|MT.MeteoricSteel|meteoric_steel|4|100",
        "25|525|MT.Knightmetal|knightmetal|3.5|100",
        "26|526|ANY.W|tungsten|5|0",
        "27|527|MT.Thaumium|thaumium|4.5|100",
        "28|528|MT.VoidMetal|void_metal|15|100",
        "29|529|MT.Os|osmium_elemental|4.5|100",
        "30|530|MT.Desh|desh|7.5|100",
        "31|531|MT.DuraniumAlloy|duranium|10|100",
        "32|532|MT.TritaniumAlloy|tritanium|15|100",
        "33|533|MT.Ad|adamantium|50|0",
        "34|534|MT.Bedrock_HSLA_Alloy|bedrock_hsla_alloy|50|100",
        "35|535|MT.Draconium|draconium|25|0",
        "36|536|MT.DraconiumAwakened|draconium_awakened|50|0",
        "37|537|MT.Constantan|constantan|2|100",
        "38|538|MT.Ardite|ardite|1|100",
        "39|539|MT.Manyullyn|manyullyn|2|100",
        "40|540|MT.Manasteel|manasteel|4.5|100",
        "41|541|MT.ElvenElementium|elven_elementium|15|0",
        "42|542|MT.Terrasteel|terrasteel|7.5|0",
        "43|543|MT.Meteorite|meteorite|3.5|100",
        "44|544|MT.Syrmorite|syrmorite|2|100",
        "45|545|MT.Octine|octine|4|0",
        "46|546|MT.Mn|manganese|3|100",
        "47|547|MT.Sb|antimony|2|100",
        "48|548|MT.Ultimet|ultimet|6.25|100",
        "49|549|MT.Mo|molybdenum|3|100",
        "50|550|MT.Infinity|infinity|50|0",
        "51|551|MT.Netherite|netherite|5|0",
        "52|552|MT.TungstenAlloy|hsla_tungsten_alloy|4|100",
        "53|553|MT.Efrine|efrine|4|0",
        "54|554|MT.Lumium|lumium|1|100",
        "55|555|MT.DeshAlloy|workers_alloy|7.5|100",
        "56|556|MT.BismuthBronze|bismuth_bronze|4|100",
        "57|557|MT.ArsenicCopper|arsenic_copper|3.75|100",
        "58|558|MT.ArsenicBronze|arsenic_bronze|4|100",
        "59|559|MT.Pd|palladium|7.5|100",
    };

    @Test void sixtySourceIdentitiesRetainHalfStrengthDeclaredFireAndOldStack() {
        Set<Integer> declaredZero = Set.of(14,17,26,33,35,36,41,42,45,50,51,53);
        int zeros = 0, hundreds = 0;
        for (String row : EXPECTED) {
            String[] f = row.split("\\|"); int offset = Integer.parseInt(f[0]);
            var entry = MachineCatalog.loadDefault().get(org.gt6modern.core.registry.NamespacedId.parse(
                "gt6modern:machine/storage_item/" + f[1])).orElseThrow();
            assertEquals(500 + offset, entry.legacyId()); assertEquals(133, entry.sourceLine());
            assertEquals("MultiTileEntityChest", entry.legacyClass()); assertEquals("woodchest", entry.texture());
            assertEquals(f[2], entry.materialExpression()); assertEquals("gt6modern:" + f[3], entry.materialId());
            assertEquals(Float.parseFloat(f[4]), Float.parseFloat(entry.hardness()));
            assertEquals(Float.parseFloat(f[4]), Float.parseFloat(entry.resistance()));
            assertEquals("aMat.contains(TD.Properties.UNBURNABLE)?0:100", entry.flammability());
            int declaration = Integer.parseInt(f[5]);
            assertEquals(declaredZero.contains(offset) ? 0 : 100, declaration);
            assertEquals(declaration == 0, RuleMaterialProfiles.require(
                org.gt6modern.core.material.MaterialId.parse(entry.materialId())).hasProperty("UNBURNABLE"));
            if (declaration == 0) zeros++; else hundreds++;
            var variant = MaterialChestLockerVariant.forEntry(entry).orElseThrow();
            assertTrue(variant.woodChest()); assertTrue(variant.chest());
            assertFalse(variant.metalChest()); assertFalse(variant.locker()); assertFalse(variant.glowing());
            assertEquals(offset == 0 ? 64 : 16, variant.maxItemStack());
        }
        assertEquals(12, zeros); assertEquals(48, hundreds);
        assertEquals(60, MaterialChestLockerVariant.all().stream().filter(MaterialChestLockerVariant::woodChest).count());
    }
}
