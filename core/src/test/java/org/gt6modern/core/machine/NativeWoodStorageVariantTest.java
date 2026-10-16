// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class NativeWoodStorageVariantTest {
    // Independently transcribed pinned WoodDictionary indices / Loader L181–184 / PLANKS icons.
    private static final String[] EXPECTED = {
        "rubberwood|6|0|7006|7006|8706|planks_rubber",
        "maple|7|1|7007|7007|8707|planks_maple",
        "willow|37|2|7037|7037|8737|planks_willow",
        "blue_mahoe|38|3|7038|7038|8738|planks_bluemahoe",
        "hazel|39|4|7039|7039|8739|planks_hazel",
        "cinnamon|97|5|7097|7097|8797|planks_cinnamon",
        "coconut|98|6|7098|7098|8798|planks_coconut",
        "rainbowood|99|7|7099|7099|8799|planks_rainbowood",
        "compressed_wood|54|8|7054|7054|8754|planks_compressed",
        "wood|55|9|7055|7055|8755|planks_wood",
        "treated|62|10|7062|7062|8762|planks_treated",
        "crate|63|11|7063|7063|8763|crate",
        "dead|100|12|7900|7900227|8800|planks_dry",
        "rotten|101|13|7901|7901|8801|planks_rotten",
        "mossy|102|14|7902|7902|8802|planks_mossy",
        "frozen|103|15|7903|7903|8803|planks_frozen",
        "blue_spruce|239|0|7839|7839|8939|planks_bluespruce",
    };

    @Test void exactSeventeenWoodsResolveThirtyFourIdentitiesWithOnlyDeadKeepingSixtyFour() {
        assertEquals(17, NativeWoodStorageVariant.values().length);
        var ids = new HashSet<NamespacedId>();
        for (var row : EXPECTED) {
            var f = row.split("\\|");
            var wood = NativeWoodStorageVariant.forPlankIndex(Integer.parseInt(f[1])).orElseThrow();
            assertEquals(f[0], wood.woodName()); assertEquals(Integer.parseInt(f[2]), wood.plankVariant());
            assertEquals("gt6modern:" + (f[0].equals("blue_spruce") ? "planks2" : "planks"), wood.planksId().toString());
            assertEquals("gt6modern:block/legacy/standalone/iconsets/" + f[6], wood.texture());
            assertEquals(Integer.parseInt(f[3]), wood.legacyBookshelfId());
            assertEquals(Integer.parseInt(f[5]), wood.legacyBottleCrateId());
            for (boolean shelf : new boolean[]{true, false}) {
                String id = "gt6modern:machine/storage_item/" + f[shelf ? 4 : 5];
                assertEquals(id, wood.id(shelf).toString()); assertTrue(ids.add(wood.id(shelf)));
                var entry = MachineCatalog.loadDefault().get(wood.id(shelf)).orElseThrow();
                assertSame(wood, NativeWoodStorageVariant.forEntry(entry).orElseThrow());
                assertEquals(shelf, wood.bookshelf(entry));
                assertEquals(shelf ? Integer.parseInt(f[3]) : Integer.parseInt(f[5]), entry.legacyId());
                assertEquals(shelf ? (Integer.parseInt(f[1]) < 100 ? 181 : Integer.parseInt(f[1]) < 200 ? 182 : 183) : 184, entry.sourceLine());
                assertEquals(wood.texture(), entry.texture());
                assertEquals("", entry.materialId()); assertEquals("", entry.materialExpression());
                assertEquals(shelf ? "2.0" : "0.5", entry.hardness()); assertEquals("2.0", entry.resistance());
                assertEquals("150", entry.flammability()); assertFalse(entry.hidden());
                assertEquals(shelf && f[0].equals("dead") ? 64 : 16, wood.maxItemStack(shelf));
            }
        }
        assertEquals(34, ids.size());
        assertEquals(ids, MachineCatalog.loadDefault().entries().stream()
            .filter(e -> NativeWoodStorageVariant.forEntry(e).isPresent()).map(MachineCatalogEntry::id)
            .collect(java.util.stream.Collectors.toSet()));
        assertTrue(MachineCatalog.loadDefault().get(NamespacedId.parse("gt6modern:machine/storage_item/7900")).isEmpty());
    }

    @Test void excludesForeignBeechVanillaMaterialsAndNearMatchesWithoutLoadingCatalogInTheMapping() throws Exception {
        for (int index : new int[]{0, 5, 8, 36, 40, 96, 104, 199, 200, 238, 240, 299})
            assertTrue(NativeWoodStorageVariant.forPlankIndex(index).isEmpty(), "index " + index);
        for (String tail : new String[]{"7800228", "7000226", "8700229", "7100188", "8600189"}) {
            assertTrue(NativeWoodStorageVariant.forEntry(MachineCatalog.loadDefault().get(
                NamespacedId.parse("gt6modern:machine/storage_item/" + tail)).orElseThrow()).isEmpty());
        }
        for (boolean shelf : new boolean[]{true, false}) {
            var entry = MachineCatalog.loadDefault().get(NativeWoodStorageVariant.DEAD.id(shelf)).orElseThrow();
            for (var change : Map.<String,Object>of("id", NamespacedId.parse("gt6modern:machine/storage_item/7900"),
                    "legacyId", 7800, "sourceLine", 180, "legacyClass", "MultiTileEntityChest",
                    "family", MachineFamily.PLACEABLE, "materialId", "gt6modern:plastic",
                    "materialExpression", "MT.Plastic", "sourcePath", "other/source.java").entrySet()) {
                assertTrue(NativeWoodStorageVariant.forEntry(copy(entry, change.getKey(), change.getValue())).isEmpty(), change.getKey());
            }
        }
        assertTrue(NativeWoodStorageVariant.forEntry(null).isEmpty());
    }

    private static MachineCatalogEntry copy(MachineCatalogEntry entry, String field, Object value) throws Exception {
        var fields = MachineCatalogEntry.class.getRecordComponents();
        Object[] values = new Object[fields.length]; Class<?>[] types = new Class<?>[fields.length];
        for (int i = 0; i < fields.length; i++) {
            types[i] = fields[i].getType();
            values[i] = fields[i].getName().equals(field) ? value : fields[i].getAccessor().invoke(entry);
        }
        return MachineCatalogEntry.class.getDeclaredConstructor(types).newInstance(values);
    }
}
