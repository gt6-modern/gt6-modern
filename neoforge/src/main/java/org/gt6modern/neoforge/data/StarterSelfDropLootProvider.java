// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Generates the temporary explosion-safe self-drop loot from D008. */
public final class StarterSelfDropLootProvider implements DataProvider {
    private final PackOutput output;

    public StarterSelfDropLootProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (ResourceLocation blockId : Gt6Blocks.selfDroppingBlockIds()) {
            // Issue #598: the self-drop entry's item name is gt6modern:<block path>, which
            // resolves only when the block has a BlockItem registered under the same id. Skip a
            // block that has none, or whose BlockItem id differs (defensive; the set is kept
            // same-id complete and asserted by Gt6BlocksTest).
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(blockId);
            var item = block.asItem();
            if (item == net.minecraft.world.item.Items.AIR
                    || !blockId.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item))) {
                continue;
            }
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(Gt6ModernCore.MOD_ID)
                .resolve("loot_table")
                .resolve("blocks")
                .resolve(blockId.getPath() + ".json");
            // T127G task 10 (D097): the sticks decoration drops the
            // vanilla stick (legacy MTE 32756), not itself.
            var dropId = "sticks".equals(blockId.getPath())
                ? net.minecraft.resources.ResourceLocation.parse("minecraft:stick")
                : blockId;
            writes.add(DataProvider.saveStable(cache, blockDrop(dropId, dropId, 1), target));
        }
        // T127G-W-F2b (D105): each legacy BlockDiggable clay block drops
        // four existing colored-clay-ball catalog items (BlockDiggable L115-L124).
        for (var entry : Gt6Blocks.coloredClayPitDrops().entrySet()) {
            ResourceLocation blockId = entry.getKey();
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(Gt6ModernCore.MOD_ID)
                .resolve("loot_table")
                .resolve("blocks")
                .resolve(blockId.getPath() + ".json");
            writes.add(DataProvider.saveStable(
                cache,
                blockDrop(blockId, entry.getValue(), 4),
                target
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Starter self-drop loot: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject blockDrop(
        ResourceLocation randomSequenceId,
        ResourceLocation dropId,
        int count
    ) {
        JsonObject survivesExplosion = new JsonObject();
        survivesExplosion.addProperty("condition", "minecraft:survives_explosion");
        JsonArray conditions = new JsonArray();
        conditions.add(survivesExplosion);

        JsonObject item = new JsonObject();
        item.addProperty("type", "minecraft:item");
        item.addProperty("name", dropId.toString());
        if (count != 1) {
            JsonObject setCount = new JsonObject();
            setCount.addProperty("function", "minecraft:set_count");
            setCount.addProperty("count", count);
            JsonArray functions = new JsonArray();
            functions.add(setCount);
            item.add("functions", functions);
        }
        JsonArray entries = new JsonArray();
        entries.add(item);

        JsonObject pool = new JsonObject();
        pool.addProperty("bonus_rolls", 0.0F);
        pool.add("conditions", conditions);
        pool.add("entries", entries);
        pool.addProperty("rolls", 1.0F);
        JsonArray pools = new JsonArray();
        pools.add(pool);

        JsonObject table = new JsonObject();
        table.addProperty("type", "minecraft:block");
        table.add("pools", pools);
        table.addProperty(
            "random_sequence",
            ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                "blocks/" + randomSequenceId.getPath()
            ).toString()
        );
        return table;
    }
}
