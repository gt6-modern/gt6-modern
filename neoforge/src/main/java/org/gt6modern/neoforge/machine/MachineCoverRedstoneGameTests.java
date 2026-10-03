// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class MachineCoverRedstoneGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
        timeoutTicks = 40)
    public void emitterCoverDrivesAdjacentRedstoneWire(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        var machineBlock = Gt6Blocks.machineBlocks().get(
            ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();

        BlockPos machinePos = new BlockPos(3, 2, 3);
        BlockPos northSupport = new BlockPos(4, 1, 2);
        BlockPos centerSupport = new BlockPos(4, 1, 3);
        BlockPos southSupport = new BlockPos(4, 1, 4);
        BlockPos northWire = new BlockPos(4, 2, 2);
        BlockPos centerWire = new BlockPos(4, 2, 3);
        BlockPos southWire = new BlockPos(4, 2, 4);

        helper.setBlock(machinePos, machineBlock);
        helper.setBlock(northSupport, Blocks.STONE);
        helper.setBlock(centerSupport, Blocks.STONE);
        helper.setBlock(southSupport, Blocks.STONE);
        helper.setBlock(northWire, Blocks.REDSTONE_WIRE);
        helper.setBlock(centerWire, Blocks.REDSTONE_WIRE);
        helper.setBlock(southWire, Blocks.REDSTONE_WIRE);

        MachineBlockEntity machine = (MachineBlockEntity) helper.getBlockEntity(machinePos);
        helper.assertTrue(machine != null, "the machine block entity must exist");
        helper.assertTrue(machine.portal() == null, "an ordinary catalog machine has no portal");
        helper.assertTrue(machine.sensorState() == null, "an ordinary catalog machine has no sensor state");

        SideAttachment emitter = Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(AttachmentFields.of("signal", "15"));

        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                var center = helper.getBlockState(centerWire);
                helper.assertTrue(center.getValue(RedStoneWireBlock.WEST) == RedstoneSide.SIDE,
                    "the centre wire must connect west toward the machine");
                helper.assertTrue(center.getValue(RedStoneWireBlock.POWER) == 0,
                    "the centre wire must start unpowered");
                for (Direction side : Direction.values()) {
                    machine.installCover(side, emitter);
                }
            })
            .thenIdle(2)
            .thenExecute(() -> helper.assertTrue(
                helper.getBlockState(centerWire).getValue(RedStoneWireBlock.POWER) == 15,
                "the centre wire must power up once the emitter cover is installed"))
            .thenExecute(() -> {
                for (Direction side : Direction.values()) {
                    machine.removeCover(side);
                }
            })
            .thenIdle(2)
            .thenExecute(() -> helper.assertTrue(
                helper.getBlockState(centerWire).getValue(RedStoneWireBlock.POWER) == 0,
                "the centre wire must drop back to unpowered once the cover is removed"))
            .thenSucceed();
    }
}
