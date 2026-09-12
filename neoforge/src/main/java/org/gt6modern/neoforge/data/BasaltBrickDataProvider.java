// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Exact BRICK3 presentation and canonical loot; language remains in the shared language provider. */
public final class BasaltBrickDataProvider implements DataProvider {
    private final PackOutput output;
    public BasaltBrickDataProvider(PackOutput output) { this.output = output; }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var block = new JsonObject();
        block.addProperty("parent", "minecraft:block/cube_all");
        var textures = new JsonObject();
        textures.addProperty("all", "gt6modern:block/legacy/stone_hosts/gt.stone.basalt/bricks");
        block.add("textures", textures);
        var item = new JsonObject();
        item.addProperty("parent", "gt6modern:block/basalt_bricks");
        var state = new JsonObject();
        var variants = new JsonObject();
        var model = new JsonObject();
        model.addProperty("model", "gt6modern:block/basalt_bricks");
        variants.add("", model);
        state.add("variants", variants);
        var loot = new JsonObject();
        loot.addProperty("type", "minecraft:block");
        var pools = new JsonArray();
        var pool = new JsonObject();
        pool.addProperty("rolls", 1);
        var entries = new JsonArray();
        var entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", "gt6modern:basalt_bricks");
        entries.add(entry);
        pool.add("entries", entries);
        var conditions = new JsonArray();
        var condition = new JsonObject();
        condition.addProperty("condition", "minecraft:survives_explosion");
        conditions.add(condition);
        pool.add("conditions", conditions);
        pools.add(pool);
        loot.add("pools", pools);
        return CompletableFuture.allOf(
            save(cache, PackOutput.Target.RESOURCE_PACK, "models/block/basalt_bricks.json", block),
            save(cache, PackOutput.Target.RESOURCE_PACK, "models/item/basalt_bricks.json", item),
            save(cache, PackOutput.Target.RESOURCE_PACK, "blockstates/basalt_bricks.json", state),
            save(cache, PackOutput.Target.DATA_PACK, "loot_table/blocks/basalt_bricks.json", loot));
    }
    private CompletableFuture<?> save(CachedOutput cache, PackOutput.Target target, String path, JsonObject json) {
        return DataProvider.saveStable(cache, json, output.getOutputFolder(target).resolve("gt6modern").resolve(path));
    }
    @Override public String getName() { return "Source basalt BRICK3 assets and loot"; }
}
