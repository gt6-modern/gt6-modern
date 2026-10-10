// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;

class B04ForwardedSensorMeasurementsTest {
    @Test
    void maskedTargetsNeverQueryCapabilities() {
        for (Direction face : Direction.values()) {
            ExtenderTargetResolver.Target target = new ExtenderTargetResolver.Target(
                    null, new BlockPos(2, 3, 4), Blocks.CHEST.defaultBlockState(), null, face);
            org.junit.jupiter.api.Assertions.assertEquals(new BlockPos(2,3,4),target.pos());
            org.junit.jupiter.api.Assertions.assertEquals(face,target.face());
            org.junit.jupiter.api.Assertions.assertSame(Blocks.CHEST.defaultBlockState(),target.state());
            org.junit.jupiter.api.Assertions.assertNull(target.blockEntity());
            assertNull(ExtenderTargetResolver.items(target));
            assertNull(ExtenderTargetResolver.fluids(target));
        }
        assertNull(ExtenderTargetResolver.items((ExtenderTargetResolver.Target) null));
        assertNull(ExtenderTargetResolver.fluids((ExtenderTargetResolver.Target) null));
    }

    @Test
    void nullUnattachedRelayTargets() {
        assertNull(ExtenderTargetResolver.sensorTarget(null, BlockPos.ZERO, Direction.NORTH));
        assertNull(ExtenderTargetResolver.sensorTarget((MachineBlockEntity) null, Direction.NORTH));
        assertNull(ExtenderTargetResolver.inventoryTarget(null, Direction.NORTH));

        for (int id : new int[]{30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755}) {
            org.gt6modern.core.machine.MachineCatalogEntry entry =
                org.gt6modern.core.machine.MachineCatalog.loadDefault().getByLegacyId(id).get(0);
            net.minecraft.resources.ResourceLocation idKey =
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            net.minecraft.world.level.block.Block block =
                org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(idKey).get();
            MachineBlockEntity host = new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            org.junit.jupiter.api.Assertions.assertNotNull(host.extender());
            assertNull(host.getLevel());
            for (Direction face : Direction.values()) {
                assertNull(ExtenderTargetResolver.sensorTarget(host, face));
                assertNull(ExtenderTargetResolver.inventoryTarget(host, face));
            }
            assertNull(ExtenderTargetResolver.sensorTarget(host, null));
            assertNull(ExtenderTargetResolver.inventoryTarget(host, null));
        }
    }

    @Test
    void pureFacingSelection() {
        for (Direction front : Direction.values()) {
            for (Direction second : Direction.values()) {
                for (Direction access : Direction.values()) {
                    Direction expected = access == front ? second : front;
                    org.junit.jupiter.api.Assertions.assertEquals(
                        expected, ExtenderTargetResolver.targetSide(front, second, access));
                }
            }
        }
    }

    @Test
    void inventoryLeafGuardsAcrossFourTiers() {
        java.util.function.Supplier<net.neoforged.neoforge.items.IItemHandler> throwingSupplier = () -> {
            throw new AssertionError("capability queried");
        };
        for (org.gt6modern.core.machine.sensor.SensorMeasurementKind kind
                : org.gt6modern.core.machine.sensor.SensorMeasurementKind.values()) {
            if (!kind.isWeightFamily()) {
                continue;
            }
            net.minecraft.world.level.block.entity.ChestBlockEntity chest =
                    new net.minecraft.world.level.block.entity.ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
            org.gt6modern.core.machine.sensor.SensorReading expected =
                    new org.gt6modern.core.machine.sensor.SensorReading(0, 65535);
            org.junit.jupiter.api.Assertions.assertEquals(expected,
                    SensorWeightMeasurements.measureInventorySource(kind, chest, Direction.NORTH, throwingSupplier));
            org.junit.jupiter.api.Assertions.assertEquals(expected,
                    SensorWeightMeasurements.measureInventorySource(kind, chest, null, throwingSupplier));
            chest.setRemoved();
            org.junit.jupiter.api.Assertions.assertEquals(expected,
                    SensorWeightMeasurements.measureInventorySource(kind, chest, Direction.NORTH, throwingSupplier));
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.measureInventorySource(
                        org.gt6modern.core.machine.sensor.SensorMeasurementKind.ITEMOMETER,
                        null, Direction.NORTH, throwingSupplier));
    }

