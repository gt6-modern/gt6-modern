// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Six source slots, one result slot, six input tanks and two output-only drain tanks. */
public final class ToolMixingBowlBlockEntity extends BlockEntity {
    public static final net.neoforged.neoforge.client.model.data.ModelProperty<java.util.Optional<org.gt6modern.core.fluid.FluidId>> DISPLAY_FLUID = new net.neoforged.neoforge.client.model.data.ModelProperty<>();
    public static final net.neoforged.neoforge.client.model.data.ModelProperty<ItemStack> DISPLAY_ITEM = new net.neoforged.neoforge.client.model.data.ModelProperty<>();
    private final ItemStackHandler items = new ItemStackHandler(7) {
        @Override protected void onContentsChanged(int slot) { changed(); }
    };
    private final FluidTank[] inputs = java.util.stream.IntStream.range(0, 6)
        .mapToObj(ignored -> new FluidTank(8000, fluid -> !fluid.isEmpty())).toArray(FluidTank[]::new);
    private final FluidTank[] outputs = java.util.stream.IntStream.range(0, 2)
        .mapToObj(ignored -> new FluidTank(8000)).toArray(FluidTank[]::new);

    public ToolMixingBowlBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_MIXING_BOWL.get(), pos, state);
    }

    boolean interact(Player player, InteractionHand hand, Direction side) {
        ItemStack held = player.getItemInHand(hand);
        if (ToolItemStateAdapter.supportsAction(held, "plunger")) return plunge(player, held);
        if (side == Direction.UP && ToolItemStateAdapter.supportsAction(held, "mixer")) {
            return process(player, held, true);
        }
        if (side == Direction.UP && process(player, held, false)) return true;
        ItemStack result = items.extractItem(6, 64, false);
        if (!result.isEmpty()) {
            player.addItem(result);
            if (!result.isEmpty()) Block.popResource(level, worldPosition.above(), result);
            changed();
            return true;
        }
        return false;
    }

    boolean collectInputs(Player player) {
        if (!player.getMainHandItem().isEmpty()) return false;
        for (int slot = 0; slot < 6; slot++) {
            ItemStack stored = items.extractItem(slot, 64, false);
            if (!stored.isEmpty()) {
                player.addItem(stored);
                if (!stored.isEmpty()) Block.popResource(level, worldPosition.above(), stored);
                changed();
                return true;
            }
        }
        return false;
    }

    boolean insertHeld(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return false;
        ItemStack remainder = held;
        for (int slot = 0; slot < 6 && !remainder.isEmpty(); slot++) remainder = items.insertItem(slot, remainder, false);
        if (remainder.getCount() == held.getCount()) return false;
        player.setItemInHand(hand, remainder);
        changed();
        return true;
    }

    private boolean plunge(Player player, ItemStack tool) {
        FluidTank selected = java.util.Arrays.stream(outputs).filter(tank -> !tank.isEmpty()).findFirst()
            .orElseGet(() -> java.util.Arrays.stream(inputs).filter(tank -> !tank.isEmpty()).findFirst().orElse(null));
        if (selected == null) return false;
        int amount = Math.min(1000, selected.getFluidAmount());
        var next = ToolItemStateAdapter.prepareUse(tool, "plunger", amount, level.random);
        if (next.isEmpty()) return false;
        if (selected.drain(amount, IFluidHandler.FluidAction.EXECUTE).getAmount() != amount)
            throw new IllegalStateException("Mixing bowl plunger changed after preflight");
        ToolItemStateAdapter.write(tool, next.get());
        player.getInventory().setChanged();
        changed();
        return true;
    }

    private boolean process(Player player, ItemStack heldTool, boolean withTool) {
        if (level == null || level.isClientSide) return false;
        var adapter = new ItemStackRecipeAdapter();
        java.util.List<RecipeItemStack> semanticItems = new java.util.ArrayList<>(6);
        for (int slot = 0; slot < 6; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            semanticItems.add(stack.isEmpty() ? RecipeItemStack.emptySlot()
                : adapter.toRecipeInput(stack, level.registryAccess()).orElse(null));
        }
        if (semanticItems.stream().anyMatch(java.util.Objects::isNull)) return false;
        var fluidAdapter = new FluidStackAdapter();
        var semanticFluids = java.util.Arrays.stream(inputs).filter(tank -> !tank.isEmpty())
            .map(FluidTank::getFluid).map(fluidAdapter::toCore).flatMap(java.util.Optional::stream).toList();
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess()).findManual(
            RecipeMapId.parse("gt6modern:mixer"), semanticItems, semanticFluids, 32);
        if (found.isEmpty()) return false;
        var match = found.get();
        var recipe = match.recipe();
        long totalWork;
        try { totalWork = ToolWork.total(recipe.durationTicks(), recipe.energy().unitsPerTick()); }
        catch (ArithmeticException invalidWork) { return false; }
        org.gt6modern.core.machine.tool.ToolItemState preparedTool = null;
        if (withTool) {
            long returnedWork = java.math.BigInteger.valueOf(totalWork).add(java.math.BigInteger.valueOf(3))
                .divide(java.math.BigInteger.valueOf(4)).longValueExact();
            preparedTool = ToolItemStateAdapter.prepareUse(heldTool, "mixer", Math.max(1, returnedWork), level.random)
                .orElse(null);
            if (preparedTool == null) return false;
        }
        java.util.List<ItemStack> itemOutputs = new java.util.ArrayList<>();
        for (int index = 0; index < recipe.itemOutputs().size(); index++) {
            ItemStack candidate = adapter.toMinecraftOutput(recipe.itemOutputs().get(index), level.registryAccess());
            int chance = recipe.outputChances().get(index);
            int count = 0;
            if (chance >= 10_000) count = candidate.getCount();
            else for (int item = 0; item < candidate.getCount(); item++) if (level.random.nextInt(10_000) < chance) count++;
            if (count > 0) itemOutputs.add(candidate.copyWithCount(count));
        }
        if (itemOutputs.size() > 1) return false;
        ItemStack currentOutput = items.getStackInSlot(6);
        ItemStack itemOutput = itemOutputs.isEmpty() ? ItemStack.EMPTY : itemOutputs.getFirst();
        if (!itemOutput.isEmpty() && !currentOutput.isEmpty()
            && (!ItemStack.isSameItemSameComponents(currentOutput, itemOutput)
                || currentOutput.getCount() + itemOutput.getCount() > currentOutput.getMaxStackSize())) return false;
        if (!itemOutput.isEmpty() && currentOutput.isEmpty() && itemOutput.getCount() > itemOutput.getMaxStackSize()) return false;
        if (recipe.flags().needsEmptyOutput() && (!currentOutput.isEmpty()
            || java.util.Arrays.stream(outputs).anyMatch(tank -> !tank.isEmpty()))) return false;
        for (int index = 0; index < recipe.fluidOutputs().size(); index++) {
            if (index >= outputs.length) return false;
            FluidStack platform = fluidAdapter.toPlatform(recipe.fluidOutputs().get(index));
            if (platform.isEmpty()) return false;
            if (!outputs[index].isEmpty() && (!fluidAcceptedByOccupiedOutput(platform)
                || outputs[index].getFluidAmount() >= Math.max(1000, 1 + platform.getAmount()))) return false;
            if (outputs[index].fill(platform, IFluidHandler.FluidAction.SIMULATE) != platform.getAmount()) return false;
        }
        for (var allocation : match.itemAllocations()) {
            ItemStack stack = items.getStackInSlot(allocation.slotIndex());
            if (allocation.consumedCount() > stack.getCount()) return false;
        }
        for (var consumed : match.consumedFluids()) {
            long remaining = consumed.amountMb();
            FluidStack wanted = fluidAdapter.toPlatform(consumed);
            for (FluidTank tank : inputs) if (remaining > 0
                    && FluidStack.isSameFluidSameComponents(tank.getFluid(), wanted)) {
                int drained = tank.drain(Math.toIntExact(Math.min(Integer.MAX_VALUE, remaining)), IFluidHandler.FluidAction.SIMULATE).getAmount();
                remaining -= drained;
            }
            if (remaining != 0) return false;
        }
        for (var allocation : match.itemAllocations())
            items.extractItem(allocation.slotIndex(), Math.toIntExact(allocation.consumedCount()), false);
        for (var consumed : match.consumedFluids()) {
            long remaining = consumed.amountMb();
            FluidStack wanted = fluidAdapter.toPlatform(consumed);
            for (FluidTank tank : inputs) if (remaining > 0 && FluidStack.isSameFluidSameComponents(tank.getFluid(), wanted)) {
                remaining -= tank.drain(Math.toIntExact(Math.min(Integer.MAX_VALUE, remaining)), IFluidHandler.FluidAction.EXECUTE).getAmount();
            }
        }
        if (!itemOutput.isEmpty()) {
            if (currentOutput.isEmpty()) items.setStackInSlot(6, itemOutput);
            else { currentOutput.grow(itemOutput.getCount()); items.setStackInSlot(6, currentOutput); }
        }
        for (int index = 0; index < recipe.fluidOutputs().size(); index++)
            outputs[index].fill(fluidAdapter.toPlatform(recipe.fluidOutputs().get(index)), IFluidHandler.FluidAction.EXECUTE);
        if (withTool) {
            ToolItemStateAdapter.write(heldTool, preparedTool);
            player.getInventory().setChanged();
        } else if (!player.getAbilities().instabuild) {
            player.causeFoodExhaustion((float) totalWork / 250.0F);
        }
        changed();
        return true;
    }

    private boolean fluidAcceptedByOccupiedOutput(FluidStack fluid) {
        return fluid.getFluidType().getTemperature(fluid) < vesselMeltingPoint() - 100
            && fluid.getFluidType().getDensity(fluid) >= 0 && simple(fluid);
    }

    private boolean inputAcceptedForEmptyTank(FluidStack fluid) {
        return fluid.getFluidType().getTemperature(fluid) < vesselMeltingPoint() - 100
            && fluid.getFluidType().getDensity(fluid) > 0 && simple(fluid);
    }

    private boolean simple(FluidStack fluid) {
        if (fluid.is(net.minecraft.world.level.material.Fluids.WATER)) return true;
        return org.gt6modern.neoforge.fluid.Gt6Fluids.idOf(fluid.getFluid())
            .flatMap(org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault()::get)
            .map(entry -> entry.definition().hasTag(org.gt6modern.core.fluid.FluidTag.gt6Modern("legacy/simple")))
            .orElse(false);
    }

    private long vesselMeltingPoint() {
        try {
            var id = org.gt6modern.core.registry.NamespacedId.parse(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
            var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().get(id).orElseThrow();
            return org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(
                org.gt6modern.core.material.MaterialId.parse(entry.materialId())).meltingPointKelvin();
        } catch (IllegalArgumentException | java.util.NoSuchElementException unresolved) {
            return 0;
        }
    }

    public IFluidHandler fluidHandler(net.minecraft.core.Direction side) {
        return new IFluidHandler() {
            @Override public int getTanks() { return inputs.length + outputs.length; }
            @Override public FluidStack getFluidInTank(int tank) { return tank < inputs.length
                ? inputs[tank].getFluid() : outputs[tank - inputs.length].getFluid(); }
            @Override public int getTankCapacity(int tank) { return 8000; }
            @Override public boolean isFluidValid(int tank, FluidStack stack) {
                return tank >= 0 && tank < inputs.length && inputs[tank].isFluidValid(stack);
            }
            @Override public int fill(FluidStack resource, FluidAction action) {
                if (resource.isEmpty()) return 0;
                for (FluidTank tank : inputs) if (FluidStack.isSameFluidSameComponents(tank.getFluid(), resource)) {
                    int filled = tank.fill(resource, action);
                    if (filled > 0) { if (action.execute()) changed(); return filled; }
                }
                for (FluidTank tank : inputs) if (tank.isEmpty()) {
                    if (!inputAcceptedForEmptyTank(resource)) return 0;
                    int filled = tank.fill(resource, action);
                    if (filled > 0) { if (action.execute()) changed(); return filled; }
                }
                return 0;
            }
            @Override public FluidStack drain(FluidStack resource, FluidAction action) {
                for (FluidTank tank : outputs) {
                    FluidStack drained = tank.drain(resource, action);
                    if (!drained.isEmpty()) { if (action.execute()) changed(); return drained; }
                }
                return FluidStack.EMPTY;
            }
            @Override public FluidStack drain(int maxDrain, FluidAction action) {
                for (FluidTank tank : outputs) {
                    FluidStack drained = tank.drain(maxDrain, action);
                    if (!drained.isEmpty()) { if (action.execute()) changed(); return drained; }
                }
                return FluidStack.EMPTY;
            }
        };
    }

    IFluidHandler handFluidHandler() {
        IFluidHandler external = fluidHandler(Direction.UP);
        return new IFluidHandler() {
            @Override public int getTanks() { return external.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { return external.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return external.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return external.isFluidValid(tank, stack); }
            @Override public int fill(FluidStack resource, FluidAction action) { return external.fill(resource, action); }
            @Override public FluidStack drain(FluidStack resource, FluidAction action) {
                FluidStack drained = external.drain(resource, action);
                if (!drained.isEmpty()) return drained;
                for (FluidTank tank : inputs) {
                    drained = tank.drain(resource, action);
                    if (!drained.isEmpty()) { if (action.execute()) changed(); return drained; }
                }
                return FluidStack.EMPTY;
            }
            @Override public FluidStack drain(int maximum, FluidAction action) {
                FluidStack drained = external.drain(maximum, action);
                if (!drained.isEmpty()) return drained;
                for (FluidTank tank : inputs) {
                    drained = tank.drain(maximum, action);
                    if (!drained.isEmpty()) { if (action.execute()) changed(); return drained; }
                }
                return FluidStack.EMPTY;
            }
        };
    }

    void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
            items.setStackInSlot(slot, ItemStack.EMPTY);
        }
        changed();
    }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
            ToolMixingBowlBlockEntity bowl) {
        BlockState above = level.getBlockState(pos.above());
        if (level.getGameTime() % 600 != 10 || !level.isRaining() || !level.canSeeSky(pos.above())
            || level.getBiome(pos).value().getModifiedClimateSettings().downfall() <= 0
            || level.getBiome(pos).value().getBaseTemperature() < .2F
            || !above.getFluidState().isEmpty()
            || above.isFaceSturdy(level, pos.above(), Direction.DOWN)
            || above.isFaceSturdy(level, pos.above(), Direction.UP)) return;
        int amount = Math.max(1, (int) (level.getBiome(pos).value().getModifiedClimateSettings().downfall() * 200));
        if (level.isThundering()) amount *= 2;
        int filled = bowl.fluidHandler(Direction.UP).fill(
            new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
        if (filled > 0) bowl.changed();
    }

    private void changed() {
        setChanged();
        requestModelDataUpdate();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override public net.neoforged.neoforge.client.model.data.ModelData getModelData() {
        FluidStack display = java.util.Arrays.stream(outputs).filter(tank -> !tank.isEmpty()).map(FluidTank::getFluid)
            .findFirst().orElseGet(() -> java.util.Arrays.stream(inputs).filter(tank -> !tank.isEmpty())
                .map(FluidTank::getFluid).findFirst().orElse(FluidStack.EMPTY));
        java.util.Optional<org.gt6modern.core.fluid.FluidId> fluid = display.isEmpty() ? java.util.Optional.empty()
            : new FluidStackAdapter().toCore(display).map(org.gt6modern.core.fluid.FluidVolume::fluidId);
        ItemStack item = ItemStack.EMPTY;
        if (fluid.isEmpty()) for (int slot = 6; slot >= 0; slot--) if (!items.getStackInSlot(slot).isEmpty()) {
            item = items.getStackInSlot(slot).copyWithCount(1); break;
        }
        return net.neoforged.neoforge.client.model.data.ModelData.builder()
            .with(DISPLAY_FLUID, fluid).with(DISPLAY_ITEM, item).build();
    }

    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag,
            net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var data = new net.minecraft.nbt.CompoundTag();
        data.putInt("version", 1);
        data.put("items", items.serializeNBT(registries));
        var inputTanks = new net.minecraft.nbt.ListTag();
        for (FluidTank tank : inputs) inputTanks.add(fluidTag(tank.getFluid()));
        var outputTanks = new net.minecraft.nbt.ListTag();
        for (FluidTank tank : outputs) outputTanks.add(fluidTag(tank.getFluid()));
        data.put("input_tanks", inputTanks);
        data.put("output_tanks", outputTanks);
        tag.put("gt6modern_mixing_bowl", data);
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag,
            net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_mixing_bowl", net.minecraft.nbt.Tag.TAG_COMPOUND)) return;
        var data = tag.getCompound("gt6modern_mixing_bowl");
        if (data.getInt("version") != 1) return;
        items.deserializeNBT(registries, data.getCompound("items"));
        restoreTanks(inputs, data.getList("input_tanks", net.minecraft.nbt.Tag.TAG_COMPOUND));
        restoreTanks(outputs, data.getList("output_tanks", net.minecraft.nbt.Tag.TAG_COMPOUND));
        requestModelDataUpdate();
    }
    private net.minecraft.nbt.CompoundTag fluidTag(FluidStack fluid) {
        var tag = new net.minecraft.nbt.CompoundTag();
        new FluidStackAdapter().toCore(fluid).ifPresent(volume -> {
            tag.putString("fluid_id", volume.fluidId().toString());
            tag.putLong("amount_mb", volume.amountMb());
        });
        return tag;
    }
    private void restoreTanks(FluidTank[] tanks, net.minecraft.nbt.ListTag encoded) {
        var adapter = new FluidStackAdapter();
        for (int index = 0; index < tanks.length; index++) {
            tanks[index].setFluid(FluidStack.EMPTY);
            if (index >= encoded.size()) continue;
            var tank = encoded.getCompound(index);
            if (!tank.contains("fluid_id")) continue;
            try {
                FluidStack restored = adapter.toPlatform(new org.gt6modern.core.fluid.FluidVolume(
                    org.gt6modern.core.fluid.FluidId.parse(tank.getString("fluid_id")), tank.getLong("amount_mb")));
                if (!restored.isEmpty() && restored.getAmount() <= 8000) tanks[index].setFluid(restored);
            } catch (IllegalArgumentException | ArithmeticException ignored) { }
        }
    }
}
