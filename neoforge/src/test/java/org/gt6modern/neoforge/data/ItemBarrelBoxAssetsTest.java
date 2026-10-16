// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Actual generated resources, source textures and registered material tint consumers; no manual visual claim. */
class ItemBarrelBoxAssetsTest {
    @Test void all17GeneratedModelsRetainFiveSourceFacesBaseTintAndHorizontalRotations() throws Exception {
        for(var v:ItemBarrelBoxVariant.values()) {
            String id=v.id().path();var model=json("models/block/"+id+".json");assertEquals(2,model.getAsJsonArray("elements").size());
            for(String face:List.of("bottom","top","front","back","side"))for(String layer:List.of("colored","overlay")) {
                String texture="gt6modern:block/machine/massstorage/"+(v.box()?"box":"barrel")+"/"+layer+"/"+face;
                assertEquals(texture,model.getAsJsonObject("textures").get((layer.equals("overlay")?"overlay_":"")+face).getAsString());
                try(var stream=getClass().getResourceAsStream("/assets/gt6modern/textures/"+texture.substring("gt6modern:".length())+".png")) {assertNotNull(stream);var image=ImageIO.read(stream);int size=layer.equals("overlay") && face.equals("front")?64:16;assertEquals(size,image.getWidth());assertEquals(size,image.getHeight());}
            }
            for(int layer=0;layer<2;layer++)for(var face:model.getAsJsonArray("elements").get(layer).getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                if(layer==0)assertEquals(0,face.getValue().getAsJsonObject().get("tintindex").getAsInt());else assertFalse(face.getValue().getAsJsonObject().has("tintindex"));
            }
            var states=json("blockstates/"+id+".json").getAsJsonObject("variants");
            for(String facing:List.of("north","south","west","east"))assertEquals("gt6modern:block/"+id,states.getAsJsonObject("facing="+facing).get("model").getAsString());
            assertEquals(180,states.getAsJsonObject("facing=south").get("y").getAsInt());assertEquals(270,states.getAsJsonObject("facing=west").get("y").getAsInt());assertEquals(90,states.getAsJsonObject("facing=east").get("y").getAsInt());
            assertEquals("gt6modern:block/"+id,json("models/item/"+id+".json").get("parent").getAsString());
        }
    }
    @Test void actualColorRegistrationCoversAll17ItemsAndEveryState() throws Exception {
        var blockCtor=BlockColors.class.getDeclaredConstructor();blockCtor.setAccessible(true);var blocks=blockCtor.newInstance();
        var itemCtor=ItemColors.class.getDeclaredConstructor();itemCtor.setAccessible(true);var items=itemCtor.newInstance();
        var bus=net.neoforged.bus.api.BusBuilder.builder().build();Gt6Client.bootstrap(bus);bus.post(new RegisterColorHandlersEvent.Block(blocks));bus.post(new RegisterColorHandlersEvent.Item(items,blocks));
        for(var v:ItemBarrelBoxVariant.values()) {var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse(v.id().toString())).get();int expected=CompleteMaterialAppearance.display(v.materialId()).argb();
            for(var state:block.getStateDefinition().getPossibleStates()){assertEquals(expected,blocks.getColor(state,null,BlockPos.ZERO,0));assertEquals(-1,blocks.getColor(state,null,BlockPos.ZERO,1));}
            assertEquals(expected,items.getColor(new ItemStack(block),0));assertEquals(-1,items.getColor(new ItemStack(block),1));
        }
    }
    private JsonObject json(String path) throws Exception {try(var stream=getClass().getResourceAsStream("/assets/gt6modern/"+path)){assertNotNull(stream,path);return JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();}}
}
