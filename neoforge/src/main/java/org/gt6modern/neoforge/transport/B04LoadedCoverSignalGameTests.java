// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.SignalGetter;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.AttachmentDirections;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04LoadedCoverSignalGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_loaded_cover_signals", timeoutTicks = 200)
    public static void loadedCoverSignalsPreserveSixPhysicalFacesAndNativeMaximum(GameTestHelper helper) {
        SideAttachment emitter7strong = Gt6Attachments.REDSTONE_EMITTER.defaultAttachment().withConfiguration(AttachmentFields.of("strong","1")).withState(AttachmentFields.of("signal","7"));
        BlockPos center = new BlockPos(3, 3, 3);
        GameTestSequence sequence = helper.startSequence();
        for (Direction physical : Direction.values()) {
            // Phase A: emitter-only on legacy 28066 cable, cover on physical face; must expose 7 weak/7 strong on physical,
            // and 0/0 on opposite (no cover there, emitter-only signal cannot leak).
            sequence.thenExecute(() -> {
                reset(helper, center, 28066);
                node(helper, center).attachments().install(
                    AttachmentDirections.attachmentSide(physical),
                    emitter7strong);
                assertSignals(helper, center, physical, 7, 7);
                assertSignals(helper, center, physical.getOpposite(), 0, 0);
            });

            // Phase B: native redstone wire (27000) + emitter cover on physical, mode 15; native max 14 on target STONE
            // must reach both physical and opposite, cover 7 cannot truncate the native 14.
            sequence.thenExecute(() -> {
                reset(helper, center, 27000);
                node(helper, center).attachments().install(
                    AttachmentDirections.attachmentSide(physical),
                    emitter7strong);
                node(helper, center).redstoneRuntime().setMode(15);
            });
            sequence.thenIdle(2);
            sequence.thenExecute(() -> {
                assertSignals(helper, center, physical, 14, 14);
                assertSignals(helper, center, physical.getOpposite(), 14, 14);
            });

            // Phase C: native wire, neighbour on physical replaced with REDSTONE_BLOCK, cover installed on opposite.
            // Received side is the physical face; the receiving face has no cover, so 0/0 toward physical and
            // runtime outputSignal toward physical is 0; opposite (cover side) carries native 14/14.
            sequence.thenExecute(() -> {
                reset(helper, center, 27000);
                helper.setBlock(center.relative(physical), Blocks.REDSTONE_BLOCK);
                node(helper, center).attachments().install(
                    AttachmentDirections.attachmentSide(physical.getOpposite()),
                    emitter7strong);
            });
            sequence.thenIdle(2);
            sequence.thenExecute(() -> {
                CatalogTransportBlockEntity wrapper = node(helper, center);
                if (wrapper.redstoneRuntime().receivedSide() != physical.ordinal()) {
                    throw new GameTestAssertException(
                        "receivedSide mismatch for physical=" + physical
                            + " expected=" + physical.ordinal()
                            + " actual=" + wrapper.redstoneRuntime().receivedSide());
                }
                assertSignals(helper, center, physical, 0, 0);
                if (wrapper.redstoneRuntime().outputSignal(
                        CatalogTransportBlockEntity.loadedSignalView(helper.getLevel()), physical) != 0) {
                    throw new GameTestAssertException(
                        "outputSignal toward physical must be 0 for physical=" + physical);
                }
                assertSignals(helper, center, physical.getOpposite(), 14, 14);
            });
        }
        sequence.thenSucceed();
    }

    private static void reset(GameTestHelper helper, BlockPos center, int legacyId) {
        helper.setBlock(center, Blocks.AIR);
        for (Direction d : Direction.values()) {
            helper.setBlock(center.relative(d), Blocks.AIR);
        }
        String path = legacyId == 28066 ? "transport/electric_cable/28066" : "transport/redstone_wire/27000";
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:" + path));
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("missing registered block for " + path);
        }
        helper.setBlock(center, block.defaultBlockState());
        for (Direction d : Direction.values()) {
            helper.setBlock(center.relative(d), Blocks.STONE);
        }
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos center) {
        var be = helper.getBlockEntity(center);
        if (!(be instanceof CatalogTransportBlockEntity)) {
            throw new GameTestAssertException("expected CatalogTransportBlockEntity at " + center);
        }
        return (CatalogTransportBlockEntity) be;
    }

    private static void assertSignals(GameTestHelper helper, BlockPos center, Direction physical, int expectedWeak, int expectedStrong) {
        BlockPos abs = helper.absolutePos(center);
        ServerLevel level = helper.getLevel();
        SignalGetter view = CatalogTransportBlockEntity.loadedSignalView(level);
        BlockState actualstate = helper.getBlockState(center);
        Direction query = physical.getOpposite();
        int stateWeak = actualstate.getSignal(view, abs, query);
        int stateStrong = actualstate.getDirectSignal(view, abs, query);
        int wrapperWeak = view.getSignal(abs, query);
        int wrapperStrong = view.getDirectSignal(abs, query);
        if (stateWeak != expectedWeak || wrapperWeak != expectedWeak || stateStrong != expectedStrong || wrapperStrong != expectedStrong) {
            throw new GameTestAssertException(
                "signal mismatch physical=" + physical
                    + " expectedWeak=" + expectedWeak + " expectedStrong=" + expectedStrong
                    + " stateWeak=" + stateWeak + " stateStrong=" + stateStrong
                    + " wrapperWeak=" + wrapperWeak + " wrapperStrong=" + wrapperStrong);
        }
    }
}
