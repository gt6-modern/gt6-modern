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
        Direction side = hit.getDirection();
        ItemStack held = player.getItemInHand(hand);
        boolean hammering = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.supportsAction(held, "hammer");
        if (side != Direction.UP) {
            if (!hammering) { split(player); return; }
            if (side == Direction.DOWN) return;
            Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            hammer(player, hand, held, bendMap(facing, side,
                hit.getLocation().x - worldPosition.getX(),
                hit.getLocation().z - worldPosition.getZ()));
            return;
        }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        double coordinate = facing.getAxis() == Direction.Axis.Z
            ? hit.getLocation().x - worldPosition.getX() : hit.getLocation().z - worldPosition.getZ();
        int slot = coordinate < 0.5 ? 0 : 1;
        if (hammering) {
            hammer(player, hand, held, MAPS.get(0));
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

    /**
     * Legacy MultiTileEntityAnvil.java99-129: one map per struck side. UP uses the normal anvil
     * map; along-axis horizontal sides use the perpendicular hit coordinate with strict &lt; or
     * &gt; .5 selecting Small and exactly .5 selecting Big; perpendicular sides use the Small
     * pairs WEST+NORTH, EAST+SOUTH, NORTH+WEST, SOUTH+EAST and Big otherwise.
     */
    private static RecipeMapId bendMap(Direction facing, Direction side, double hitX, double hitZ) {
        if (side.getAxis() == Direction.Axis.Y) return MAPS.get(0);
        if (facing.getAxis() == side.getAxis()) {
            return switch (facing) {
                case WEST -> hitZ < 0.5 ? MAPS.get(1) : MAPS.get(2);
                case EAST -> hitZ > 0.5 ? MAPS.get(1) : MAPS.get(2);
                case NORTH -> hitX < 0.5 ? MAPS.get(1) : MAPS.get(2);
                case SOUTH -> hitX > 0.5 ? MAPS.get(1) : MAPS.get(2);
                default -> MAPS.get(0);
            };
        }
        boolean small = switch (facing) {
            case WEST -> side == Direction.NORTH;
            case EAST -> side == Direction.SOUTH;
            case NORTH -> side == Direction.WEST;
            case SOUTH -> side == Direction.EAST;
            default -> false;
        };
        return small ? MAPS.get(1) : MAPS.get(2);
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

    private void hammer(Player player, InteractionHand hand, ItemStack tool, RecipeMapId map) {
        var adapter = new ItemStackRecipeAdapter();
        var inputs = new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        for (int slot = 0; slot < 2; slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) { inputs.add(org.gt6modern.core.recipe.RecipeItemStack.emptySlot()); continue; }
            var input = adapter.toRecipeInput(stack, level.registryAccess());
            if (input.isEmpty()) return;
            inputs.add(input.get());
        }
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(map, inputs, List.of(), Long.MAX_VALUE);
        if (found.isEmpty() || !found.get().recipe().fluidInputs().isEmpty()
            || !found.get().recipe().fluidOutputs().isEmpty()) return;
        var match = found.get();
        int fatigueFactor = player.hasEffect(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN)
            ? player.getEffect(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN).getAmplifier() + 2 : 1;
        int hasteFactor = player.hasEffect(net.minecraft.world.effect.MobEffects.DIG_SPEED)
            ? player.getEffect(net.minecraft.world.effect.MobEffects.DIG_SPEED).getAmplifier() + 2 : 1;
        long work;
        long actionWork;
        try {
            work = org.gt6modern.core.machine.tool.ToolWork.total(
                match.recipe().durationTicks(), match.recipe().energy().unitsPerTick());
            actionWork = org.gt6modern.core.machine.tool.ToolAnvilRules.actionWork(work, fatigueFactor, hasteFactor);
        }
        catch (ArithmeticException invalid) { return; }
        var prepared = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(
            tool, "hammer", actionWork, level.random);
        if (prepared.isEmpty()) return;
        var resolved = new java.util.ArrayList<ItemStack>();
        try { for (var output : match.recipe().itemOutputs()) resolved.add(adapter.toMinecraftOutput(output, level.registryAccess())); }
        catch (RuntimeException invalid) { return; }
        var outputs = rolledOutputs(match.recipe(), resolved);
        for (var allocation : match.itemAllocations()) {
            ItemStack stack = inventory.getStackInSlot(allocation.slotIndex());
            if (allocation.consumedCount() > stack.getCount()) return;
        }
        for (var allocation : match.itemAllocations()) inventory.extractItem(allocation.slotIndex(), Math.toIntExact(allocation.consumedCount()), false);
        for (ItemStack output : outputs) if (!player.addItem(output.copy())) Block.popResource(level, worldPosition.above(), output.copy());
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(tool, prepared.orElseThrow());
        durability -= actionWork;
        if (durability <= 0) breakWornAnvil();
        player.causeFoodExhaustion(work / 5000.0F * fatigueFactor);
        setChanged();
    }

    /**
     * Legacy MultiTileEntityAnvil.java127 drops {@code mMaterial.mTargetSmashing} scraps. Every
     * registered anvil material keeps OreDictMaterial.java288's identity default: MT.java only
     * overrides smashing for WoodTreated/WoodPolished/Ceramic/Brick/Porcelain/IronMagnetic/
     * SteelMagnetic/NeodymiumMagnetic/TungstenSintered/RefinedGlowstone/RefinedObsidian/RefinedIron,
     * and the ANY.Steel/BlackSteel/BlueSteel/RedSteel/W aliases copy the identity smashing of their
     * concrete MT material (ANY.java120-124), which the catalog maps to the entry's material id.
     */
    private void breakWornAnvil() {
        var material = org.gt6modern.core.material.MaterialId.parse(
            ((ToolAnvilBlock) getBlockState().getBlock()).entry().materialId());
        Block.popResource(level, worldPosition, org.gt6modern.neoforge.item.MaterialFormStacks.create(
            material, "scrap_gt", 48 + level.random.nextInt(16)));
        level.removeBlock(worldPosition, false);
    }

    /**
     * Modern chance contract (ToolRecipeTransaction.java69-88): 10000 guarantees the full
     * count without RNG, 0 skips it without RNG, and a partial 1..9999 rolls per resolved
     * output item (legacy Recipe.java749-766 rolls per item, not per output stack).
     * Every output is resolved and allocation-validated before any consumption; rolling
     * only decides which resolved stacks are emitted.
     */
    private java.util.List<ItemStack> rolledOutputs(org.gt6modern.core.recipe.UniversalProcessingRecipe recipe,
            java.util.List<ItemStack> resolved) {
        var chances = recipe.outputChances();
        var rolled = new java.util.ArrayList<ItemStack>();
        for (int index = 0; index < resolved.size(); index++) {
            int chance = chances.get(index);
            var stack = resolved.get(index);
            if (chance >= 10000) { rolled.add(stack); continue; }
            if (chance <= 0) continue;
            int kept = 0;
            for (int item = 0; item < stack.getCount(); item++) {
                if (level.random.nextInt(10000) < chance) kept++;
            }
            if (kept > 0) {
                var produced = stack.copy();
                produced.setCount(kept);
                rolled.add(produced);
            }
        }
        return rolled;
    }

    /** Top-adapter retained for package tests: a null-player automatic strike defaults to the normal map. */
    long hammerAutomatically(long availableToolWork) {
        return hammerAutomatically(availableToolWork, Direction.UP, 0.5, 0.5);
    }

    long hammerAutomatically(long availableToolWork, Direction side, double hitX, double hitZ) {
        if (level == null || level.isClientSide || availableToolWork <= 0) return 0;
        var adapter = new ItemStackRecipeAdapter();
        var inputs = new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        for (int slot = 0; slot < 2; slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) { inputs.add(org.gt6modern.core.recipe.RecipeItemStack.emptySlot()); continue; }
            var input = adapter.toRecipeInput(stack, level.registryAccess());
            if (input.isEmpty()) return 0;
            inputs.add(input.get());
        }
        RecipeMapId map = bendMap(getBlockState().getValue(HorizontalDirectionalBlock.FACING), side, hitX, hitZ);
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(map, inputs, List.of(), Long.MAX_VALUE);
        if (found.isEmpty() || !found.get().recipe().fluidInputs().isEmpty()
            || !found.get().recipe().fluidOutputs().isEmpty()) return 0;
        var match = found.get();
        long actionWork;
        try {
            long work = org.gt6modern.core.machine.tool.ToolWork.total(
                match.recipe().durationTicks(), match.recipe().energy().unitsPerTick());
            actionWork = org.gt6modern.core.machine.tool.ToolAnvilRules.actionWork(work, 1, 1);
        } catch (ArithmeticException invalid) { return 0; }
        var resolved = new java.util.ArrayList<ItemStack>();
        try {
            for (var output : match.recipe().itemOutputs()) {
                resolved.add(adapter.toMinecraftOutput(output, level.registryAccess()));
            }
        } catch (RuntimeException invalid) { return 0; }
        var outputs = rolledOutputs(match.recipe(), resolved);
        for (var allocation : match.itemAllocations()) {
            if (allocation.consumedCount() > inventory.getStackInSlot(allocation.slotIndex()).getCount()) return 0;
        }
        for (var allocation : match.itemAllocations()) {
            inventory.extractItem(allocation.slotIndex(), Math.toIntExact(allocation.consumedCount()), false);
        }
        for (ItemStack output : outputs) Block.popResource(level, worldPosition.above(), output.copy());
        durability -= actionWork;
        if (durability <= 0) breakWornAnvil();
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
