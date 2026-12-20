// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Assets for {@code gt6modern:dungeon_chest} (#849).
 *
 * <p>{@link org.gt6modern.neoforge.block.DungeonChestBlock} extends {@link ChestBlock}, so its
 * state is the vanilla chest state: four horizontal facings × three {@link ChestType} values ×
 * waterlogged. The hand-written blockstate that shipped with P12-G08-S4 pointed every variant at
 * {@code minecraft:block/chest}, which has no elements, and the block never opted into
 * {@code RenderShape.MODEL}; a dungeon chest drew nothing in world. This provider emits the full
 * 24-state blockstate itself, over the same closed loot-chest model the standalone 32745 loot
 * chest already uses ({@code block/machine/storage_item/loot_chest_closed}, tinted Stone), plus
 * the item model and the self-drop loot table.</p>
 */
public final class DungeonChestAssetsProvider implements DataProvider {
    /** The closed loot-chest model the dungeon chest draws: the legacy replaced chest is 32745. */
    static final String MODEL = Gt6ModernCore.MOD_ID + ":block/machine/storage_item/loot_chest_closed";

    private final PackOutput output;

    public DungeonChestAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID);
        Path data = output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve(Gt6ModernCore.MOD_ID);
        writes.add(DataProvider.saveStable(cache, blockstate(),
            assets.resolve("blockstates/dungeon_chest.json")));
        writes.add(DataProvider.saveStable(cache, itemModel(),
            assets.resolve("models/item/dungeon_chest.json")));
        writes.add(DataProvider.saveStable(cache, lootTable(),
            data.resolve("loot_table/blocks/dungeon_chest.json")));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Dungeon chest assets: " + Gt6ModernCore.MOD_ID;
    }

    /** All 24 {@link ChestBlock} states, each over the closed loot-chest model. */
    static JsonObject blockstate() {
        JsonObject variants = new JsonObject();
        for (ChestType type : ChestType.values()) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (boolean waterlogged : new boolean[] {false, true}) {
                    JsonObject variant = new JsonObject();
                    variant.addProperty("model", MODEL);
                    int y = rotationFor(facing);
                    if (y != 0) {
                        variant.addProperty("y", y);
                    }
                    variants.add(
                        "facing=" + facing.getSerializedName()
                            + ",type=" + type.getSerializedName()
                            + ",waterlogged=" + waterlogged,
                        variant);
                }
            }
        }
        JsonObject state = new JsonObject();
        state.add("variants", variants);
        return state;
    }

    /** Degrees of Y rotation for a chest facing; the model's latch faces north at 0. */
    static int rotationFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0;
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> throw new IllegalArgumentException(
                "A chest facing must be horizontal, got " + facing);
        };
    }

    static JsonObject itemModel() {
        JsonObject model = new JsonObject();
        model.addProperty("parent", MODEL);
        return model;
    }

    /** Self-drop, matching the table P12-G08-S4 shipped by hand. */
    static JsonObject lootTable() {
        ResourceLocation drop = Gt6Blocks.DUNGEON_CHEST_ID;
        JsonObject survivesExplosion = new JsonObject();
        survivesExplosion.addProperty("condition", "minecraft:survives_explosion");
        JsonArray conditions = new JsonArray();
        conditions.add(survivesExplosion);

        JsonObject item = new JsonObject();
        item.addProperty("type", "minecraft:item");
        item.addProperty("name", drop.toString());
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
        table.addProperty("random_sequence",
            ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "blocks/" + drop.getPath()).toString());
        return table;
    }
}
