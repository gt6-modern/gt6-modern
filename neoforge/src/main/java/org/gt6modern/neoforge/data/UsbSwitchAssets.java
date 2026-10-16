// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
/** Source all-side cube: bottom, top, repeated side; colored layer plus untinted overlay. */
public final class UsbSwitchAssets {
    private UsbSwitchAssets() { }
    public static boolean handles(MachineCatalogEntry entry) {
        return entry.legacyId()==19000 && entry.legacyClass().equals("MultiTileEntityUSBSwitch")
            || entry.legacyId()==19001 && entry.legacyClass().equals("MultiTileEntityHDDSwitch");
    }
    static JsonObject blockstate(ResourceLocation id) {
        JsonObject root=new JsonObject(),variants=new JsonObject(),model=new JsonObject();
        model.addProperty("model",id.getNamespace()+":block/"+id.getPath());variants.add("",model);root.add("variants",variants);return root;
    }
    static JsonObject model(MachineCatalogEntry entry) {
        if(!handles(entry))throw new IllegalArgumentException("Not a USB switch");
        String family=entry.legacyId()==19001?"hdd_switch":"usb_switch";
        String color=String.format(Locale.ROOT,"%08X",CompleteMaterialAppearance.require(MaterialId.parse(entry.materialId())).argb());
        JsonObject root=new JsonObject(),textures=new JsonObject();JsonArray elements=new JsonArray();
        root.addProperty("parent","minecraft:block/block");root.addProperty("render_type","minecraft:cutout_mipped");
        textures.addProperty("particle","gt6modern:block/machine/"+family+"/colored/side");
        for(String layer:new String[]{"colored","overlay"}) {
            JsonObject element=new JsonObject(),faces=new JsonObject();element.add("from",coordinates(0,0,0));element.add("to",coordinates(16,16,16));
            for(Direction side:Direction.values()) {
                String face=side==Direction.DOWN?"bottom":side==Direction.UP?"top":"side";
                String key=layer+"_"+side.getName();textures.addProperty(key,"gt6modern:block/machine/"+family+"/"+layer+"/"+face);
                JsonObject spec=new JsonObject();spec.addProperty("texture","#"+key);spec.addProperty("cullface",side.getName());
                if(layer.equals("colored")) {JsonObject neo=new JsonObject();neo.addProperty("color",color);spec.add("neoforge_data",neo);}
                faces.add(side.getName(),spec);
            }
            element.add("faces",faces);elements.add(element);
        }
        root.add("textures",textures);root.add("elements",elements);return root;
    }
    private static JsonArray coordinates(int... values) {JsonArray a=new JsonArray();for(int v:values)a.add(v);return a;}
}
