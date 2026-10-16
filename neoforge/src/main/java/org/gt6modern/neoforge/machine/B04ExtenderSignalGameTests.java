// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04ExtenderSignalGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_extender_signals")
    public void allSixExtenderFrontsCacheBothWeakDirectionsAndAnalog(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        List<BlockPos> owned = new ArrayList<>();
        try {
            var host = place(level, pos, 30255, owned);
            for (Direction front : Direction.values()) {
                host.extender().setFront(front);
                BlockPos input = pos.relative(front);
                set(level, input, Blocks.REDSTONE_BLOCK.defaultBlockState(), owned);
                host.extender().tickSignals();
                for (Direction physical : Direction.values()) {
                    equal(physical == front ? 0 : 15,
                        host.getBlockState().getSignal(level, pos, physical.getOpposite()), "extender weak " + front + "/" + physical);
                    equal(0, host.getBlockState().getDirectSignal(level, pos, physical.getOpposite()), "ordinary strong");
                    equal(15, host.extender().comparatorOn(physical), "redstone fallback comparator");
                }
                level.setBlockAndUpdate(input, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 6));
                // Extender is sampled on tick; the old value survives this same-tick source change.
                equal(15, host.extender().comparatorOn(front), "extender must not sample during read");
                host.extender().tickSignals();
                equal(6, host.extender().comparatorOn(front), "analog overrides redstone fallback");
                level.removeBlock(input, false);
                BlockPos other = pos.relative(front.getOpposite());
                set(level, other, Blocks.REDSTONE_BLOCK.defaultBlockState(), owned);
                host.extender().tickSignals();
                equal(15, host.getBlockState().getSignal(level, pos, front.getOpposite()), "front emits other-five maximum");
                equal(0, host.getBlockState().getSignal(level, pos, front), "opposite emits empty front");
                level.removeBlock(other, false);
                host.extender().tickSignals();
            }
        } finally { cleanup(level, owned); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_extender_signals")
    public void bridgeSixPhysicalFacesHaveDistinctWeakAndAnalogMappings(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        List<BlockPos> owned = new ArrayList<>();
        try {
            var host = place(level, pos, 30755, owned);
            for (Direction face : Direction.values()) {
                set(level, pos.relative(face), Blocks.REDSTONE_BLOCK.defaultBlockState(), owned);
                set(level, pos.relative(face.getOpposite()),
                    Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 4), owned);
                equal(15, host.getBlockState().getSignal(level, pos, face.getOpposite()), "weak samples physical same side " + face);
                equal(0, host.getBlockState().getSignal(level, pos, face), "weak opposite side is not the source");
                equal(4, host.extender().comparatorOn(face), "analog samples physical opposite " + face);
                equal(15, host.extender().comparatorOn(face.getOpposite()), "analog no-override redstone fallback");
                level.setBlockAndUpdate(pos.relative(face.getOpposite()),
                    Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 7));
                equal(7, host.extender().comparatorOn(face), "bridge is query-time without tick");
                equal(0, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()), "bridge base strong zero");
                level.removeBlock(pos.relative(face), false);
                level.removeBlock(pos.relative(face.getOpposite()), false);
            }
            equal(0, host.getBlockState().getAnalogOutputSignal(level, pos), "unsided bridge cannot choose a face");
        } finally { cleanup(level, owned); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_extender_signals")
    public void sixSidedZeroCoversOverrideNativeWeakAndPreserveOrdinaryStrongZero(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        List<BlockPos> owned = new ArrayList<>();
        try {
            var host = place(level, pos, 30755, owned);
            for (Direction face : Direction.values()) {
                set(level, pos.relative(face), Blocks.REDSTONE_BLOCK.defaultBlockState(), owned);
                AttachmentSide side = AttachmentDirections.attachmentSide(face);
                host.attachments().install(side, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
                equal(0, host.getBlockState().getSignal(level, pos, face.getOpposite()), "zero emitter overrides native15");
                host.attachments().remove(side);
                equal(15, host.getBlockState().getSignal(level, pos, face.getOpposite()), "removal restores native15");
                host.attachments().install(side, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                    .withConfiguration(AttachmentFields.of("strong", "1"))
                    .withState(AttachmentFields.of("signal", "9")));
                equal(9, host.getBlockState().getSignal(level, pos, face.getOpposite()), "emitter replaces rather than maxes");
                equal(9, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()), "explicit strong emitter");
                host.attachments().remove(side);
                equal(0, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()), "strong removed");
                var progress = Gt6Attachments.REGISTRY.require(
                    org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_scale_progress")).defaultAttachment();
                host.attachments().install(side, progress);
                equal(0, host.getBlockState().getSignal(level, pos, face.getOpposite()), "zero progress-scale overrides native15");
                host.attachments().remove(side);
                host.attachments().install(side, progress.withState(progress.state().with("signal", "5").with("mode", "1")));
                equal(0, host.getBlockState().getSignal(level, pos, face.getOpposite()),
                    "missing progress provider must not replay persisted signal5");
                equal(0, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()),
                    "missing progress provider must not replay persisted strong signal5");
                // Bridge progress uses the opposite physical face. Keep the redstone block
                // on face so native weak power remains15 while a real inventory supplies5.
                int massId = MachineCatalog.loadDefault().entries().stream()
                    .filter(entry -> entry.legacyClass().equals("MultiTileEntityMassStorageStandard"))
                    .findFirst().orElseThrow().legacyId();
                var mass = place(level, pos.relative(face.getOpposite()), massId, owned);
                equal(0, host.getBlockState().getSignal(level, pos, face.getOpposite()),
                    "empty real progress provider overrides native15 with zero");
                int count = Math.toIntExact(mass.massStorage().capacity() / 3);
                if (!mass.massStorage().insert(new ItemStack(Items.STONE, count), false).isEmpty()) {
                    throw new GameTestAssertException("real progress fixture rejected one-third capacity");
                }
                equal(count, mass.massStorage().wholeCount(), "real progress provider count");
                // Seal to prevent loose-content drops during fixture removal.
                mass.massStorage().setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);
                equal(15, host.extender().weakSignal(face.getOpposite()), "native bridge remains powered15");
                equal(5, host.getBlockState().getSignal(level, pos, face.getOpposite()), "progress-scale replaces native15");
                equal(5, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()), "progress-scale explicit strong mode");
                level.removeBlock(pos.relative(face.getOpposite()), false);
                equal(0, host.getBlockState().getSignal(level, pos, face.getOpposite()),
                    "removed progress provider must not replay signal5");
                equal(0, host.getBlockState().getDirectSignal(level, pos, face.getOpposite()),
                    "removed progress provider must not replay strong signal5");
                host.attachments().remove(side);
                equal(15, host.getBlockState().getSignal(level, pos, face.getOpposite()), "progress-scale removal restores native");
                level.removeBlock(pos.relative(face), false);
            }
        } finally { cleanup(level, owned); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_extender_signals")
    public void realVanillaComparatorsConsumeFourDirectionsDirectAndThroughSolid(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 3, 4));
        List<BlockPos> owned = new ArrayList<>();
        try {
            var host = place(level, pos, 30755, owned);
            for (Direction face : Direction.Plane.HORIZONTAL) {
                set(level, pos.relative(face.getOpposite()), Blocks.COMPOSTER.defaultBlockState()
                    .setValue(ComposterBlock.LEVEL, 5), owned);
                for (int distance : new int[] {1, 2}) {
                    BlockPos consumer = pos.relative(face, distance);
                    if (distance == 2) set(level, pos.relative(face), Blocks.STONE.defaultBlockState(), owned);
                    set(level, consumer.below(), Blocks.STONE.defaultBlockState(), owned);
                    set(level, consumer, Blocks.COMPARATOR.defaultBlockState()
                        .setValue(ComparatorBlock.FACING, face.getOpposite()), owned);
                    // Invoke the real block tick. This executes vanilla getInputSignal and both
                    // intercepted call sites, not the relay helper or a fake comparator oracle.
                    level.getBlockState(consumer).tick(level, consumer, level.random);
                    equal(5, ((ComparatorBlockEntity) level.getBlockEntity(consumer)).getOutputSignal(),
                        "real comparator " + face + " distance=" + distance);
                    level.removeBlock(consumer, false);
                    level.removeBlock(consumer.below(), false);
                    if (distance == 2) level.removeBlock(pos.relative(face), false);
                }
                level.removeBlock(pos.relative(face.getOpposite()), false);
            }
            // The redirect must leave unrelated vanilla analog producers unchanged.
            set(level, pos, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 8), owned);
            for (int distance : new int[] {1, 2}) {
                BlockPos consumer = pos.west(distance);
                if (distance == 2) set(level, pos.west(), Blocks.STONE.defaultBlockState(), owned);
                set(level, consumer.below(), Blocks.STONE.defaultBlockState(), owned);
                set(level, consumer, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST), owned);
                level.getBlockState(consumer).tick(level, consumer, level.random);
                equal(8, ((ComparatorBlockEntity) level.getBlockEntity(consumer)).getOutputSignal(), "unrelated vanilla producer");
                level.removeBlock(consumer, false); level.removeBlock(consumer.below(), false);
                if (distance == 2) level.removeBlock(pos.west(), false);
            }
        } finally { cleanup(level, owned); }
        helper.succeed();
    }

    static MachineBlockEntity place(ServerLevel level, BlockPos pos, int id, List<BlockPos> owned) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(id).get(0);
        Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.fromNamespaceAndPath(
            entry.id().namespace(), entry.id().path())).get();
        set(level, pos, block.defaultBlockState(), owned);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) return machine;
        throw new GameTestAssertException("Expected real machine " + id);
    }

    static void set(ServerLevel level, BlockPos pos, BlockState state, List<BlockPos> owned) {
        if (!owned.contains(pos)) {
            if (!level.getBlockState(pos).isAir()) throw new GameTestAssertException("Fixture collision: " + pos);
            owned.add(pos.immutable());
        }
        level.setBlockAndUpdate(pos, state);
    }

    static void cleanup(ServerLevel level, List<BlockPos> owned) {
        for (int i = owned.size() - 1; i >= 0; i--) level.removeBlock(owned.get(i), false);
    }

    static void equal(int expected, int actual, String message) {
        if (expected != actual) throw new GameTestAssertException(message + ": expected " + expected + ", got " + actual);
    }
}
