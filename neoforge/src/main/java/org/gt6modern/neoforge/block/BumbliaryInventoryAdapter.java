// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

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
                inv.setRoyal(bee(stack));
            } else if (slot == BumbliaryInventory.SLOT_DRONE) {
                inv.dedicatedDrone().set(0,
                    new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
            } else if (contains(BumbliaryInventory.DRONE_SLOTS, slot)) {
                inv.droneSlots().set(index(BumbliaryInventory.DRONE_SLOTS, slot),
                    new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
            } else if (contains(BumbliaryInventory.DEAD_SLOTS, slot)) {
                inv.deadSlots().set(index(BumbliaryInventory.DEAD_SLOTS, slot),
                    new BumbliaryInventory.BeeStack(bee(stack), stack.getCount()));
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

    /** Writes the semantic inventory back over the handler. */
    public void write(BumbliaryInventory inv) {
        for (int slot = 0; slot < BumbliaryInventory.SLOT_COUNT; slot++) {
            handler.setStackInSlot(slot, ItemStack.EMPTY);
        }
        if (inv.royal() != null) {
            handler.setStackInSlot(BumbliaryInventory.SLOT_ROYAL, stack(inv.royal(), 1));
        }
        writeBeeStacks(inv.dedicatedDrone(), new int[] {BumbliaryInventory.SLOT_DRONE});
        writeBeeStacks(inv.droneSlots(), BumbliaryInventory.DRONE_SLOTS);
        writeBeeStacks(inv.deadSlots(), BumbliaryInventory.DEAD_SLOTS);
        for (int i = 0; i < inv.combSlots().size(); i++) {
            var stack = inv.combSlots().get(i);
            if (stack != null) {
                handler.setStackInSlot(BumbliaryInventory.COMB_SLOTS[i],
                    new ItemStack(Gt6BumbleCombs.item(stack.comb()), stack.count()));
            }
        }
    }

    private void writeBeeStacks(java.util.List<BumbliaryInventory.BeeStack> stacks, int[] slots) {
        for (int i = 0; i < slots.length && i < stacks.size(); i++) {
            var stack = stacks.get(i);
            if (stack != null) {
                handler.setStackInSlot(slots[i], stack(stack.bee(), stack.count()));
            }
        }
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
