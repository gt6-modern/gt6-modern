// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.BatteryItemEnergy;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogEnergyGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation BOX = ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final int EU_ID = 14010;

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_catalog_energy")
    public static void naturalBatteryBoxAcrossTwoCables(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(2, 2, 3);
        BlockPos wireA = new BlockPos(3, 2, 3);
        BlockPos wireB = new BlockPos(4, 2, 3);
        BlockPos sinkPos = new BlockPos(5, 2, 3);

        BlockState boxState = Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.EAST);
        helper.setBlock(sourcePos, boxState);
        helper.setBlock(sinkPos, boxState);

        BlockState cable = BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:transport/electric_cable/28066")).defaultBlockState();
        require(cable.getBlock() != Blocks.AIR, "cable block missing");
        helper.setBlock(wireA, cable);
        helper.setBlock(wireB, cable);

        BatteryBoxBlockEntity source = (BatteryBoxBlockEntity) helper.getBlockEntity(sourcePos);
        BatteryBoxBlockEntity sink = (BatteryBoxBlockEntity) helper.getBlockEntity(sinkPos);
        source.itemHandler(null).insertItem(0, battery(EU_ID, 32_000, 32_000), false);
        sink.itemHandler(null).insertItem(0, battery(EU_ID, 0, 32_000), false);
        long batteriesBefore = batteryEnergyIn(source);
        require(batteriesBefore == 32_000, "unexpected initial source battery sum " + batteriesBefore);

        helper.startSequence().thenIdle(42).thenExecute(() -> {
            require(source.totalEmittedUnits() > 0, "source emitted nothing");
            long drained = batteriesBefore - batteryEnergyIn(source);
            require(drained == source.energyStored() + source.totalEmittedUnits(),
                "conservation broken: drained " + drained + " != buffered " + source.energyStored()
                    + " + emitted " + source.totalEmittedUnits());
            long received = sink.energyStored() + batteryEnergyIn(sink);
            require(source.totalEmittedUnits() * 3 == received * 4,
                "loss mismatch: emitted " + source.totalEmittedUnits() + " received " + received);
        }).thenSucceed();
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }

    private static ItemStack battery(int legacyId, long stored, long capacity) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/" + legacyId))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }

    private static long batteryEnergyIn(BatteryBoxBlockEntity box) {
        long total = 0;
        var handler = box.itemHandler(null);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            BatteryItemEnergy component = handler.getStackInSlot(slot).get(Gt6DataComponents.BATTERY_ENERGY.get());
            if (component != null) total += component.stored();
        }
        return total;
    }

