// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineEnergySides;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BasicProcessingEnergySideGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void basicProcessingCatalogEnergyFacesFollowCurrentFacing(GameTestHelper helper) {
        var entries = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING);
        require(entries.size() == 247, "reviewed basic-processing catalog row count changed");
        BlockPos pos = new BlockPos(3, 1, 3);
        BlockPos absolute = helper.absolutePos(pos);
        for (var entry : entries) {
            int mask = MachineEnergySides.parseLegacyMask(entry.energyAcceptedSides());
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                helper.setBlock(pos, Blocks.AIR);
                helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString()))
                    .get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
                for (Direction side : Direction.values()) {
                    boolean exposed = helper.getLevel().getCapability(
                        Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolute, side) != null;
                    require(exposed == MachineEnergySides.sideAllowed(mask, facing.ordinal(), side.ordinal()),
                        entry.id() + " wrong native capability at facing " + facing + " side " + side);
                }
                require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    absolute, null) != null, entry.id() + " lost context-free native probe");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void welderEnergyFacesPreserveCoverGateAndStoredLight(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        BlockPos absolute = helper.absolutePos(pos);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
            "gt6modern:machine/basic_processing/20332")).get().defaultBlockState());
        var machine = (MachineBlockEntity) helper.getBlockEntity(pos);
        var packet = new EnergyPacket(StarterEnergyTypes.LIGHT, 64, 1);
        var top = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolute, Direction.UP);
        require(top != null && top.receive(packet, false).acceptedPackets() == 1, "Welder top did not accept LU");
        long stored = machine.basicProcessing().energyBuffer().storedUnits();
        require(stored == 64, "Welder did not store exactly 64 LU");
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) continue;
            var forbidden = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolute, side);
            if (forbidden != null) forbidden.receive(packet, false);
            require(machine.basicProcessing().energyBuffer().storedUnits() == stored,
                "forbidden Welder face mutated stored LU: " + side);
            require(forbidden == null, "forbidden Welder face exposed a capability: " + side);
        }
        machine.installCover(Direction.UP, Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(AttachmentFields.of("mode", "inverted")));
        require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            absolute, Direction.UP) == null, "closed shutter did not deny allowed Welder top");
        require(machine.basicProcessing().energyBuffer().storedUnits() == stored, "cover gate changed stored LU");
        require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            absolute, null) != null, "cover changed context-free probe semantics");
        machine.removeCover(Direction.UP);
        require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            absolute, Direction.UP) != null, "removing shutter did not restore Welder top");
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
