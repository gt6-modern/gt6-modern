// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;

/**
 * Catalog BlockItem shell so every T127E machine block is obtainable in inventory.
 *
 * <p>Display naming is placeholder-grained: all 1,354 variants resolve to one of the 26
 * family translation keys suffixed with the legacy numeric id (e.g. "Basic Processing
 * Machine 20001"). Per-variant localised names are T127H presentation work.
 */
public class MachineBlockItem extends BlockItem {
    private final MachineCatalogEntry entry;

    public MachineBlockItem(Block block, MachineCatalogEntry entry, Properties properties) {
        super(block, properties);
        this.entry = Objects.requireNonNull(entry, "entry");
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    public Component getName(ItemStack stack) {
        if (entry.family() == MachineFamily.PLACEABLE
                && (entry.legacyId() == 32736 || entry.legacyId() >= 32760 && entry.legacyId() <= 32762)) {
            return Component.translatable("machine.gt6modern.tree_product." + entry.legacyId());
        }
        return Component.translatable(
            "machine.gt6modern." + familyKey(entry.family()),
            Component.literal(String.valueOf(entry.legacyId()))
        );
    }

    private static String familyKey(MachineFamily family) {
        return family.name().toLowerCase(java.util.Locale.ROOT);
    }
}
