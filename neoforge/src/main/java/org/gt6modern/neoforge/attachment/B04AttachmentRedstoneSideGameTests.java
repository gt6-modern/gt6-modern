// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ItemInteractionResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;

/**
 * B04 issue #344: redstone output must appear only on the physical cover face.
 *
 * <p>Each physical face is exercised alone, in weak and strong modes. Consumers
 * are real redstone lamps read back through native {@code Level} neighbour queries
 * at the actual receiving position, so no test-side direction reversal can hide
 * a regression in the production reversal.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04AttachmentRedstoneSideGameTests {

    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int TIMEOUT_TICKS = 200;

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void ordinaryMachineWeak(GameTestHelper helper) {
        runScenario(helper, ordinaryMachineBlock(), false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void ordinaryMachineStrong(GameTestHelper helper) {
        runScenario(helper, ordinaryMachineBlock(), true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void brassPipeWeak(GameTestHelper helper) {
        runScenario(helper, Gt6Blocks.BRASS_ITEM_PIPE.get(), false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void brassPipeStrong(GameTestHelper helper) {
        runScenario(helper, Gt6Blocks.BRASS_ITEM_PIPE.get(), true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void bronzePipeWeak(GameTestHelper helper) {
        runScenario(helper, Gt6Blocks.BRONZE_FLUID_PIPE.get(), false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void bronzePipeStrong(GameTestHelper helper) {
        runScenario(helper, Gt6Blocks.BRONZE_FLUID_PIPE.get(), true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void catalogPipeWeak(GameTestHelper helper) {
        runScenario(helper, catalogItemPipeBlock(), false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void catalogPipeStrong(GameTestHelper helper) {
        runScenario(helper, catalogItemPipeBlock(), true);
    }

    private static Block ordinaryMachineBlock() {
        MachineCatalogEntry entry =
            MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        return Gt6Blocks.machineBlocks().get(
            ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
    }

    private static Block catalogItemPipeBlock() {
        Map<ResourceLocation, java.util.function.Supplier<Block>> blocks =
            Gt6Blocks.catalogTransportBlocks();
        return blocks.entrySet().stream()
            .sorted(Comparator.comparing(e -> e.getKey().toString()))
            .map(e -> e.getValue().get())
            .filter(block -> block instanceof CatalogTransportBlock catalog
                && catalog.definition().kind() == TransportKind.ITEM_PIPE)
            .findFirst()
            .orElseThrow();
    }

    private static void runScenario(GameTestHelper helper, Block hostBlock, boolean strong) {
        BlockPos hostPos = new BlockPos(3, 3, 3);
        helper.setBlock(hostPos, hostBlock);
        BlockEntity raw = helper.getBlockEntity(hostPos);
        helper.assertTrue(raw instanceof SideAttachmentHost, "host must be a SideAttachmentHost");
        SideAttachmentHost host = (SideAttachmentHost) raw;
        BlockPos absHost = helper.absolutePos(hostPos);

        Map<Direction, BlockPos> lamps = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            BlockPos p = hostPos.relative(side);
            lamps.put(side, p);
            helper.setBlock(p, Blocks.REDSTONE_LAMP);
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var sequence = helper.startSequence();
        sequence.thenIdle(2);
        sequence.thenExecute(() -> assertConsumers(helper, lamps, null, 0, false));

        for (Direction active : Direction.values()) {
            CompoundTag[] saved = new CompoundTag[1];
            int expected = active.ordinal() + 1;
            sequence.thenExecute(() -> install(helper, host, absHost, active, player, strong));
            sequence.thenIdle(2);
            sequence.thenExecute(() -> assertConsumers(helper, lamps, active, expected, strong));
            sequence.thenExecute(() -> {
                BlockEntity be = helper.getBlockEntity(hostPos);
                saved[0] = be.saveWithFullMetadata(helper.getLevel().registryAccess());
                host.attachments().remove(AttachmentSide.parse(active.getName()));
            });
            sequence.thenIdle(6);
            sequence.thenExecute(() -> assertConsumers(helper, lamps, null, 0, false));
            sequence.thenExecute(() -> {
                helper.assertTrue(saved[0] != null, "saved NBT must be present for " + active);
                BlockEntity be = helper.getBlockEntity(hostPos);
                be.loadWithComponents(saved[0], helper.getLevel().registryAccess());
                be.setChanged();
                helper.getLevel().updateNeighborsAt(absHost, be.getBlockState().getBlock());
            });
            sequence.thenIdle(2);
            sequence.thenExecute(() -> assertConsumers(helper, lamps, active, expected, strong));
            sequence.thenExecute(() ->
                host.attachments().remove(AttachmentSide.parse(active.getName())));
            sequence.thenIdle(6);
            sequence.thenExecute(() -> assertConsumers(helper, lamps, null, 0, false));
        }

        sequence.thenExecute(() -> {
            SideAttachment shutter = Gt6Attachments.SHUTTER.defaultAttachment();
            for (Direction side : Direction.values()) {
                host.attachments().install(AttachmentSide.parse(side.getName()), shutter);
            }
        });
        sequence.thenIdle(2);
        sequence.thenExecute(() -> assertConsumers(helper, lamps, null, 0, false));
        sequence.thenSucceed();
    }

    private static void install(
        GameTestHelper helper,
        SideAttachmentHost host,
        BlockPos absHost,
        Direction active,
        Player player,
        boolean strong
    ) {
        ItemStack stack = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        AttachmentSide expectedSide = AttachmentSide.parse(active.getName());
        helper.assertTrue(
            AttachmentDirections.attachmentSide(active) == expectedSide,
            "physical face " + active + " must map to attachment side " + active.getName());

        Vec3 hitVec = Vec3.atCenterOf(absHost).add(
            active.getStepX() * 0.5, active.getStepY() * 0.5, active.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, active, absHost, false);

        ItemInteractionResult result = SideAttachmentInteractions.useItemOn(
            stack, helper.getLevel(), absHost, player, hit);
        helper.assertTrue(result == ItemInteractionResult.SUCCESS,
            "useItemOn must succeed installing on " + active);
        helper.assertTrue(stack.isEmpty(), "emitter cover item must be consumed on " + active);

        SideAttachmentComponent component = host.attachments();
        for (Direction other : Direction.values()) {
            boolean present =
                component.attachment(AttachmentSide.parse(other.getName())).isPresent();
            helper.assertTrue(present == (other == active),
                "only side " + active + " may be installed; " + other + " present=" + present);
        }

        SideAttachment installed =
            component.attachment(expectedSide).orElseThrow();
        SideAttachment emitter = installed
            .withState(AttachmentFields.of("signal", Integer.toString(active.ordinal() + 1)))
            .withConfiguration(AttachmentFields.of("strong", strong ? "1" : "0"));
        component.remove(expectedSide);
        component.install(expectedSide, emitter);
    }

    private static void assertConsumers(
        GameTestHelper helper,
        Map<Direction, BlockPos> lamps,
        Direction active,
        int signal,
        boolean strong
    ) {
        for (Direction side : Direction.values()) {
            BlockPos lampPos = lamps.get(side);
            BlockPos absLamp = helper.absolutePos(lampPos);
            BlockState state = helper.getBlockState(lampPos);
            int expectedSignal = side == active ? signal : 0;
            int expectedDirect = strong ? expectedSignal : 0;

            helper.assertTrue(
                helper.getLevel().getBestNeighborSignal(absLamp) == expectedSignal,
                "getBestNeighborSignal at " + side + " must equal " + expectedSignal);
            helper.assertTrue(
                helper.getLevel().getDirectSignalTo(absLamp) == expectedDirect,
                "getDirectSignalTo at " + side + " must equal " + expectedDirect);
            helper.assertTrue(
                state.getValue(RedstoneLampBlock.LIT) == (expectedSignal > 0),
                "lamp LIT at " + side + " must equal " + (expectedSignal > 0));
        }
    }
}
