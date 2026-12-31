// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.item.bumble.BumbleGeneData;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * Adapter between the 36-slot {@link ItemStackHandler} and the pure
 * {@link BumbliaryInventory} model.
 *
 * <p>Legacy stacks translate by caste item + Data Components; a stack without a gene
 * payload resolves to fresh random outsider-plains genes, mirroring the legacy
 * {@code Util.getBumbleTag} fallback (pinned legacy {@code 3703e403}). The royal slot
 * always maps a single bee; comb slots carry the family-mapped comb item.</p>
 */
public final class BumbliaryInventoryAdapter {

    private final ItemStackHandler handler;
    private final RandomGenerator random;

    public BumbliaryInventoryAdapter(ItemStackHandler handler, RandomGenerator random) {
        this.handler = handler;
        this.random = random;
    }

    /** Reads the handler into a fresh semantic inventory. */
    public BumbliaryInventory read() {
        BumbliaryInventory inv = new BumbliaryInventory();
        for (int slot = 0; slot < BumbliaryInventory.SLOT_COUNT; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (slot == BumbliaryInventory.SLOT_ROYAL) {
                if (stack.getItem() instanceof BumbleBeeItem) {
                    inv.setRoyal(bee(stack));
                }
            } else if (slot == BumbliaryInventory.SLOT_DRONE) {
                if (stack.getItem() instanceof BumbleBeeItem) {
                    inv.dedicatedDrone().set(0,
                        new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
                }
            } else if (contains(BumbliaryInventory.DRONE_SLOTS, slot)) {
                if (stack.getItem() instanceof BumbleBeeItem) {
                    inv.droneSlots().set(index(BumbliaryInventory.DRONE_SLOTS, slot),
                        new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
                }
            } else if (contains(BumbliaryInventory.DEAD_SLOTS, slot)) {
                if (stack.getItem() instanceof BumbleBeeItem) {
                    inv.deadSlots().set(index(BumbliaryInventory.DEAD_SLOTS, slot),
                        new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
                }
            } else if (contains(BumbliaryInventory.COMB_SLOTS, slot)) {
                BumbleComb comb = comb(stack);
                if (comb != null) {
                    inv.combSlots().set(index(BumbliaryInventory.COMB_SLOTS, slot),
                        new BumbliaryInventory.CombStack(comb, stack.getCount()));
                }
            }
        }
        return inv;
    }

    /**
     * Writes the semantic inventory back over the handler. Slots holding a stack this
     * adapter cannot represent (a non-bee item in a bee slot, a non-comb item in a comb
     * slot) are left untouched, and the model's entries are placed into the remaining
     * slots of their group: a foreign stack neither rewrites itself into a dead bee nor
     * swallows a model entry the logic placed in its index. Entries that fit in no free
     * slot of their group (foreign stacks can take capacity the model still counts as
     * available) are returned instead of being dropped.
     *
     * @return stacks that fit in no free slot; the caller decides where they go
     */
    public List<ItemStack> write(BumbliaryInventory inv) {
        boolean[] foreign = new boolean[BumbliaryInventory.SLOT_COUNT];
        for (int slot = 0; slot < BumbliaryInventory.SLOT_COUNT; slot++) {
            foreign[slot] = isForeign(slot, handler.getStackInSlot(slot));
            if (!foreign[slot]) {
                handler.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        List<ItemStack> overflow = new ArrayList<>(0);
        if (inv.royal() != null) {
            if (foreign[BumbliaryInventory.SLOT_ROYAL]) {
                overflow.add(stack(inv.royal(), 1));
            } else {
                handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, stack(inv.royal(), 1));
            }
        }
        boolean[] used = new boolean[BumbliaryInventory.SLOT_COUNT];
        var dedicated = inv.dedicatedDrone().get(0);
        if (dedicated != null) {
            if (!foreign[BumbliaryInventory.SLOT_DRONE]) {
                used[BumbliaryInventory.SLOT_DRONE] = true;
                handler.setStackInSlot(BumbliaryInventory.SLOT_DRONE,
                    stack(dedicated.bee(), dedicated.count()));
            } else {
                // The dedicated slot is blocked: keep the drone in the machine in a free
                // general drone slot rather than discarding it.
                writeBeeEntry(dedicated, BumbliaryInventory.DRONE_SLOTS, foreign, used, overflow);
            }
        }
        writeBeeStacks(inv.droneSlots(), BumbliaryInventory.DRONE_SLOTS, foreign, used, overflow);
        writeBeeStacks(inv.deadSlots(), BumbliaryInventory.DEAD_SLOTS, foreign, used, overflow);
        writeCombs(inv.combSlots(), foreign, used, overflow);
        return overflow;
    }

    private void writeBeeStacks(java.util.List<BumbliaryInventory.BeeStack> stacks, int[] slots,
            boolean[] foreign, boolean[] used, List<ItemStack> overflow) {
        for (var entry : stacks) {
            if (entry != null) writeBeeEntry(entry, slots, foreign, used, overflow);
        }
    }

    private void writeBeeEntry(BumbliaryInventory.BeeStack entry, int[] slots,
            boolean[] foreign, boolean[] used, List<ItemStack> overflow) {
        int target = freeSlot(slots, foreign, used);
        if (target < 0) {
            overflow.add(stack(entry.bee(), entry.count()));
            return;
        }
        used[target] = true;
        handler.setStackInSlot(target, stack(entry.bee(), entry.count()));
    }

    private void writeCombs(java.util.List<BumbliaryInventory.CombStack> stacks,
            boolean[] foreign, boolean[] used, List<ItemStack> overflow) {
        for (var entry : stacks) {
            if (entry == null) continue;
            int target = freeSlot(BumbliaryInventory.COMB_SLOTS, foreign, used);
            if (target < 0) {
                overflow.add(new ItemStack(Gt6BumbleCombs.item(entry.comb()), entry.count()));
                continue;
            }
            used[target] = true;
            handler.setStackInSlot(target,
                new ItemStack(Gt6BumbleCombs.item(entry.comb()), entry.count()));
        }
    }

    /** First slot of {@code slots} that is not foreign and not yet written. */
    private static int freeSlot(int[] slots, boolean[] foreign, boolean[] used) {
        for (int slot : slots) {
            if (!foreign[slot] && !used[slot]) return slot;
        }
        return -1;
    }

    /** True when {@code slot} holds a non-empty stack this adapter's model cannot represent. */
    private static boolean isForeign(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (contains(BumbliaryInventory.COMB_SLOTS, slot)) return comb(stack) == null;
        if (slot == BumbliaryInventory.SLOT_ROYAL || slot == BumbliaryInventory.SLOT_DRONE
            || contains(BumbliaryInventory.DRONE_SLOTS, slot)
            || contains(BumbliaryInventory.DEAD_SLOTS, slot)) {
            return !(stack.getItem() instanceof BumbleBeeItem);
        }
        return true;
    }

    /** Resolves a bee ItemStack, defaulting missing genes to random outsider plains. */
    public BumbleBee bee(ItemStack stack) {
        Integer speciesId = stack.get(Gt6DataComponents.BUMBLE_SPECIES.get());
        Boolean scanned = stack.get(Gt6DataComponents.BUMBLE_SCANNED.get());
        int resolvedSpecies = speciesId != null && org.gt6modern.core.bee.BumbleSpeciesCatalog.exists(speciesId)
            ? speciesId : 0;
        boolean resolvedScanned = scanned == Boolean.TRUE;
        BumbleGeneData geneData = stack.get(Gt6DataComponents.BUMBLE_GENES.get());
        BumbleGenes genes = geneData != null ? geneData.genes()
            : BumbleGenes.randomOutsider(random);
        int caste;
        if (stack.getItem() instanceof BumbleBeeItem beeItem) {
            caste = beeItem.caste();
        } else {
            caste = BumbleMeta.DEAD;
        }
        return new BumbleBee(resolvedSpecies, caste, resolvedScanned, genes);
    }

    /** Builds a bee ItemStack carrying species/scan/genes components. */
    public ItemStack stack(BumbleBee bee, int count) {
        net.minecraft.world.item.Item item = switch (bee.caste()) {
            case BumbleMeta.DRONE -> Gt6BumbleItems.DRONE.get();
            case BumbleMeta.PRINCESS -> Gt6BumbleItems.PRINCESS.get();
            case BumbleMeta.QUEEN -> Gt6BumbleItems.QUEEN.get();
            default -> Gt6BumbleItems.DEAD.get();
        };
        ItemStack stack = new ItemStack(item, count);
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(), bee.speciesId());
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), bee.scanned());
        stack.set(Gt6DataComponents.BUMBLE_GENES.get(), new BumbleGeneData(bee.genes()));
        return stack;
    }

    private static BumbleComb comb(ItemStack stack) {
        for (BumbleComb comb : BumbleComb.ALL) {
            if (stack.is(Gt6BumbleCombs.item(comb))) return comb;
        }
        return null;
    }

    private static boolean contains(int[] slots, int slot) {
        for (int candidate : slots) {
            if (candidate == slot) return true;
        }
        return false;
    }

    private static int index(int[] slots, int slot) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return i;
        }
        return -1;
    }
}
