// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** One tiny-plate/coin slot; coinage uses no recipe-map substitute. */
public final class ToolCoinageBlockEntity extends BlockEntity {
    private ItemStack content = ItemStack.EMPTY;
    private boolean unique;
    private java.util.List<Integer> frontRows = java.util.Collections.nCopies(16, 0);
    private java.util.List<Integer> backRows = java.util.Collections.nCopies(16, 0);
    public ToolCoinageBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_COINAGE.get(), pos, state);
    }
    public IItemHandler itemHandler(Direction side) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) {
                return slot == 0 ? content : ItemStack.EMPTY;
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot != 0 || stack.isEmpty() || !content.isEmpty() || !isTinyPlate(stack)) return stack;
                ItemStack remainder = stack.copy();
                remainder.shrink(1);
                if (!simulate) {
                    content = stack.copyWithCount(1);
                    setChanged();
                }
                return remainder;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot != 0 || amount <= 0 || content.isEmpty() || isTinyPlate(content)) return ItemStack.EMPTY;
                ItemStack extracted = content.copyWithCount(Math.min(amount, content.getCount()));
                if (!simulate) {
                    content.shrink(extracted.getCount());
                    if (content.isEmpty()) content = ItemStack.EMPTY;
                    setChanged();
                }
                return extracted;
            }
            @Override public int getSlotLimit(int slot) { return slot == 0 ? 1 : 0; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && isTinyPlate(stack);
            }
        };
    }
    public boolean hammer(Player player, InteractionHand hand) {
        if (level == null || level.isClientSide || !(content.getItem() instanceof MaterialFormItem form)
            || !form.form().legacyId().equals("plateTiny")) return false;
        String encoded = content.get(Gt6DataComponents.MATERIAL_ID.get());
        if (encoded == null) return false;
        MaterialId material;
        try { material = MaterialId.parse(encoded); }
        catch (IllegalArgumentException invalidMaterial) { return false; }
        if (!CompleteContentCatalog.loadDefault().supports(material, form.form().path())) return false;
        ItemStack output = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/placeable/32700")), content.getCount());
        if (output.isEmpty()) return false;
        org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter.write(output,
            new org.gt6modern.core.machine.tool.CoinItemState(1, material, unique, frontRows, backRows));
        ItemStack held = player.getItemInHand(hand);
        var next = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(held, "hammer", 2000, level.random);
        if (next.isEmpty()) return false;
        content = output;
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(held, next.get());
        player.getInventory().setChanged();
        setChanged();
        return true;
    }
    public boolean interact(Player player, InteractionHand hand) {
        if (!content.isEmpty()) {
            for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
                ItemStack target = player.getInventory().items.get(slot);
                if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, content)
                    && target.getCount() + content.getCount() <= target.getMaxStackSize()) {
                    target.grow(content.getCount());
                    content = ItemStack.EMPTY;
                    player.getInventory().setChanged();
                    setChanged();
                    return true;
                }
            }
            for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
                if (player.getInventory().items.get(slot).isEmpty()) {
                    player.getInventory().items.set(slot, content.copy());
                    content = ItemStack.EMPTY;
                    player.getInventory().setChanged();
                    setChanged();
                    return true;
                }
            }
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isTinyPlate(held)) return false;
        content = held.copyWithCount(1);
        if (!player.getAbilities().instabuild) held.shrink(1);
        setChanged();
        return true;
    }
    public ItemStack takeDroppedContent() {
        if (content.isEmpty()) return ItemStack.EMPTY;
        ItemStack dropped = content;
        content = ItemStack.EMPTY;
        setChanged();
        return dropped;
    }
    private static boolean isTinyPlate(ItemStack stack) {
        if (!(stack.getItem() instanceof MaterialFormItem form) || !form.form().legacyId().equals("plateTiny")) {
            return false;
        }
        String encoded = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (encoded == null) return false;
        try {
            MaterialId material = MaterialId.parse(encoded);
            return CompleteContentCatalog.loadDefault().supports(material, form.form().path());
        } catch (IllegalArgumentException invalidMaterial) {
            return false;
        }
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var state = new net.minecraft.nbt.CompoundTag();
        state.putInt("version", 1);
        if (!content.isEmpty()) state.put("content", content.save(registries));
        state.putBoolean("unique", unique);
        state.putIntArray("front_rows", frontRows);
        state.putIntArray("back_rows", backRows);
        tag.put("gt6modern_coinage", state);
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_coinage", net.minecraft.nbt.Tag.TAG_COMPOUND)) return;
        var state = tag.getCompound("gt6modern_coinage");
        if (state.getInt("version") != 1) return;
        ItemStack candidate = state.contains("content") ? ItemStack.parse(registries, state.get("content")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        if (candidate.getCount() > 1) return;
        content = candidate;
        restoreConfiguration(state);
    }
    public ItemStack portableItem() {
        ItemStack item = new ItemStack(getBlockState().getBlock());
        var root = new net.minecraft.nbt.CompoundTag();
        var configuration = new net.minecraft.nbt.CompoundTag();
        configuration.putInt("version", 1);
        configuration.putBoolean("unique", unique);
        configuration.putIntArray("front_rows", frontRows);
        configuration.putIntArray("back_rows", backRows);
        root.put("ToolCoinage", configuration);
        item.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.of(root));
        return item;
    }
    public void placedFrom(ItemStack item) {
        var custom = item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (custom == null) return;
        var configuration = custom.copyTag().getCompound("ToolCoinage");
        if (configuration.getInt("version") == 1) restoreConfiguration(configuration);
        setChanged();
    }
    private void restoreConfiguration(net.minecraft.nbt.CompoundTag state) {
        int[] front = state.getIntArray("front_rows");
        int[] back = state.getIntArray("back_rows");
        if (!validRows(front) || !validRows(back)) return;
        unique = state.getBoolean("unique");
        frontRows = java.util.Arrays.stream(front).boxed().toList();
        backRows = java.util.Arrays.stream(back).boxed().toList();
    }
    private static boolean validRows(int[] rows) {
        return rows.length == 16 && java.util.Arrays.stream(rows).allMatch(row -> row >= 0 && row <= 65535);
    }
}
