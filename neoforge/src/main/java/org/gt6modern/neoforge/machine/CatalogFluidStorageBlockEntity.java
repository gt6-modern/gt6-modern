// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CatalogFluidStorageDefinition;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Material-aware storage backed by the pure-core bounded container state. */
public final class CatalogFluidStorageBlockEntity extends BlockEntity implements FluidTapFillableHost, FluidFunnelHost, FluidTapHost, FluidNozzleHost {
    private final CatalogFluidStorageTank tank;
    private final org.gt6modern.core.machine.BarrelOperatingState operating;
    private final IFluidHandler exposedTank;
    private final BarrelAttachmentSessions attachments;
    public CatalogFluidStorageBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.CATALOG_FLUID_STORAGE.get(), pos, state);
        var entry = ((CatalogFluidStorageBlock) state.getBlock()).entry();
        var definition = CatalogFluidStorageDefinition.of(entry.legacyId(),
            RuleMaterialProfiles.require(MaterialId.parse(entry.materialId())).meltingPointKelvin());
        tank = new CatalogFluidStorageTank(definition, this::setChanged);
        operating = new org.gt6modern.core.machine.BarrelOperatingState(!definition.cell() && !definition.keepsFilter());
        attachments = new BarrelAttachmentSessions(tank, () -> definition.cell() || operating.sealed(), () -> {
            var registries = level == null ? net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY) : level.registryAccess();
            var saved = tank.save(registries);
            return () -> { tank.load(saved, registries); setChanged(); };
        });
        exposedTank = definition.cell() ? tank : BarrelOperatingData.gate(tank, operating, attachments::busy);
    }
    public IFluidHandler fluidHandler(Direction side) { return exposedTank; }
    /** Raw control progress belongs to barrel timers, never Cell storage. */
    boolean supportsControlProgress() { return !tank.definition().cell(); }
    SensorReading progressSensorReading() {
        return tank.definition().cell() ? SensorReading.ZERO
            : new SensorReading(operating.sealedTicks(), operating.maximumTicks());
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return tank.definition().cell() ? saveWithoutMetadata(registries) : super.getUpdateTag(registries);
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return tank.definition().cell() ? net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this) : null;
    }
    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        loadWithComponents(tag, registries);
        if (level != null && level.isClientSide && tank.definition().cell()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        if (!packet.getTag().isEmpty()) handleUpdateTag(packet.getTag(), registries);
    }
    @Override public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide && tank != null && tank.definition().cell()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }
    net.minecraft.world.ItemInteractionResult useTool(net.minecraft.world.item.ItemStack held,
        net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return tank.definition().cell() || attachments.busy() ? net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
            : BarrelToolInteraction.use(this, tank, operating, tank::clearEmptyFilter, held, player, hand);
    }
    void serverTick() {
        if (tank.definition().cell() || attachments.busy()) return;
        var saved = operating.snapshot();
        var completed = BarrelFermentation.tick(operating, tank.getFluidInTank(0), tank.storedAmountMb());
        if (completed.isPresent()) {
            try { tank.applyRecipeOutput(completed.orElseThrow()); }
            catch (IllegalArgumentException rejected) { /* Unsafe products leave input intact under the storage policy. */ }
        } else if (operating.completedLastTick()) {
            tank.loadPortable(net.neoforged.neoforge.fluids.FluidStack.EMPTY);
            setChanged();
        }
        if (!saved.equals(operating.snapshot())) setChanged();
        BarrelAutomaticOutput.tick(this, tank, operating);
    }
    @Override public IFluidHandler fluidTapTarget(Direction side) {
        return tank.definition().cell() && side == Direction.UP ? tank : null;
    }
    @Override public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        return side == null ? null : attachments.funnel();
    }
    @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        return side == null ? null : attachments.tap();
    }
    @Override public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
        return openFluidTapSource(side);
    }
    public void writeToItem(ItemStack stack) {
        CatalogFluidStorageItemHandler.write(stack, tank, operating);
    }
    public void loadFromItem(ItemStack stack) {
        if (attachments.busy()) return;
        try {
            operating.restore(CatalogFluidStorageItemHandler.read(stack, tank));
            setChanged();
        } catch (IllegalArgumentException ignored) { }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("gt6modern_fluid_storage", tank.save(registries));
        if (!tank.definition().cell()) BarrelOperatingData.write(tag, operating);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (attachments.busy()) return;
        if (!tag.contains("gt6modern_fluid_storage", Tag.TAG_COMPOUND)) return;
        try {
            var mode = BarrelOperatingData.read(tag, !tank.definition().cell() && !tank.definition().keepsFilter());
            tank.load(tag.getCompound("gt6modern_fluid_storage"), registries);
            operating.restore(mode);
        }
        catch (RuntimeException ignored) { }
    }
}
