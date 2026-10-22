// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.block.BumblelyzerBlock;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;

/**
 * D187: tints the imported {@code colored/*} layer of the five Bumblelyzer tiers.
 *
 * <p>Those six sprites are greyscale masks - the colour is supposed to come from the
 * machine body material, exactly as legacy composites
 * {@code sColoreds[FACES_TBS[aSide]]} with the row's {@code mRGBa}. Without a colour
 * handler the masks render as untinted grey/white and all five voltage tiers look
 * identical, which is the state Codex flagged on #457.</p>
 *
 * <p>Scope is deliberately the Bumblelyzer family only. The Bumbliary and Bumble Hive art
 * sets are not imported on this branch (they belong to the bumbliary/bumblehive batch), so
 * those blocks still render a {@code cube_bottom_top} placeholder with no greyscale mask and
 * nothing to tint.</p>
 *
 * <p>Only the base {@code colored} pass carries {@code tintindex 0}. The overlay pass stays
 * untinted because legacy composites it without a material multiplier.</p>
 */
public final class BeeBlockColors {

    /**
     * Legacy {@code MT.DATA.Electric_T[1..5]} for MTE 20541-20545, in tier order.
     *
     * <p>Authority is {@code migration/generated/machine-catalog.json}, which records each
     * row's {@code materialExpression} plus the resolved {@code materialId}: 20541 =
     * {@code Electric_T[1]} = steel_galvanized, then aluminium, stainless_steel, chromium,
     * titanium for 20545 = {@code [5]}. The array literal starts at index 0 ({@code TinAlloy})
     * while the voltage tiers begin at <b>[1]</b>, so reading it from its first element shifts
     * every tier down by one - which is exactly the mistake this comment exists to prevent.</p>
     */
    private static final String[] TIER_MATERIALS = {
        "steel_galvanized",
        "aluminium",
        "stainless_steel",
        "chromium",
        "titanium",
    };

    private BeeBlockColors() {
    }

    /** The base-pass tint for one Bumblelyzer; white for any other block. */
    public static int tint(Block block) {
        if (block instanceof BumblelyzerBlock bumblelyzer) {
            int tier = Math.min(Math.max(bumblelyzer.tier(), 1), TIER_MATERIALS.length);
            return argb(TIER_MATERIALS[tier - 1]);
        }
        return 0xFFFFFFFF;
    }

    /** Item-side tint, resolved through the BlockItem's block. */
    public static int tint(Item item) {
        return item instanceof BlockItem blockItem ? tint(blockItem.getBlock()) : 0xFFFFFFFF;
    }

    /**
     * Registered from {@code Gt6Client.bootstrap}. Only blocks that actually carry a
     * tinted base pass are registered, so a model without a {@code tintindex} cannot pick up
     * a colour from a neighbouring handler.
     */
    public static void registerBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        for (Block block : tintedBlocks()) {
            event.register((state, level, pos, tintIndex) -> tint(block), block);
        }
    }

    public static void registerItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        for (Item item : tintedItems()) {
            event.register((stack, tintIndex) -> tint(item), item);
        }
    }

    /** The five Bumblelyzer tiers - the only bee blocks with an imported greyscale mask. */
    public static List<Block> tintedBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (var holder : Gt6Blocks.BUMBLELYZERS) {
            blocks.add(holder.get());
        }
        return blocks;
    }

    /** Item counterparts of {@link #tintedBlocks()}. */
    public static List<Item> tintedItems() {
        List<Item> items = new ArrayList<>();
        for (var holder : Gt6BumbleItems.BUMBLELYZERS) {
            items.add(holder.get());
        }
        return items;
    }

    private static int argb(String path) {
        return CompleteMaterialAppearance.display(new MaterialId(Gt6ModernCore.MOD_ID, path)).argb();
    }
}