@GameTest(template = TEMPLATE, batch = "b04_catalog_energy", timeoutTicks = 60)
public static void simulateThenCommitSixFaces(GameTestHelper helper) {
    net.minecraft.core.BlockPos center = new net.minecraft.core.BlockPos(3, 3, 3);
    net.minecraft.core.Direction[] dirs = net.minecraft.core.Direction.values();
    for (net.minecraft.core.Direction dir : dirs) {
        helper.setBlock(center, net.minecraft.world.level.block.Blocks.AIR);
        for (net.minecraft.core.Direction n : dirs) {
            helper.setBlock(center.relative(n), net.minecraft.world.level.block.Blocks.AIR);
        }
        helper.setBlock(center, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:transport/electric_cable/28066"))
            .defaultBlockState());
        net.minecraft.core.BlockPos sinkPos = center.relative(dir.getOpposite());
        helper.setBlock(sinkPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/battery_box/14000"))
            .defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, dir.getOpposite()));

        net.minecraft.world.level.block.entity.BlockEntity wireBE = helper.getBlockEntity(center);
        net.minecraft.world.level.block.entity.BlockEntity sinkBE = helper.getBlockEntity(sinkPos);
        require(wireBE instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity,
            "expected CatalogTransportBlockEntity at wire");
        org.gt6modern.neoforge.transport.CatalogTransportBlockEntity wire =
            (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) wireBE;
        require(sinkBE instanceof org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity,
            "expected PassiveBatteryBlockEntity at sink");
        org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity sink =
            (org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity) sinkBE;

        org.gt6modern.neoforge.energy.Gt6EnergyHandler cap =
            helper.getLevel().getCapability(
                org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(center), dir);
        require(cap != null, "expected nonnull energy capability at wire " + dir);

        org.gt6modern.neoforge.energy.Gt6EnergyHandler nullSide =
            helper.getLevel().getCapability(
                org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(center), null);
        require(nullSide == null, "expected null unsided capability");

        org.gt6modern.core.energy.EnergyPacket offerE = new org.gt6modern.core.energy.EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 8, 1);
        require(cap.receive(offerE, true).acceptedPackets() == 1, "expected simulate accept 1 " + dir);
        require(sink.energyStored() == 0, "sink must be 0 after simulate " + dir);
        require(wire.energyRuntime().state().packetsThisTick() == 0, "wire packetsThisTick 0 after simulate " + dir);
        require(wire.energyRuntime().state().burnCounter() == 0, "wire burnCounter 0 after simulate " + dir);

        org.gt6modern.core.energy.EnergyPacket wrongFamily = new org.gt6modern.core.energy.EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.LIGHT, 8, 1);
        require(cap.receive(wrongFamily, false).acceptedPackets() == 0, "wrong family must receive 0 " + dir);

        org.gt6modern.core.energy.EnergyPacket realEU = new org.gt6modern.core.energy.EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 8, 1);
        require(cap.receive(realEU, false).acceptedPackets() == 1, "expected receive accept 1 " + dir);
        require(sink.energyStored() == 7, "sink must be 7 after realEU " + dir);
        require(wire.energyRuntime().state().packetsThisTick() == 1, "wire packetsThisTick 1 after realEU " + dir);
    }
    helper.succeed();
}

@GameTest(template = TEMPLATE, batch = "b04_catalog_energy", timeoutTicks = 60)
public static void overloadAcceptedPacketsBurnWire(GameTestHelper helper) {
    net.minecraft.core.BlockPos center = new net.minecraft.core.BlockPos(3, 3, 3);
    net.minecraft.core.BlockPos sinkPos = center.east();
    helper.setBlock(center.below(), net.minecraft.world.level.block.Blocks.NETHERRACK);
    helper.setBlock(center, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
        net.minecraft.resources.ResourceLocation.parse("gt6modern:transport/electric_cable/28066"))
        .defaultBlockState());
    helper.setBlock(sinkPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
        net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/battery_box/14000"))
        .defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
            net.minecraft.core.Direction.EAST));

    net.minecraft.world.level.block.entity.BlockEntity wireBE = helper.getBlockEntity(center);
    net.minecraft.world.level.block.entity.BlockEntity sinkBE = helper.getBlockEntity(sinkPos);
    require(wireBE instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity,
        "expected CatalogTransportBlockEntity at wire");
    org.gt6modern.neoforge.transport.CatalogTransportBlockEntity wire =
        (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) wireBE;
    require(sinkBE instanceof org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity,
        "expected PassiveBatteryBlockEntity at sink");
    org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity sink =
        (org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity) sinkBE;

    org.gt6modern.neoforge.energy.Gt6EnergyHandler westCap =
        helper.getLevel().getCapability(
            org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(center), net.minecraft.core.Direction.WEST);
    require(westCap != null, "expected nonnull west cap");

    for (int i = 0; i < 16; i++) {
        org.gt6modern.core.energy.EnergyPacket eu = new org.gt6modern.core.energy.EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 8, 2);
        require(westCap.receive(eu, false).acceptedPackets() == 2, "expected receive accept 2 at i=" + i);
        require(sink.energyStored() == (i + 1) * 14, "expected sink energy at i=" + i);
        require(wire.energyRuntime().state().burnCounter() == (i + 1), "expected burnCounter at i=" + i);
        require(wire.energyRuntime().state().packetsThisTick() == (i + 1) * 2, "expected packetsThisTick at i=" + i);
    }

    wire.energyRuntime().tickServer(helper.getLevel());
    require(helper.getBlockState(center).is(net.minecraft.world.level.block.Blocks.FIRE),
        "expected wire block replaced with FIRE after overload tick");
    helper.succeed();
}

}
