// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Missing lower-tier consumer tags; reuses B01's existing circuit6 hierarchy unchanged.
 * Pinned MultiItemTechnological:700-705 and LoaderOreDictReRegistrations:375-383.
 * A tag binding is not a recipe for manufacturing its circuit items. */
public final class B04CoverCircuitTagProvider implements DataProvider {
    private final PackOutput output;
    public B04CoverCircuitTagProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> tags() {
        Map<String, JsonObject> tags = new LinkedHashMap<>();
        for (int tier = 0; tier < 6; tier++) {
            JsonObject tag = new JsonObject();
            tag.addProperty("replace", false);
            JsonArray values = new JsonArray();
            if (tier > 0) values.add("gt6modern:standalone_multi_item_technological_" + (30300 + tier));
            values.add("#gt6modern:circuit" + (tier + 1));
            tag.add("values", values);
            tags.put("circuit" + tier, tag);
        }
        return Map.copyOf(tags);
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(tags().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/tags/item/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned lower-tier circuit consumer tags for B04 covers"; }
}
