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
 * Assets for {@code gt6modern:dungeon_safe} (#483).
 *
 * <p>The block was fully registered — block, BlockEntity, item and translation — but no
 * data provider ever emitted its resources, so a real client logged `missing model for
 * variant` for it and the safe was invisible inside dungeon rooms a player can open.</p>
 *
 * <p>{@link org.gt6modern.neoforge.block.DungeonSafeBlock} extends {@link ChestBlock}, so
 * its state is vanilla chest state: four horizontal facings × three {@link ChestType}
 * values × waterlogged. That is 24 variants, which is exactly the count the visual QA lane
 * reported missing. Every one of them is emitted here; a double-chest state cannot occur for
 * a worldgen-placed safe, but leaving those variants out would keep the client complaining
 * and would break as soon as one is placed next to another.</p>
 *
 * <p>The safe draws its own dedicated texture sheet ({@code block/machine/chests/dungeon_safe}):
 * it is one fixed block, not a material row, so the material chest sheets are not reused and
 * nothing is tinted. The cuboid layout is the same closed chest geometry the material chests
 * use, reading a 64×64 sheet laid out for it (owner decision 2026-12-19: dedicated art).</p>
 */
public final class DungeonSafeAssetsProvider implements DataProvider {
    /** The dedicated sheet the safe model draws; a PXL-compiled texture (#483). */
    static final String SHEET = Gt6ModernCore.MOD_ID + ":block/machine/chests/dungeon_safe";

    private final PackOutput output;

    public DungeonSafeAssetsProvider(PackOutput output) {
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
            assets.resolve("blockstates/dungeon_safe.json")));
        writes.add(DataProvider.saveStable(cache, blockModel(),
            assets.resolve("models/block/dungeon_safe.json")));
        writes.add(DataProvider.saveStable(cache, itemModel(),
            assets.resolve("models/item/dungeon_safe.json")));
        writes.add(DataProvider.saveStable(cache, lootTable(),
            data.resolve("loot_table/blocks/dungeon_safe.json")));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Dungeon safe assets: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * All 24 {@link ChestBlock} states.
     *
     * <p>The model's latch is on the north face, so {@code facing=north} needs no rotation and
     * the other three turn in 90-degree steps. A safe never pairs: {@code DungeonSafeBlock}
     * keeps {@link ChestType#SINGLE} on placement and opens only a SINGLE state, so the
     * LEFT/RIGHT variants exist only because {@link ChestBlock}'s state definition carries all
     * three types. They draw the same closed single model; leaving them out would put the
     * missing-variant log back for any such state that does reach a world.</p>
     */
    static JsonObject blockstate() {
        JsonObject variants = new JsonObject();
        for (ChestType type : ChestType.values()) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (boolean waterlogged : new boolean[] {false, true}) {
                    JsonObject variant = new JsonObject();
                    variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/dungeon_safe");
                    int y = rotationFor(facing);
                    if (y != 0) {
                        variant.addProperty("y", y);
                    }
                    // Waterlogged selects nothing extra: the fluid layer is drawn by the
                    // renderer, exactly as the vanilla chest state does.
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

    /** The closed chest geometry over the safe's dedicated, untinted sheet. */
    static JsonObject blockModel() {
        return MachineBlockAssetsProvider.singleTextureChestClosedModel(SHEET);
    }

    static JsonObject itemModel() {
        JsonObject model = new JsonObject();
        model.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/dungeon_safe");
        return model;
    }

    /**
     * Self-drop, matching every other catalog block that keeps its identity when broken.
     *
     * <p>Written here rather than by adding the id to {@code Gt6Blocks.selfDroppingBlockIds}
     * so this provider owns all four resources for the block and no shared registration entry
     * has to change.</p>
     */
    static JsonObject lootTable() {
        ResourceLocation drop = Gt6Blocks.DUNGEON_SAFE_ID;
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
