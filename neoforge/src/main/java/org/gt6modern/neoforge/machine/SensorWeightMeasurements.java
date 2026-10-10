// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.block.BumblelyzerBlockEntity;

/**
 * Weight measurement source resolution for weight-family sensors.
 */
final class SensorWeightMeasurements {

    private SensorWeightMeasurements() {
    }

    static SensorReading measure(SensorMeasurementKind kind, Level level, BlockPos sensorPos, Direction inputSide) {
        if (!kind.isWeightFamily()) {
            throw new IllegalArgumentException("not a weight family: " + kind);
        }
        if (inputSide == null || !(level instanceof ServerLevel serverLevel)) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        Direction from = inputSide.getOpposite();
        ExtenderTargetResolver.Target target =
                ExtenderTargetResolver.sensorTarget(serverLevel, sensorPos.relative(inputSide), from);
        if (target == null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (target.blockEntity() instanceof MachineBlockEntity relay
                && relay.extender() != null) {
            ExtenderTargetResolver.Target terminal =
                    ExtenderTargetResolver.inventoryTarget(relay, target.face());
            if (terminal == null || terminal.blockEntity() == null) {
                return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
            }
            BlockEntity terminalBe = terminal.blockEntity();
            if (terminalBe instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null) {
                return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
            }
            IItemHandler facade = relay.itemHandler(target.face());
            if (facade == null) {
                return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
            }
            return measureInventorySource(kind, terminalBe, terminal.face(), () -> facade);
        }

        return measureSource(kind, target.blockEntity(), target.face(),
                () -> ExtenderTargetResolver.items(target));
    }

    static SensorReading measureSource(SensorMeasurementKind kind, BlockEntity be, Direction from,
            Supplier<IItemHandler> capability) {
        if (!kind.isWeightFamily()) {
            throw new IllegalArgumentException("not a weight family: " + kind);
        }
        if (be == null || be.isRemoved() || from == null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (be instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (be instanceof ToolSmelteryBlockEntity smeltery) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, smeltery.contentsWeightKg());
        }

        return measureInventorySource(kind, be, from, capability);
    }

    static SensorReading measureInventorySource(SensorMeasurementKind kind, BlockEntity be, Direction from,
            Supplier<IItemHandler> capability) {
        if (!kind.isWeightFamily()) {
            throw new IllegalArgumentException("not a weight family: " + kind);
        }
        if (be == null || be.isRemoved() || from == null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (be instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (be instanceof WorldlyContainer sided) {
            int[] slots = sided.getSlotsForFace(from);
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.measure(kind, slots.length,
                    i -> ItemStackWeightAdapter.weightKg(sided.getItem(slots[i])));
        }

        if (be instanceof Container container) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.measure(kind, container.getContainerSize(),
                    i -> ItemStackWeightAdapter.weightKg(container.getItem(i)));
        }

        if (!isCapabilityEligible(be)) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        IItemHandler handler = capability.get();
        if (handler == null) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }
        int savedSlotCount = handler.getSlots();
        if (savedSlotCount == 0) {
            return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, 0.0D);
        }

        if (be instanceof MachineBlockEntity machine && machine.enderGarbageDump() != null
                && be.getLevel() instanceof ServerLevel serverLevel) {
            return measureEnderGarbageDump(kind, EnderGarbageItemPool.get(serverLevel), handler, savedSlotCount);
        }

        return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.measure(kind, savedSlotCount,
                i -> ItemStackWeightAdapter.weightKg(handler.getStackInSlot(i)));
    }

    static SensorReading measureEnderGarbageDump(SensorMeasurementKind kind, EnderGarbageItemPool pool,
            IItemHandler handler, int savedSlotCount) {
        double total = 0.0D;
        for (int slot = pool.nextNonEmptySlot(0); slot >= 0 && slot < savedSlotCount;
                slot = pool.nextNonEmptySlot(slot + 1)) {
            ItemStack stack = handler.getStackInSlot(slot);
            double weight = ItemStackWeightAdapter.weightKg(stack.copyWithCount(pool.getQuantityInSlot(slot)));
            total += weight;
            SensorReading reading = org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, total);
            if (reading.value() == reading.max()) {
                return reading;
            }
        }
        return org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, total);
    }

    // Concrete whitelist mirroring the current registrations in Gt6MachineCapabilities / Gt6TransportCapabilities.
    private static boolean isCapabilityEligible(BlockEntity be) {
        return be instanceof MachineBlockEntity
                || be instanceof ToolMoldBlockEntity
                || be instanceof ToolCoinageBlockEntity
                || be instanceof BatteryBoxBlockEntity
                || be instanceof ToolCraftingTableBlockEntity
                || be instanceof BumblelyzerBlockEntity
                || be instanceof CrusherBlockEntity
                || be instanceof org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity
                || be instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
    }
}
