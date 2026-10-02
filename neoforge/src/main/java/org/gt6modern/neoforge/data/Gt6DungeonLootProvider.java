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
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.loot.Gt6LootTables;

/**
 * P12-G08 S3 (GAP-6): emits the eight GT6-owned loot tables as vanilla
 * {@code minecraft:chest} loot tables under {@code loot_table/gt/}.
 *
 * <p>Every pool mirrors the legacy {@code ChestGenHooks} semantics (pinned
 * {@code 3703e403}): 8-24 weighted rolls per chest, per-entry uniform count
 * band. Only entries resolvable on this install are emitted (D-6 load-time
 * guard); the guarded PHASE_13 and not-yet-ported entries stay in the pure
 * core catalog {@link Gt6LootTables}, which is also what the loot bags roll
 * from. Material-form entries carry the {@code gt6modern:material_id}
 * component via {@code minecraft:set_components}.</p>
 */
public final class Gt6DungeonLootProvider implements DataProvider {

    private final PackOutput output;

    public Gt6DungeonLootProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (Gt6LootTables.LootTable table : Gt6LootTables.tables()) {
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(Gt6ModernCore.MOD_ID)
                .resolve("loot_table")
                .resolve("gt")
                .resolve(table.name().substring("gt.".length()) + ".json");
            writes.add(DataProvider.saveStable(cache, tableJson(table), target));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private JsonObject tableJson(Gt6LootTables.LootTable table) {
        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:chest");
        JsonArray pools = new JsonArray();
        JsonObject pool = new JsonObject();
        JsonObject rolls = new JsonObject();
        rolls.addProperty("type", "minecraft:uniform");
        rolls.addProperty("min", (float) table.minRolls());
        rolls.addProperty("max", (float) table.maxRolls());
        pool.add("rolls", rolls);
        JsonArray entries = new JsonArray();
        for (Gt6LootTables.LootEntry entry : table.entries()) {
            JsonObject entryJson = entryJson(entry);
            if (entryJson != null) {
                entries.add(entryJson);
            }
        }
        pool.add("entries", entries);
        pools.add(pool);
        root.add("pools", pools);
        return root;
    }

    /** Null when the entry is guarded or its item does not exist on this install. */
    private JsonObject entryJson(Gt6LootTables.LootEntry entry) {
        // Mirror the roll-time guard exactly: the emitted set must equal the
        // resolvable set (D-6), otherwise chest JSON and bag rolls diverge.
        if (!Gt6LootTables.resolvable(entry)) {
            return null;
        }
        String itemId = switch (entry.ref()) {
            case Gt6LootTables.VanillaRef ref -> exists("minecraft", ref.path())
                ? "minecraft:" + ref.path() : null;
            case Gt6LootTables.ModernRef ref -> exists(Gt6ModernCore.MOD_ID, ref.path())
                ? Gt6ModernCore.MOD_ID + ":" + ref.path() : null;
            case Gt6LootTables.FormMaterialRef ref ->
                org.gt6modern.neoforge.registration.Gt6Items.catalogFormItems()
                    .containsKey(ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,
                        org.gt6modern.core.content.MaterialFormKeys.FORM_PATH_PREFIX
                            + ref.form()))
                    ? Gt6ModernCore.MOD_ID + ":"
                        + org.gt6modern.core.content.MaterialFormKeys.FORM_PATH_PREFIX
                        + ref.form() : null;
            case Gt6LootTables.ExternalModRef ref -> null;
            case Gt6LootTables.UnavailableRef ref -> null;
        };
        if (itemId == null) {
            return null;
        }
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:item");
        json.addProperty("weight", entry.weight());
        json.addProperty("name", itemId);
        JsonArray functions = new JsonArray();
        if (entry.ref() instanceof Gt6LootTables.FormMaterialRef form) {
            JsonObject setComponents = new JsonObject();
            setComponents.addProperty("function", "minecraft:set_components");
            JsonObject components = new JsonObject();
            components.addProperty("gt6modern:material_id", "gt6modern:" + form.material());
            setComponents.add("components", components);
            functions.add(setComponents);
        }
        JsonObject setCount = new JsonObject();
        setCount.addProperty("function", "minecraft:set_count");
        JsonObject count = new JsonObject();
        count.addProperty("type", "minecraft:uniform");
        count.addProperty("min", (float) entry.minCount());
        count.addProperty("max", (float) entry.maxCount());
        setCount.add("count", count);
        functions.add(setCount);
        json.add("functions", functions);
        return json;
    }

    private static boolean exists(String namespace, String path) {
        return BuiltInRegistries.ITEM.containsKey(
            ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    @Override
    public String getName() {
        return "P12-G08 S3 GT6 dungeon loot tables";
    }
}
