// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.machine.tool.ToolActionCatalog;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Single component owner shared by tool actions, recipe assembly and rendering. */
public final class ToolItemStateAdapter {
    private ToolItemStateAdapter() { }
    public static Optional<ToolItemState> read(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : Optional.ofNullable(stack.get(Gt6DataComponents.TOOL_STATE.get()));
    }
    public static void write(ItemStack stack, ToolItemState state) {
        if (stack.isEmpty()) throw new IllegalArgumentException("An empty stack cannot carry tool state");
        stack.set(Gt6DataComponents.TOOL_STATE.get(), java.util.Objects.requireNonNull(state));
    }
    public static Optional<ToolItemState> prepareUse(ItemStack stack, long sourceWork, net.minecraft.util.RandomSource random) {
        var actions = actions(stack);
        return actions.size() == 1
            ? prepareUse(stack, actions.keySet().iterator().next(), sourceWork, random) : Optional.empty();
    }
    public static Optional<ToolItemState> prepareUse(ItemStack stack, String action, long sourceWork,
        net.minecraft.util.RandomSource random) {
        var current = read(stack);
        if (current.isEmpty() || sourceWork <= 0) return Optional.empty();
        var state = current.get();
        Long ratio = actions(stack).get(action);
        if (ratio == null) return Optional.empty();
        long damage;
        try {
            damage = ToolWork.toolDamage(sourceWork, ratio);
        } catch (ArithmeticException unrepresentableDamage) {
            return Optional.empty();
        }
        if (state.broken() || state.electric() && state.storedEnergy() < damage) return Optional.empty();
        org.gt6modern.core.recipe.rule.RuleMaterialProfile primary;
        try {
            primary = RuleMaterialProfiles.require(state.primaryMaterialId());
        } catch (IllegalArgumentException unresolvedPrimary) {
            // A syntactically valid persisted identifier may not resolve in the
            // current source catalog. Reject at this resolution boundary, before RNG.
            return Optional.empty();
        }
        boolean physicalWear = true;
        if (state.electric()) {
            int quality = primary.toolQuality();
            physicalWear = random.nextInt(Math.max(10, Math.multiplyExact(quality, 20))) == 0;
        }
        return state.use(damage, physicalWear);
    }
    public static boolean supportsAction(ItemStack stack, String action) {
        return actions(stack).containsKey(action);
    }
    private static java.util.Map<String, Long> actions(ItemStack stack) {
        var current = read(stack);
        if (current.isEmpty()) return java.util.Map.of();
        var state = current.get();
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("gt6modern") || !id.getPath().startsWith("standalone_tool_")) {
            return java.util.Map.of();
        }
        String actualForm = id.getPath().substring("standalone_tool_".length());
        // Mode transitions have their own source graph. An unrecognized mode must
        // not turn an unrelated item into a different tool by naming a callback.
        if (!state.mode().equals("default") && !state.mode().equals(actualForm)) return java.util.Map.of();
        return ToolActionCatalog.actions(actualForm);
    }
}
