// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.HandCrankState;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Each malformed persistence case must revoke transient player authority without changing the live latch. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class HandCrankMalformedNbtGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation CRANK = ResourceLocation.parse("gt6modern:machine/placeable/32111");
    private static final ResourceLocation RECEIVER = ResourceLocation.parse("gt6modern:machine/energy_converter/9145");

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void everyMalformedPayloadClearsPendingAuthorityWithoutCreatingAPacket(GameTestHelper helper) {
        List<java.util.function.UnaryOperator<net.minecraft.nbt.CompoundTag>> malformed = List.of(
            ignored -> new net.minecraft.nbt.CompoundTag(),
            HandCrankMalformedNbtGameTests::wrongMachine,
            HandCrankMalformedNbtGameTests::wrongSchema,
            HandCrankMalformedNbtGameTests::wrongType
        );
        for (int index = 0; index < malformed.size(); index++) {
            BlockPos crankPos = new BlockPos(2 + index * 3, 1, 3);
            BlockPos receiverPos = crankPos.north();
            helper.setBlock(crankPos, Gt6Blocks.machineBlocks().get(CRANK).get().defaultBlockState()
                .setValue(HandCrankBlock.FACING, Direction.NORTH));
            helper.setBlock(receiverPos, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
            HandCrankBlockEntity crank = (HandCrankBlockEntity) helper.getBlockEntity(crankPos);
            crank.activate(new HandCrankState.PlayerEffort(2, 1, 1));
            if (!crank.active() || !crank.playerPulsePending()) {
                throw new GameTestAssertException("test setup did not create active pending crank " + index);
            }
            net.minecraft.nbt.CompoundTag outer = crank.saveWithoutMetadata(helper.getLevel().registryAccess());
            outer.put("gt6modern_hand_crank", malformed.get(index).apply(crank.saveCrankData()));
            crank.loadWithComponents(outer, helper.getLevel().registryAccess());
            if (!crank.active() || crank.playerPulsePending()) {
                throw new GameTestAssertException("malformed payload did not preserve latch/revoke pending " + index);
            }
        }
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int index = 0; index < malformed.size(); index++) {
                BlockPos crankPos = new BlockPos(2 + index * 3, 1, 3);
                BlockPos receiverPos = crankPos.north();
                HandCrankBlockEntity crank = (HandCrankBlockEntity) helper.getBlockEntity(crankPos);
                MachineBlockEntity receiver = (MachineBlockEntity) helper.getBlockEntity(receiverPos);
                long stored = receiver.saveWithoutMetadata(helper.getLevel().registryAccess())
                    .getCompound("gt6modern_machine").getCompound("energy").getLong("stored_units");
                if (crank.active() || stored != 0) {
                    throw new GameTestAssertException("malformed payload fabricated packet " + index + ": " + stored);
                }
            }
        }).thenSucceed();
    }

    private static net.minecraft.nbt.CompoundTag wrongMachine(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.putString("machine_id", "gt6modern:machine/placeable/0"); return tag;
    }
    private static net.minecraft.nbt.CompoundTag wrongSchema(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.getCompound("state").putInt("schema_version", 2); return tag;
    }
    private static net.minecraft.nbt.CompoundTag wrongType(net.minecraft.nbt.CompoundTag valid) {
        var tag = valid.copy(); tag.getCompound("state").putString("active", "true"); return tag;
    }
}
