// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** One component for coin identity, engraving, stack matching and persistence. */
public final class CoinItemStateAdapter {
    private CoinItemStateAdapter() { }
    public static Optional<CoinItemState> read(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : Optional.ofNullable(stack.get(Gt6DataComponents.COIN_STATE.get()));
    }
    public static void write(ItemStack stack, CoinItemState state) {
        if (stack.isEmpty()) throw new IllegalArgumentException("An empty stack cannot carry coin state");
        stack.set(Gt6DataComponents.COIN_STATE.get(), java.util.Objects.requireNonNull(state));
    }
}
