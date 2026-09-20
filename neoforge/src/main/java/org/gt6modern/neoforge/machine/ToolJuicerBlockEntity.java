// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.tool.JuicerState;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Juicer-owned atomic hand recipe, persistence and output-only fluid port. */
public final class ToolJuicerBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_juicer";
    private static final RecipeMapId MAP = RecipeMapId.parse("gt6modern:juicer");
    public static final ModelProperty<Optional<FluidId>> DISPLAY_FLUID = new ModelProperty<>();
    private final JuicerState output = new JuicerState(1);
    private final FluidStackAdapter fluids = new FluidStackAdapter();
    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override public int getTanks() { return output.tankCount(); }
        @Override public FluidStack getFluidInTank(int tank) {
            return output.contents(tank).map(fluids::toPlatform).orElse(FluidStack.EMPTY);
        }
        @Override public int getTankCapacity(int tank) { return Math.toIntExact(JuicerState.CAPACITY_MB); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            var requested = fluids.toCore(resource);
            if (requested.isEmpty()) return FluidStack.EMPTY;
            FluidStack drained = output.drain(requested.get().fluidId(), requested.get().amountMb(), !action.execute())
                .map(fluids::toPlatform).orElse(FluidStack.EMPTY);
            if (action.execute() && !drained.isEmpty()) changed();
            return drained;
        }
        @Override public FluidStack drain(int maximum, FluidAction action) {
            long ticks = level == null ? 0 : level.getGameTime();
            FluidStack drained = output.drainAny(maximum, ticks, !action.execute())
                .map(fluids::toPlatform).orElse(FluidStack.EMPTY);
            if (action.execute() && !drained.isEmpty()) changed();
            return drained;
        }
    };
    public ToolJuicerBlockEntity(BlockPos pos, BlockState state) { super(Gt6BlockEntities.TOOL_JUICER.get(), pos, state); }
    public JuicerState.Snapshot snapshot() { return output.snapshot(); }
    public IFluidHandler fluidHandler() { return fluidHandler; }

    public boolean interact(Player player, InteractionHand hand) {
        if (level == null || level.isClientSide || player instanceof net.neoforged.neoforge.common.util.FakePlayer) return false;
        ItemStack held = player.getItemInHand(hand);
        if (ToolItemStateAdapter.supportsAction(held, "plunger")) return plunge(player, held);
        return process(player, hand, held);
    }

    private boolean plunge(Player player, ItemStack tool) {
        long amount = output.plunge(true);
        if (amount <= 0) return false;
        var next = ToolItemStateAdapter.prepareUse(tool, "plunger", amount, level.random);
        if (next.isEmpty()) return false;
        long removed = output.plunge(false);
        if (removed != amount) throw new IllegalStateException("Juicer plunger preflight changed before commit");
        ToolItemStateAdapter.write(tool, next.get());
        player.getInventory().setChanged();
        changed();
        return true;
    }

    private boolean process(Player player, InteractionHand hand, ItemStack held) {
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(held, level.registryAccess());
        if (input.isEmpty()) return false;
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(MAP, List.of(input.get()), List.of(), 32);
        if (found.isEmpty()) return false;
        var match = found.get();
        var recipe = match.recipe();
        if (!recipe.fluidInputs().isEmpty()) return false;
        List<JuicerState.Output> fluidOutputs;
        long vesselMeltingPoint;
        try {
            fluidOutputs = recipe.fluidOutputs().stream().map(volume -> {
                FluidStack platform = fluids.toPlatform(volume);
                if (platform.isEmpty()) throw new java.util.NoSuchElementException();
                return new JuicerState.Output(volume,
                    platform.getFluidType().getTemperature(platform),
                    platform.getFluidType().getDensity(platform) < 0);
            }).toList();
            var machine = org.gt6modern.core.machine.MachineCatalog.loadDefault().get(
                org.gt6modern.core.registry.NamespacedId.parse(
                    BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString())).orElseThrow();
            vesselMeltingPoint = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(
                org.gt6modern.core.material.MaterialId.parse(machine.materialId())).meltingPointKelvin();
        } catch (IllegalArgumentException | java.util.NoSuchElementException unresolvedMetadata) {
            return false;
        }
        if (!output.canOutput(fluidOutputs, recipe.flags().needsEmptyOutput(), vesselMeltingPoint)) return false;
        long consumed = 0;
        for (var allocation : match.itemAllocations()) {
            if (allocation.slotIndex() != 0) return false;
            consumed = Math.addExact(consumed, allocation.consumedCount());
        }
        if (consumed <= 0 || consumed > held.getCount()) return false;
        List<ItemStack> rewards = new ArrayList<>();
        for (int index = 0; index < recipe.itemOutputs().size(); index++) {
            ItemStack candidate = adapter.toMinecraftOutput(recipe.itemOutputs().get(index), level.registryAccess());
            int chance = recipe.outputChances().get(index);
            int count = 0;
            if (chance >= 10_000) count = candidate.getCount();
            else for (int item = 0; item < candidate.getCount(); item++) if (level.random.nextInt(10_000) < chance) count++;
            if (count > 0) rewards.add(candidate.copyWithCount(count));
        }
        long work;
        try { work = ToolWork.total(recipe.durationTicks(), recipe.energy().unitsPerTick()); }
        catch (ArithmeticException invalidWork) { return false; }
        var produced = output.produce(fluidOutputs, recipe.flags().needsEmptyOutput(), vesselMeltingPoint);
        if (!produced.processed()) return false;
        held.shrink(Math.toIntExact(consumed));
        for (ItemStack reward : rewards) {
            if (!player.addItem(reward)) {
                ItemEntity dropped = new ItemEntity(level, player.getX(), player.getY() + .5, player.getZ(), reward);
                dropped.setNoPickUpDelay();
                level.addFreshEntity(dropped);
            }
        }
        player.getInventory().setChanged();
        if (!player.getAbilities().instabuild) {
            int fatigue = player.hasEffect(MobEffects.DIG_SLOWDOWN)
                ? player.getEffect(MobEffects.DIG_SLOWDOWN).getAmplifier() + 2 : 1;
            player.causeFoodExhaustion((float) work * fatigue / 10_000.0F);
        }
        level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1, 1);
        changed();
        return true;
    }

    private void changed() {
        setChanged();
        requestModelDataUpdate();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override public net.neoforged.neoforge.client.model.data.ModelData getModelData() {
        return net.neoforged.neoforge.client.model.data.ModelData.builder()
            .with(DISPLAY_FLUID, output.displayFluid()).build();
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        ListTag tanks = new ListTag();
        for (FluidTankSnapshot tank : output.snapshot().tanks()) {
            CompoundTag encoded = new CompoundTag();
            tank.contents().ifPresent(volume -> {
                encoded.putString("fluid_id", volume.fluidId().toString());
                encoded.putLong("amount_mb", volume.amountMb());
            });
            tanks.add(encoded);
        }
        data.put("tanks", tanks);
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (data.getInt("version") != 1) throw new IllegalArgumentException("Unsupported Juicer state version");
        ListTag encoded = data.getList("tanks", Tag.TAG_COMPOUND);
        List<FluidTankSnapshot> tanks = new ArrayList<>();
        for (Tag element : encoded) {
            CompoundTag tank = (CompoundTag) element;
            Optional<FluidVolume> content = Optional.empty();
            if (tank.contains("fluid_id", Tag.TAG_STRING)) {
                content = Optional.of(new FluidVolume(FluidId.parse(tank.getString("fluid_id")), tank.getLong("amount_mb")));
            }
            tanks.add(new FluidTankSnapshot(1, content));
        }
        output.restore(new JuicerState.Snapshot(1, tanks));
        requestModelDataUpdate();
    }
}
