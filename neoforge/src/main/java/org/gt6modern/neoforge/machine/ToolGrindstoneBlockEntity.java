// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Source abrasive supply and subsequent sharpening state. */
public final class ToolGrindstoneBlockEntity extends BlockEntity {
    private int abrasive;
    private int clicks;
    public ToolGrindstoneBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_GRINDSTONE.get(), pos, state);
    }
    public void supply(ItemStack held, boolean creative) {
        if (abrasive > 0) return;
        int supplied = held.is(Items.SOUL_SAND) ? 16 : held.is(Items.RED_SAND) || held.is(Items.SANDSTONE) ? 8
            : held.is(Items.SAND) ? 4 : 0;
        if (supplied == 0) return;
        if (!creative) held.shrink(1);
        abrasive = supplied;
        clicks = 0;
        setChanged();
    }
    public void interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) { clicks = 0; return; }
        if (abrasive <= 0) { supply(held, player.getAbilities().instabuild); return; }
        if (!player.getAbilities().instabuild && ++clicks < 10) return;
        clicks = 0;
        if (!held.isEnchanted() || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem())
            .getNamespace().equals("gt6modern")) {
            int originalAbrasive = abrasive;
            ToolRecipeTransaction.sharpening(level, worldPosition, player, hand,
                () -> level.getBlockEntity(worldPosition) == this && abrasive == originalAbrasive && abrasive > 0,
                () -> { if (!player.getAbilities().instabuild) abrasive--; setChanged(); });
            return;
        }
        var enchantments = held.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
            net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        if (enchantments.keySet().stream().anyMatch(enchantment -> enchantment.is(net.minecraft.tags.EnchantmentTags.CURSE))) return;
        long enchantmentCost = 0;
        for (var enchantment : enchantments.keySet()) {
            enchantmentCost += enchantment.value().getMinCost(enchantments.getLevel(enchantment));
        }
        int experience = (int) Math.min(Integer.MAX_VALUE, (enchantmentCost + 1) / 2);
        if (experience <= 0) return;
        ItemStack output = held.copyWithCount(1);
        output.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
            net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        var original = player.getInventory().items.stream().map(ItemStack::copy).toList();
        var next = original.stream().map(ItemStack::copy)
            .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        ItemStack originalHand = held.copy();
        ItemStack nextHand = held.copy();
        if (!player.getAbilities().instabuild) nextHand.shrink(1);
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND) next.set(player.getInventory().selected, nextHand);
        for (int slot = 0; slot < next.size() && !output.isEmpty(); slot++) {
            ItemStack target = next.get(slot);
            if (target.isEmpty()) { next.set(slot, output.copy()); output.setCount(0); }
            else if (ItemStack.isSameItemSameComponents(target, output) && target.getCount() < target.getMaxStackSize()) {
                target.grow(1); output.shrink(1);
            }
        }
        net.minecraft.world.entity.item.ItemEntity overflow = null;
        if (!output.isEmpty()) {
            overflow = new net.minecraft.world.entity.item.ItemEntity(level, player.getX(), player.getY() + .5, player.getZ(), output);
            overflow.setNoPickUpDelay();
            if (!level.addFreshEntity(overflow)) return;
        }
        var orb = new net.minecraft.world.entity.ExperienceOrb(level, worldPosition.getX() + .5,
            worldPosition.getY() + 1.25, worldPosition.getZ() + .5, experience);
        if (!level.addFreshEntity(orb)) {
            if (overflow != null) overflow.discard();
            return;
        }
        boolean unchanged = ItemStack.matches(originalHand, player.getItemInHand(hand));
        for (int slot = 0; slot < original.size(); slot++) {
            unchanged &= ItemStack.matches(original.get(slot), player.getInventory().items.get(slot));
        }
        if (!unchanged) { if (overflow != null) overflow.discard(); orb.discard(); return; }
        for (int slot = 0; slot < next.size(); slot++) player.getInventory().items.set(slot, next.get(slot));
        if (hand == net.minecraft.world.InteractionHand.OFF_HAND) player.setItemInHand(hand, nextHand);
        player.getInventory().setChanged();
        if (!player.getAbilities().instabuild) player.causeFoodExhaustion(.5F);
        setChanged();
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var state = new net.minecraft.nbt.CompoundTag();
        state.putInt("version", 1);
        state.putInt("abrasive", abrasive);
        tag.put("gt6modern_grindstone", state);
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_grindstone", net.minecraft.nbt.Tag.TAG_COMPOUND)) return;
        var state = tag.getCompound("gt6modern_grindstone");
        int candidate = state.getInt("abrasive");
        if (state.getInt("version") == 1 && candidate >= 0 && candidate <= 16) abrasive = candidate;
    }
}
