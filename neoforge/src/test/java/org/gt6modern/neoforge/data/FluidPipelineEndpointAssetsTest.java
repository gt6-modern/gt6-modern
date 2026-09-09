// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FluidPipelineEndpointAssetsTest {
    @TempDir Path output;
    @Test void realEndpointHasSixFacingVariantsWithSourceFrontAndBack() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        var state = JsonParser.parseString(Files.readString(output.resolve("assets/gt6modern/blockstates/machine/fluid_tank/10061.json"))).getAsJsonObject();
        var variants = state.getAsJsonObject("variants");
        assertEquals(6, variants.size(), "Actual endpoint has no readable facing variants");
        for (String side : List.of("north", "south", "west", "east", "up", "down")) {
            assertTrue(variants.has("facing=" + side));
        }
        assertEquals(180, variants.getAsJsonObject("facing=south").get("y").getAsInt());
        assertEquals(270, variants.getAsJsonObject("facing=west").get("y").getAsInt());
        assertEquals(90, variants.getAsJsonObject("facing=east").get("y").getAsInt());
        assertEquals(270, variants.getAsJsonObject("facing=up").get("x").getAsInt());
        assertEquals(90, variants.getAsJsonObject("facing=down").get("x").getAsInt());
    }
    @Test void endpointRetainsSeparateMaterialAndUncoloredOverlayFaces() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        var model = JsonParser.parseString(Files.readString(output.resolve("assets/gt6modern/models/block/machine/fluid_tank/10061.json"))).getAsJsonObject();
        assertTrue(model.has("elements"), "Endpoint remains iron cube placeholder");
        var elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size(), "Source uses colored material layer plus uncolored overlay");
        var colored = elements.get(0).getAsJsonObject().getAsJsonObject("faces");
        var overlay = elements.get(1).getAsJsonObject().getAsJsonObject("faces");
        for (String side : List.of("north", "south", "west", "east", "up", "down")) {
            String expected = side.equals("north") ? "front" : side.equals("south") ? "back" : "side";
            assertEquals("#" + expected, colored.getAsJsonObject(side).get("texture").getAsString());
            assertEquals(0, colored.getAsJsonObject(side).get("tintindex").getAsInt());
            assertEquals("#overlay_" + expected, overlay.getAsJsonObject(side).get("texture").getAsString());
            assertFalse(overlay.getAsJsonObject(side).has("tintindex"));
        }
        for (String side : List.of("front", "back", "side")) {
            assertEquals("gt6modern:block/machine/pipeline_fluid/colored/" + side, model.getAsJsonObject("textures").get(side).getAsString());
            assertEquals("gt6modern:block/machine/pipeline_fluid/overlay/" + side, model.getAsJsonObject("textures").get("overlay_" + side).getAsString());
        }
    }
}
