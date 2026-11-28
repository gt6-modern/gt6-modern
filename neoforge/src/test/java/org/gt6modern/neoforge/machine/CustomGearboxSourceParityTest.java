// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.data.B03CustomGearboxRecipeProvider;
import org.junit.jupiter.api.Test;

class CustomGearboxSourceParityTest {
    // Independent transcription of pin3703 Loader_MultiTileEntities. No production definition as oracle.
    private static final List<Row> SOURCE = List.of(
        new Row(24779, "brass", 64, 1686, 1681), new Row(24789, "arsenic_copper", 64, 1694, 1689),
        new Row(24799, "arsenic_bronze", 64, 1702, 1697), new Row(24809, "wood_treated", 16, 1669, 1664),
        new Row(24819, "bronze", 64, 1678, 1673), new Row(24829, "steel", 256, 1710, 1705),
        new Row(24839, "titanium", 1024, 1718, 1713), new Row(24849, "tungstensteel", 4096, 1726, 1721),
        new Row(24859, "iridium", 16384, 1734, 1729), new Row(24869, "titanium_iridium", 65536, 1742, 1737),
        new Row(24879, "trinitanium", 262144, 1750, 1745), new Row(24889, "trinaquadalloy", 1048576, 1758, 1753),
        new Row(24899, "adamantium", 4194304, 1766, 1761));

    @Test void thirteenTrueBoxesAndTheirMediumInputsKeepPinnedIdentityMaterialAndSource() {
        var catalog = MachineCatalog.loadDefault().entries();
        var boxes = catalog.stream().filter(e -> e.legacyClass().equals("MultiTileEntityGearBox"))
            .collect(Collectors.toMap(e -> e.legacyId(), e -> e));
        assertEquals(SOURCE.stream().map(Row::id).collect(Collectors.toSet()), boxes.keySet());
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        assertEquals(26, recipes.size());
        for (Row row : SOURCE) {
            var entry = boxes.get(row.id());
            assertEquals("gt6modern:machine/gear_box/" + row.id(), entry.id().toString());
            assertEquals("gt6modern:" + row.material(), entry.materialId());
            assertEquals(row.speed(), entry.input());
            assertEquals(row.boxLine(), entry.sourceLine());
            // #485 / #456: the recipes now produce and consume the transport lane's axle, so the
            // catalogue row is found by legacy id. It still carries the legacy class, material and
            // source line the parity check is about; it is simply no longer registered as a block.
            var axleEntry = catalog.stream()
                .filter(e -> e.legacyId() == row.id() - 8)
                .filter(e -> "MultiTileEntityAxle".equals(e.legacyClass()))
                .findFirst().orElseThrow();
            String axleId = "gt6modern:transport/rotational_axle/" + (row.id() - 8);
            assertEquals("MultiTileEntityAxle", axleEntry.legacyClass());
            assertEquals(row.axleLine(), axleEntry.sourceLine());
            assertEquals("gt6modern:" + row.material(), axleEntry.materialId());
            for (String name : List.of("custom_gearbox_" + row.id(), "medium_axle_" + (row.id() - 8))) {
                var recipe = recipes.get(name);
                boolean box = name.startsWith("custom");
                int line = box ? row.boxLine() : row.axleLine();
                var source = recipe.getAsJsonObject("source");
                String path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
                assertEquals(Set.of("sourceEntryKey", "legacyPath", "legacyLines", "legacySymbol"), source.keySet());
                assertEquals(path, source.get("legacyPath").getAsString());
                assertEquals(Integer.toString(line), source.get("legacyLines").getAsString());
                assertEquals("aRegistry.add", source.get("legacySymbol").getAsString());
                assertEquals("source/" + path + "#L" + line
                    + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
                assertFalse(recipe.get("mirrored").getAsBoolean());
                assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
                assertEquals(box ? entry.id().toString() : axleId, recipe.getAsJsonObject("result").get("id").getAsString());
                assertEquals(box ? (row.id() == 24809 ? List.of("PsP", "ALA", "PAP") : List.of("wAL", "AMA"))
                    : List.of("  S", row.id() == 24809 ? " r " : " h ", "S f"),
                    recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            }
        }
    }
    private record Row(int id, String material, long speed, int boxLine, int axleLine) { }
}