    @Test
    void pendingLootInventoryLeafPreservesKeySeed() {
        net.minecraft.world.level.block.entity.ChestBlockEntity chest =
                new net.minecraft.world.level.block.entity.ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> key =
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.LOOT_TABLE,
                        net.minecraft.resources.ResourceLocation.parse("minecraft:chests/simple_dungeon"));
        chest.setLootTable(key);
        chest.setLootTableSeed(123456789L);
        java.util.function.Supplier<net.neoforged.neoforge.items.IItemHandler> throwingSupplier = () -> {
            throw new AssertionError("capability queried");
        };
        for (int i = 0; i < 3; i++) {
            for (org.gt6modern.core.machine.sensor.SensorMeasurementKind kind
                    : org.gt6modern.core.machine.sensor.SensorMeasurementKind.values()) {
                if (!kind.isWeightFamily()) {
                    continue;
                }
                org.junit.jupiter.api.Assertions.assertEquals(
                        new org.gt6modern.core.machine.sensor.SensorReading(0, 65535),
                        SensorWeightMeasurements.measureInventorySource(kind, chest, Direction.NORTH, throwingSupplier));
            }
            org.junit.jupiter.api.Assertions.assertEquals(key, chest.getLootTable());
            org.junit.jupiter.api.Assertions.assertEquals(123456789L, chest.getLootTableSeed());
        }
    }

    @Test
    void sourceLeafTypeGuards() {
        net.minecraft.world.level.block.entity.ChestBlockEntity chest =
                new net.minecraft.world.level.block.entity.ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        for (org.gt6modern.core.machine.sensor.SensorMeasurementKind kind : new org.gt6modern.core.machine.sensor.SensorMeasurementKind[] {
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.ELECTROMETER,
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.LASEROMETER }) {
            org.junit.jupiter.api.Assertions.assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO,
                    SensorTransportMeasurements.measureSource(kind, null));
            org.junit.jupiter.api.Assertions.assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO,
                    SensorTransportMeasurements.measureSource(kind, chest));
        }
        for (org.gt6modern.core.machine.sensor.SensorMeasurementKind kind : new org.gt6modern.core.machine.sensor.SensorMeasurementKind[] {
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.GIBBLOMETER,
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.KILO_GIBBLOMETER }) {
            org.junit.jupiter.api.Assertions.assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO,
                    SensorPressureMeasurements.measureSource(kind, null));
            org.junit.jupiter.api.Assertions.assertEquals(org.gt6modern.core.machine.sensor.SensorReading.ZERO,
                    SensorPressureMeasurements.measureSource(kind, chest));
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> SensorTransportMeasurements.measureSource(
                        org.gt6modern.core.machine.sensor.SensorMeasurementKind.ITEMOMETER, chest));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> SensorPressureMeasurements.measureSource(
                        org.gt6modern.core.machine.sensor.SensorMeasurementKind.ITEMOMETER, chest));
    }

    @Test
    void rawPhysicalContainerUsesEachWeightTier() throws Exception {
        ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        ItemStack stack = new ItemStack(Items.IRON_INGOT, 1);
        chest.setItem(0, stack);
        double kg = ItemStackWeightAdapter.weightKg(stack);
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            boolean isWeight = kind.isWeightFamily();
            if (!isWeight) {
                continue;
            }
            for (Direction face : Direction.values()) {
                SensorReading expected = org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, kg);
                SensorReading actual = SensorWeightMeasurements.measureInventorySource(kind, chest, face, () -> {
                    throw new AssertionError("capability queried");
                });
                org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
            }
        }
        org.junit.jupiter.api.Assertions.assertEquals(1, stack.getCount());
    }

    @Test
    void inventoryFallbackDoesNotReadSpecialSmelteryWeight() throws Exception {
        ToolSmelteryBlockEntity smeltery = new ToolSmelteryBlockEntity(BlockPos.ZERO, org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/tool_machine/1022")).get().defaultBlockState());
        var profile = org.gt6modern.core.machine.tool.ToolThermalCatalog.all().get(org.gt6modern.core.registry.NamespacedId.parse(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(smeltery.getBlockState().getBlock()).toString()));
        var iron = org.gt6modern.core.material.MaterialId.gt6Modern("iron");
        var state = new org.gt6modern.core.machine.tool.SmelteryState(profile, 293, org.gt6modern.core.recipe.rule.RuleMaterialProfiles::require);
        state.add(java.util.List.of(new org.gt6modern.core.machine.tool.MoltenMaterialState(iron, org.gt6modern.core.material.MaterialAmount.ONE_WHOLE)), 293);
        B04SensorWeightMeasurementsTest.field(ToolSmelteryBlockEntity.class, "materials").set(smeltery, state);
        var snapshot = state.snapshot();
        double kg = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(iron).weight(org.gt6modern.core.material.MaterialAmount.ONE_WHOLE);
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            boolean isWeight = kind.isWeightFamily();
            if (!isWeight) {
                continue;
            }
            SensorReading expected = org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, kg);
            org.junit.jupiter.api.Assertions.assertEquals(expected, SensorWeightMeasurements.measureSource(kind, smeltery, Direction.NORTH, () -> {
                throw new AssertionError("capability queried");
            }));
            org.junit.jupiter.api.Assertions.assertEquals(new SensorReading(0, 65535), SensorWeightMeasurements.measureInventorySource(kind, smeltery, Direction.NORTH, () -> {
                throw new AssertionError("capability queried");
            }));
        }
        org.junit.jupiter.api.Assertions.assertEquals(snapshot, state.snapshot());
    }
}
