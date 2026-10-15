// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.core.machine.MachineCatalogEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Standalone helper for the existing runtime portable bottle crate payload.
 * Decorates drops and reads back portable state; no registry, GUI or world actions.
 */
final class BottleCratePortable {

    static final String ROOT_KEY = "gt6modern_bottle_crate";

    private static final int ENVELOPE_SCHEMA = 1;
    private static final String KEY_SCHEMA = "schema";
    private static final String KEY_MACHINE_ID = "machine_id";
    private static final String KEY_STATE = "state";

    private BottleCratePortable() {
    }

    /**
     * Copies and decorates at most the first nonempty matching {@code expectedItem}
     * stack (count exactly 1) with a portable envelope. Preserves list length, order
     * and all input objects. Returns an immutable list.
     */
    static List<ItemStack> decorateDrops(List<ItemStack> loot, Item expectedItem,
            MachineCatalogEntry entry, CompoundTag portableState) {
        Objects.requireNonNull(loot, "loot");
        Objects.requireNonNull(expectedItem, "expectedItem");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(portableState, "portableState");

        // Fresh/crafted crates have no portable envelope. An empty harvest must remain
        // component-equivalent to those stacks, not merely retain their numeric limit.
        if (portableState.getList("Items", Tag.TAG_COMPOUND).isEmpty()) return List.copyOf(loot);

        List<ItemStack> result = new ArrayList<>(loot);
        boolean decorated = false;

        for (int i = 0; i < result.size(); i++) {
            if (decorated) {
                break;
            }
            ItemStack original = result.get(i);
            if (original == null || original.isEmpty()) {
                continue;
            }
            if (original.getItem() != expectedItem) {
                continue;
            }
            if (original.getCount() != 1) {
                continue;
            }

            ItemStack copy = original.copy();

            CompoundTag envelope = new CompoundTag();
            envelope.putInt(KEY_SCHEMA, ENVELOPE_SCHEMA);
            envelope.putString(KEY_MACHINE_ID, entry.id().toString());
            envelope.put(KEY_STATE, portableState.copy());

            CompoundTag custom = copy.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            custom.put(ROOT_KEY, envelope);
            copy.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));

            copy.set(DataComponents.MAX_STACK_SIZE, 1);

            result.set(i, copy);
            decorated = true;
        }

        return List.copyOf(result);
    }

    /**
     * Reads and validates the portable envelope from the given stack without mutating it.
     */
    static Optional<CompoundTag> read(ItemStack stack, Item expectedItem,
            MachineCatalogEntry entry, HolderLookup.Provider registries) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(expectedItem, "expectedItem");
        Objects.requireNonNull(entry, "entry");

        if (stack.isEmpty() || stack.getItem() != expectedItem) {
            throw new IllegalArgumentException("Portable payload requires the expected item");
        }

        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) {
            return Optional.empty();
        }

        CompoundTag customTag = custom.copyTag();
        if (!customTag.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            // Absent root key is tolerated.
            if (!customTag.contains(ROOT_KEY)) {
                return Optional.empty();
            }
            // Present but wrong type: reject.
            throw new IllegalArgumentException("Portable envelope root must be a compound");
        }

        CompoundTag envelope = customTag.getCompound(ROOT_KEY);

        if (!envelope.contains(KEY_SCHEMA, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Portable envelope schema missing or wrong type");
        }
        if (envelope.getInt(KEY_SCHEMA) != ENVELOPE_SCHEMA) {
            throw new IllegalArgumentException("Unsupported portable envelope schema: " + envelope.getInt(KEY_SCHEMA));
        }

        if (!envelope.contains(KEY_MACHINE_ID, Tag.TAG_STRING)) {
            throw new IllegalArgumentException("Portable envelope machine_id missing or wrong type");
        }
        if (!entry.id().toString().equals(envelope.getString(KEY_MACHINE_ID))) {
            throw new IllegalArgumentException("Portable envelope machine_id mismatch");
        }

        if (!envelope.contains(KEY_STATE, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Portable envelope state missing or wrong type");
        }
        CompoundTag state = envelope.getCompound(KEY_STATE);

        if (!CatalogBottleCrateRuntime.handles(entry)) {
            throw new IllegalArgumentException("Portable payload requires an implemented wood or material bottle crate");
        }
        CatalogBottleCrateRuntime runtime = new CatalogBottleCrateRuntime(() -> {}, player -> false, () -> false);
        runtime.load(state.copy(), registries);

        if (!runtime.isEmpty()) {
            if (stack.getCount() != 1) {
                throw new IllegalArgumentException("Portable payload requires a single item");
            }
            Integer maxStack = stack.get(DataComponents.MAX_STACK_SIZE);
            if (maxStack == null || maxStack.intValue() != 1) {
                throw new IllegalArgumentException("Portable payload requires MAX_STACK_SIZE of 1");
            }
        }

        return Optional.of(state.copy());
    }

}
