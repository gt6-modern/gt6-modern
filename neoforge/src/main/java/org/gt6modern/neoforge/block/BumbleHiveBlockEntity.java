// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * Modern equivalent of {@code gregtech.tileentity.misc.MultiTileEntityBumbleHive}
 * (pinned legacy {@code 3703e403}): a worldgen hive with a 9-slot inventory, no
 * automated item I/O ({@code getAccessibleSlotsFromSide2 = none}) and contents that
 * drop only on a player harvest ({@code mDroppable}), never on explosion or
 * replacement removal. The thermometer readout and worldgen stocking are future
 * slices (G08 S4/S5).
 */
public final class BumbleHiveBlockEntity extends BlockEntity {
    static final int PERSISTENCE_SCHEMA_VERSION = 1;
    static final int SLOT_COUNT = 9;
    private static final String HIVE_DATA = "gt6modern_bumble_hive";
    private static final String SCHEMA_VERSION = "schema";
    private static final String INVENTORY = "inventory";

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public BumbleHiveBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.BUMBLE_HIVE.get(), pos, state);
    }

    /** Storage view for harvest code and tests; never exposed as an automated capability. */
    public ItemStackHandler inventory() {
        return inventory;
    }

    /**
     * Player-harvest collection ({@code onBlockHarvested} + {@code canDrop}): returns
     * every stored stack and empties the hive so the subsequent block removal cannot
     * duplicate it.
     */
    public List<ItemStack> harvestContents() {
        List<ItemStack> dropped = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                dropped.add(stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        setChanged();
        return dropped;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.put(INVENTORY, inventory.serializeNBT(registries));
        tag.put(HIVE_DATA, data);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(HIVE_DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(HIVE_DATA);
        if (data.getInt(SCHEMA_VERSION) != PERSISTENCE_SCHEMA_VERSION
            || !data.contains(INVENTORY, Tag.TAG_COMPOUND)) {
            return; // Unknown or incomplete schema: keep the default empty hive atomically.
        }
        inventory.deserializeNBT(registries, data.getCompound(INVENTORY));
    }
}
