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
 * <p>Display naming: replayable catalog rows (static legacy names and material/tier
 * parameterized concatenations) resolve per-variant translation keys; rows whose
 * legacy registration collapsed multiple materials/tiers into one catalog row keep
 * one of the 26 family translation keys suffixed with the legacy numeric id.</p>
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
        if (entry.legacyId() == 1102) return Component.translatable("machine.gt6modern.solid_bronze");
        if (entry.legacyId() == 1202) return Component.translatable("machine.gt6modern.boiler_bronze");

        // P12-H05 S1/S2: every catalog row whose legacy name is replayable (literal
        // static names from S1, material/tier-parameterized concatenations from S2)
        // resolves a per-variant key; the generated catalogs guarantee the key exists
        // in both en_us and zh_cn. The remaining collapsed-loop rows keep the
        // family-template + legacy-id placeholder until a per-material block split
        // lands (see docs/reports/P12-H05-GAP-PLAN.md G2).
        if (entry.hasReplayableLocalizedName()) {
            return Component.translatable(variantKey(entry));
        }

        return Component.translatable(
            "machine.gt6modern." + familyKey(entry.family()),
            Component.literal(String.valueOf(entry.legacyId()))
        );
    }

    /** Stable per-variant key derived from the modern catalog id, not the localized text. */
    public static String variantKey(MachineCatalogEntry variant) {
        return "machine.gt6modern.variant."
            + variant.id().path().replace('/', '.');
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
        java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (entry.legacyId() == 1102) lines.add(Component.translatable("message.gt6modern.solid_bronze.fuel_hint"));
    }

    private static String familyKey(MachineFamily family) {
        return family.name().toLowerCase(java.util.Locale.ROOT);
    }
}
