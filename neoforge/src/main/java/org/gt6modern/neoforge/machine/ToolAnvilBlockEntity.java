// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Two physical anvil input slots; there is no generic energy buffer. */
public final class ToolAnvilBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_tool_anvil";
    private static final List<RecipeMapId> MAPS = List.of(
        RecipeMapId.gt6Modern("anvil"), RecipeMapId.gt6Modern("anvil_bend_small"), RecipeMapId.gt6Modern("anvil_bend_big")
    );
    private ItemStackHandler inventory = new ItemStackHandler(2);
    private long durability;

    public ToolAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_ANVIL.get(), pos, state);
        durability = org.gt6modern.core.machine.tool.ToolAnvilRules.initialDurability(
            ((ToolAnvilBlock) state.getBlock()).entry().legacyId());
    }

    void interact(Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null || level.isClientSide) return;
        if (hit.getDirection() != Direction.UP) { split(player); return; }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        double coordinate = facing.getAxis() == Direction.Axis.Z
            ? hit.getLocation().x - worldPosition.getX() : hit.getLocation().z - worldPosition.getZ();
        int slot = coordinate < 0.5 ? 0 : 1;
        ItemStack held = player.getItemInHand(hand);
        if (org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(held, "hammer")) {
            hammer(player, hand, held);
            return;
        }
        if (!held.isEmpty()) {
            var input = new ItemStackRecipeAdapter().toRecipeInput(held, level.registryAccess());
            if (input.isEmpty()) return;
            var index = UniversalProcessingRecipeManager.instance().index(level.registryAccess());
            if (MAPS.stream().noneMatch(map -> index.containsInput(map, input.get()))) return;
            ItemStack remainder = inventory.insertItem(slot, held, false);
            player.setItemInHand(hand, remainder);
        } else {
            ItemStack output = inventory.extractItem(slot, 64, false);
            if (!output.isEmpty()) player.setItemInHand(hand, output);
        }
        setChanged();
    }

    private void split(Player player) {
        int source = inventory.getStackInSlot(0).isEmpty() ? 1 : 0;
        int target = 1 - source;
        ItemStack stack = inventory.getStackInSlot(source);
        if (stack.isEmpty() || !inventory.getStackInSlot(target).isEmpty()) return;
        if ((stack.getCount() & 1) != 0) {
            ItemStack odd = stack.copyWithCount(1);
            if (!player.addItem(odd)) Block.popResource(level, worldPosition.above(), odd);
            stack.shrink(1);
        }
        if (stack.getCount() > 1) {
            int half = stack.getCount() / 2;
            inventory.setStackInSlot(target, stack.copyWithCount(half));
            stack.setCount(half);
        }
        setChanged();
    }

    private void hammer(Player player, InteractionHand hand, ItemStack tool) {
        var adapter = new ItemStackRecipeAdapter();
        var inputs = new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        for (int slot = 0; slot < 2; slot++) {
            var input = adapter.toRecipeInput(inventory.getStackInSlot(slot), level.registryAccess());
            if (input.isEmpty()) return;
            inputs.add(input.get());
        }
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(MAPS.getFirst(), inputs, List.of(), Long.MAX_VALUE);
        if (found.isEmpty() || !found.get().recipe().fluidInputs().isEmpty()
            || !found.get().recipe().fluidOutputs().isEmpty()) return;
        var match = found.get();
        long work;
        long actionWork;
        try {
            work = org.gt6modern.core.machine.tool.ToolWork.total(
                match.recipe().durationTicks(), match.recipe().energy().unitsPerTick());
            actionWork = org.gt6modern.core.machine.tool.ToolAnvilRules.actionWork(work, 1, 1);
        }
        catch (ArithmeticException invalid) { return; }
        var prepared = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(
            tool, "hammer", actionWork, level.random);
        if (prepared.isEmpty()) return;
        var outputs = new java.util.ArrayList<ItemStack>();
        try { for (var output : match.recipe().itemOutputs()) outputs.add(adapter.toMinecraftOutput(output, level.registryAccess())); }
        catch (RuntimeException invalid) { return; }
        for (var allocation : match.itemAllocations()) {
            ItemStack stack = inventory.getStackInSlot(allocation.slotIndex());
            if (allocation.consumedCount() > stack.getCount()) return;
        }
        for (var allocation : match.itemAllocations()) inventory.extractItem(allocation.slotIndex(), Math.toIntExact(allocation.consumedCount()), false);
        for (ItemStack output : outputs) if (!player.addItem(output.copy())) Block.popResource(level, worldPosition.above(), output.copy());
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(tool, prepared.orElseThrow());
        durability -= actionWork;
        player.causeFoodExhaustion(work / 5000.0F);
        setChanged();
    }

    long hammerAutomatically(long availableToolWork) {
        if (level == null || level.isClientSide || availableToolWork <= 0) return 0;
        var adapter = new ItemStackRecipeAdapter();
        var inputs = new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        for (int slot = 0; slot < 2; slot++) {
            var input = adapter.toRecipeInput(inventory.getStackInSlot(slot), level.registryAccess());
            if (input.isEmpty()) return 0;
            inputs.add(input.get());
        }
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(MAPS.getFirst(), inputs, List.of(), Long.MAX_VALUE);
        if (found.isEmpty() || !found.get().recipe().fluidInputs().isEmpty()
            || !found.get().recipe().fluidOutputs().isEmpty()) return 0;
        var match = found.get();
        long actionWork;
        try {
            long work = org.gt6modern.core.machine.tool.ToolWork.total(
                match.recipe().durationTicks(), match.recipe().energy().unitsPerTick());
            actionWork = org.gt6modern.core.machine.tool.ToolAnvilRules.actionWork(work, 1, 1);
        } catch (ArithmeticException invalid) { return 0; }
        var outputs = new java.util.ArrayList<ItemStack>();
        try {
            for (var output : match.recipe().itemOutputs()) {
                outputs.add(adapter.toMinecraftOutput(output, level.registryAccess()));
            }
        } catch (RuntimeException invalid) { return 0; }
        for (var allocation : match.itemAllocations()) {
            if (allocation.consumedCount() > inventory.getStackInSlot(allocation.slotIndex()).getCount()) return 0;
        }
        for (var allocation : match.itemAllocations()) {
            inventory.extractItem(allocation.slotIndex(), Math.toIntExact(allocation.consumedCount()), false);
        }
        for (ItemStack output : outputs) Block.popResource(level, worldPosition.above(), output.copy());
        durability -= actionWork;
        setChanged();
        return actionWork;
    }

    void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int slot = 0; slot < 2; slot++) Block.popResource(level, worldPosition, inventory.extractItem(slot, 64, false));
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", ((ToolAnvilBlock) getBlockState().getBlock()).entry().id().toString());
        data.put("inventory", inventory.serializeNBT(registries));
        data.putLong("durability", durability);
        tag.put(DATA, data);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (data.getInt("version") != 1 || !data.getString("machine_id").equals(
            ((ToolAnvilBlock) getBlockState().getBlock()).entry().id().toString()
        )) return;
        CompoundTag savedInventory = data.getCompound("inventory");
        if (!savedInventory.contains("Size", Tag.TAG_INT) || savedInventory.getInt("Size") != 2) return;
        ItemStackHandler candidate = new ItemStackHandler(2);
        try {
            candidate.deserializeNBT(registries, savedInventory);
        } catch (RuntimeException invalidInventory) {
            return;
        }
        if (candidate.getSlots() != 2) return;
        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = candidate.getStackInSlot(slot);
            if (stack.getCount() < 0 || stack.getCount() > stack.getMaxStackSize()) return;
        }
        inventory = candidate;
        durability = data.contains("durability", Tag.TAG_LONG) ? data.getLong("durability") : durability;
    }
}
