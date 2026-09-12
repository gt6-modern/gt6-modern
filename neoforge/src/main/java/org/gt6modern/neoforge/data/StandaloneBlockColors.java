// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.block.CatalogColoredBlock;

/** CS.java DYES_INT source order, not the modern DyeColor RGB palette. */
public final class StandaloneBlockColors {
    private static final Set<String> IDS = Set.of(
        "asphalt", "asphalt_slab", "cfoam", "cfoam_fresh", "cfoam_slab",
        "concrete", "concrete_slab", "concrete_reinforced", "concrete_reinforced_slab",
        "glass", "glass_slab", "glass_glow", "glass_glow_slab"
    );
    private static final Set<String> MACHINE_IDS = Set.of(
        "machine/placeable/324522090", "machine/placeable/324682094", "machine/placeable/324842098"
    );
    private static final int[] COLORS = {0xff202020, 0xffff0000, 0xff00ff00, 0xff604000,
        0xff0000ff, 0xff800080, 0xff00ffff, 0xffc0c0c0, 0xff808080, 0xffffc0c0,
        0xff80ff80, 0xffffff00, 0xff8080ff, 0xffff00ff, 0xffff8000, 0xffffffff};

    private StandaloneBlockColors() { }

    public static boolean contains(String path) { return IDS.contains(path); }
    public static boolean containsMachine(String path) { return MACHINE_IDS.contains(path); }

    public static int item(ItemStack stack, int tint) {
        if (tint != 0) return -1;
        String encoded = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
            .properties().get("color");
        if (encoded == null) return COLORS[0];
        try {
            int color = Integer.parseInt(encoded);
            return color >= 0 && color < 16 ? COLORS[color] : COLORS[0];
        } catch (NumberFormatException invalid) {
            return COLORS[0];
        }
    }

    public static int block(BlockState state, BlockAndTintGetter level, BlockPos pos, int tint) {
        return tint == 0 && state.hasProperty(CatalogColoredBlock.COLOR)
            ? COLORS[state.getValue(CatalogColoredBlock.COLOR)] : -1;
    }
}
