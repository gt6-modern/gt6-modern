// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineVisualState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SteamTurbineAssetsTest {
    @Test void allFifteenHaveTwelveRotatedStatesAndResolveExistingTwoStateModels(@TempDir Path output) throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();
        for(int id: new int[]{1512,1515,1518,1522,1525,1527,1528,1529,1530,1531,1535,1538,1540,1545,1548}) {
            String path="machine/energy_converter/"+id;
            var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:"+path)).get();
            assertEquals(Set.of(BlockStateProperties.FACING,MachineBlock.VISUAL_STATE),Set.copyOf(block.getStateDefinition().getProperties()));
            assertEquals(12,block.getStateDefinition().getPossibleStates().size());
            var json=JsonParser.parseString(Files.readString(output.resolve("assets/gt6modern/blockstates/"+path+".json"))).getAsJsonObject();
            var variants=json.getAsJsonObject("variants"); assertEquals(12,variants.size());
            for(Direction face:Direction.values()) for(MachineVisualState visual:MachineVisualState.values()) {
                var variant=variants.getAsJsonObject("facing="+face.getName()+",machine_state="+visual.getSerializedName());
                assertNotNull(variant);
                String suffix=visual==MachineVisualState.ACTIVE?"_active":"";
                assertEquals("gt6modern:block/"+path+suffix,variant.get("model").getAsString());
                assertEquals(face==Direction.UP?270:face==Direction.DOWN?90:0,variant.has("x")?variant.get("x").getAsInt():0);
                assertEquals(switch(face){case SOUTH->180;case WEST->270;case EAST->90;default->0;},variant.has("y")?variant.get("y").getAsInt():0);
                Path model=output.resolve("assets/gt6modern/models/block/"+path+suffix+".json");
                assertTrue(Files.isRegularFile(model));
                assertEquals(existingAsset("models/block/"+path+suffix+".json"),JsonParser.parseString(Files.readString(model)),"model art changed "+id);
            }
            assertEquals(existingAsset("models/item/"+path+".json"),JsonParser.parseString(Files.readString(
                output.resolve("assets/gt6modern/models/item/"+path+".json"))));
        }
    }
    @Test void bothDirectionKeysResolveInCanonicalAndChineseCatalogsAndPackagedResources() throws Exception {
        for (String locale : new String[]{StarterTranslations.EN_US, StarterTranslations.ZH_CN}) {
            var catalog = StarterTranslations.catalog(locale);
            var resource = existingAsset("lang/" + locale + ".json").getAsJsonObject();
            String[] expected = locale.equals(StarterTranslations.ZH_CN)
                ? new String[]{"顺时针", "逆时针"} : new String[]{"Clockwise", "Counterclockwise"};
            String[] keys = {"message.gt6modern.steam_turbine.clockwise", "message.gt6modern.steam_turbine.counterclockwise"};
            for (int i = 0; i < keys.length; i++) {
                assertEquals(expected[i], catalog.get(keys[i]));
                assertEquals(expected[i], resource.get(keys[i]).getAsString());
            }
        }
    }
    private static JsonElement existingAsset(String path) throws Exception {
        try(var stream=SteamTurbineAssetsTest.class.getResourceAsStream("/assets/gt6modern/"+path)) {
            assertNotNull(stream,"missing existing asset "+path);
            return JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8));
        }
    }
}
