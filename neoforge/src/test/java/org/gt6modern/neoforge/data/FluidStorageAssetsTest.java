// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FluidStorageAssetsTest {
    @TempDir Path output;
    @Test void generatedCellHasThreeSourceRenderBoxesInsteadOfOpaqueFullCube() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        var model = JsonParser.parseString(Files.readString(output.resolve(
            "assets/gt6modern/models/block/machine/fluid_tank/32611.json"))).getAsJsonObject();
        assertTrue(model.has("elements"), "Cell remains a full cube without source container geometry");
        var elements = model.getAsJsonArray("elements");
        assertEquals(3, elements.size());
        int[][] from = {{5,1,6},{6,1,5},{6,0,6}};
        int[][] to = {{11,11,10},{10,11,11},{10,12,10}};
        for (int box = 0; box < 3; box++) {
            var element = elements.get(box).getAsJsonObject();
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(from[box][axis], element.getAsJsonArray("from").get(axis).getAsInt());
                assertEquals(to[box][axis], element.getAsJsonArray("to").get(axis).getAsInt());
            }
        }
    }
    @Test void fourNewSegmentsGenerateResolvableBlockStateAndInventoryModel() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        for (String material : new String[]{"stainless_steel", "tungsten", "adamantium", "draconium"}) {
            String path = "long_distance_fluid_pipeline/" + material;
            Path stateFile = output.resolve("assets/gt6modern/blockstates/" + path + ".json");
            assertTrue(Files.exists(stateFile), "Missing segment blockstate " + material);
            var state = JsonParser.parseString(Files.readString(stateFile)).getAsJsonObject();
            assertEquals("gt6modern:block/" + path, state.getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
            assertTrue(Files.exists(output.resolve("assets/gt6modern/models/block/" + path + ".json")));
            var item = JsonParser.parseString(Files.readString(output.resolve(
                "assets/gt6modern/models/item/" + path + ".json"))).getAsJsonObject();
            assertEquals("gt6modern:block/" + path, item.get("parent").getAsString());
        }
    }
}
