// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.machine.BasicProcessingInventory;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * PR #331 review follow-up (b): the machine-cover behaviours that need a real level.
 *
 * <p>Own game test namespace on purpose: {@code
 * -Dneoforge.enabledGameTestNamespaces=gt6modern_e02covers} runs only this class, so the shared
 * {@code gt6modern} namespace (and its pre-existing red tests) stays untouched.</p>
 *
 * <p>Every test names the production change whose absence turns it red; the recorded mutations live
 * in the slice report.</p>
 */
@GameTestHolder("gt6modern_e02covers")
@PrefixGameTestTemplate(false)
public final class MachineCoverGameTests {
    private static final String TEMPLATE = "e02covers.platform";
    private static final ResourceLocation CRUSHER =
        ResourceLocation.parse("gt6modern:machine/basic_processing/20021");
    private static final BlockPos REL = new BlockPos(2, 2, 2);
    private static final ItemStack PAYLOAD = new ItemStack(Items.GOLD_INGOT);
    /** Gametests write no report file; this marker is the positive execution evidence. */
    private static final org.slf4j.Logger LOGGER =
        com.mojang.logging.LogUtils.getLogger();

    private static BlockPos placeMachine(GameTestHelper helper) {
        helper.setBlock(REL, Gt6Blocks.machineBlocks().get(CRUSHER).get());
        BlockPos absolute = helper.absolutePos(REL);
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) instanceof MachineBlockEntity,
            "the placed machine must own a MachineBlockEntity");
        return absolute;
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos absolute) {
        return (MachineBlockEntity) helper.getLevel().getBlockEntity(absolute);
    }

    private static Player playerWith(GameTestHelper helper, ItemStack held) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    /**
     * Dispatches the click through the block-state {@code useItemOn} entry, which is the method the
     * server player game mode calls for a real right click; the hit targets the given face.
     */
    private static void clickFace(
        GameTestHelper helper, BlockPos relative, Direction face, Player player
    ) {
        Level level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
        level.getBlockState(absolute).useItemOn(
            player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
    }

    /** The empty-hand branch the game mode falls back to when {@code useItemOn} does not consume. */
    private static void clickFaceEmptyHand(
        GameTestHelper helper, BlockPos relative, Direction face, Player player
    ) {
        Level level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
        level.getBlockState(absolute).useWithoutItem(level, player, hit);
    }

    private static void seedOutput(MachineBlockEntity machine) {
        machine.basicProcessing().inventory().setStackInSlot(
            BasicProcessingInventory.OUTPUT_START, PAYLOAD.copy());
    }

    /**
     * Finding 1: a player click on a machine reaches the shared attachment interaction.
     *
     * <p>All three player branches are asserted: install (item click on an empty face), configure
     * (item click on an installed filter) and remove (empty-hand shift click, which returns the
     * cover item), so the whole install/configure/remove loop runs through the machine block.</p>
     */
    @GameTest(template = TEMPLATE)
    public void playerInstallsConfiguresAndRemovesACoverThroughTheBlockInteraction(
        GameTestHelper helper
    ) {
        BlockPos absolute = placeMachine(helper);
        MachineBlockEntity machine = machine(helper, absolute);
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.NORTH).isEmpty(),
            "the machine starts without a cover");

        clickFace(helper, REL, Direction.NORTH,
            playerWith(helper, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())));
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.NORTH).isPresent(),
            "the player click must install the cover on the machine");

        clickFace(helper, REL, Direction.NORTH,
            playerWith(helper, new ItemStack(Items.IRON_ORE)));
        var configured = machine.attachments().attachment(AttachmentSide.NORTH).orElseThrow();
        helper.assertTrue(
            Gt6Attachments.ITEM_FILTER.filterId(configured)
                .equals(java.util.Optional.of(new NamespacedId("minecraft", "iron_ore"))),
            "the second click must configure the installed filter: " + configured.configuration());

        Player remover = playerWith(helper, ItemStack.EMPTY);
        remover.setShiftKeyDown(true);
        clickFaceEmptyHand(helper, REL, Direction.NORTH, remover);
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.NORTH).isEmpty(),
            "an empty-hand shift click must remove the installed cover");
        helper.assertTrue(
            remover.getInventory().contains(new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())),
            "the removed cover must be returned to the player");
        helper.succeed();
    }

    /**
     * Finding 3 (server half): the live server payload carries the cover visuals.
     *
     * <p>Real rendering happens on the client and cannot be asserted from this server-side
     * environment, so the renderer registration stays a code path only (stated in the report).</p>
     */
    @GameTest(template = TEMPLATE)
    public void serverUpdateTagCarriesTheCoverVisuals(GameTestHelper helper) {
        BlockPos absolute = placeMachine(helper);
        MachineBlockEntity machine = machine(helper, absolute);
        clickFace(helper, REL, Direction.NORTH,
            playerWith(helper, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())));

        CompoundTag tag = machine.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(tag.contains("gt6modern_attachment_visuals", Tag.TAG_COMPOUND),
            "the server update tag must carry the cover visuals");
        helper.assertTrue(machine.getUpdatePacket() != null,
            "the server must publish the block entity data packet that carries the tag");
        helper.succeed();
    }

    /**
     * Finding 4: the neighbour signal reaches the cover policy through the shared host-refresh
     * channel.
     *
     * <p>A cover controller drives the host's stopped flag (INPUT_ON: an unpowered control face
     * means stopped) and the shutter on another face follows it, so the two assertions observe the
     * flip in both directions. LIMITATION: this is the single-block equivalent; the formed
     * multiblock controller path is NOT covered (see the report).</p>
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public void controllerSignalFlipsTheShutterPolicyOnTheEnergyRoute(GameTestHelper helper) {
        BlockPos absolute = placeMachine(helper);
        MachineBlockEntity machine = machine(helper, absolute);
        clickFace(helper, REL, Direction.NORTH,
            playerWith(helper, new ItemStack(Gt6Items.SHUTTER_COVER.get())));
        clickFace(helper, REL, Direction.UP,
            playerWith(helper, new ItemStack(Gt6Items.COVER_CONTROLLER.get())));
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.NORTH).isPresent()
                && machine.attachments().attachment(AttachmentSide.UP).isPresent(),
            "the shutter and the controller must both be installed");

        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.assertTrue(
                machine.nativeEnergyHandler(Direction.NORTH) == null,
                "an unpowered INPUT_ON controller must stop the host, which makes the shutter "
                    + "block the energy route"))
            .thenExecute(() -> helper.setBlock(REL.relative(Direction.UP), Blocks.REDSTONE_BLOCK))
            .thenIdle(5)
            .thenExecute(() -> helper.assertTrue(
                machine.nativeEnergyHandler(Direction.NORTH) != null,
                "a powered INPUT_ON controller must run the host, which makes the shutter "
                    + "release the energy route"))
            .thenSucceed();
    }

    /**
     * Finding 5: installing a cover must drop the cached automation capability, otherwise
     * automation keeps the raw handler it resolved before the cover existed.
     */
    @GameTest(template = TEMPLATE)
    public void installingACoverInvalidatesTheCachedAutomationHandler(GameTestHelper helper) {
        BlockPos absolute = placeMachine(helper);
        MachineBlockEntity machine = machine(helper, absolute);

        BlockCapabilityCache<IItemHandler, Direction> cache = BlockCapabilityCache.create(
            Capabilities.ItemHandler.BLOCK, (ServerLevel) helper.getLevel(), absolute,
            Direction.DOWN);
        seedOutput(machine);
        IItemHandler before = cache.getCapability();
        helper.assertTrue(before != null, "the uncovered machine must expose an item handler");
        helper.assertTrue(before.extractItem(0, 1, false).getCount() == 1,
            "baseline: the automation handler hands the seeded stack out");

        seedOutput(machine);
        clickFace(helper, REL, Direction.DOWN,
            playerWith(helper, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())));
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.DOWN).isPresent(),
            "the cover must be installed on the cached face");

        IItemHandler after = cache.getCapability();
        helper.assertTrue(after == null || after.extractItem(0, 1, false).isEmpty(),
            "the cached handler must be dropped once the cover gates the face");
        helper.succeed();
    }

    /**
     * Finding 8: an emitter cover must drive redstone and notify its neighbour.
     *
     * <p>The lamp is placed before the cover exists, so its lighting can only come from the cover
     * change notifying its neighbours. The emitter's signal is set through the cover's own
     * interaction (test-side driven: the face-cell click a player would use is covered by finding
     * 1).</p>
     *
     * <p>Geometry note: the consumer queries {@code getSignal(emitterPos, face)} and the shared
     * {@code SideAttachmentInteractions.weakSignal} mapping used by the transport hosts looks up the
     * cover on exactly that face, so the consumer that observes a cover on face F sits on
     * {@code F.getOpposite()}. This slice mirrors that shared mapping for machines; whether the
     * legacy geometry (a cover emitting through its own face) differs is deliberately NOT decided
     * here, because changing it would change the shared transport semantics.</p>
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public void emitterCoverSignalsAndNotifiesItsNeighbour(GameTestHelper helper) {
        BlockPos absolute = placeMachine(helper);
        MachineBlockEntity machine = machine(helper, absolute);
        BlockPos lampRelative = REL.relative(Direction.SOUTH);
        helper.setBlock(lampRelative, Blocks.REDSTONE_LAMP);
        BlockPos lamp = helper.absolutePos(lampRelative);
        helper.assertTrue(
            !helper.getLevel().getBlockState(lamp).getValue(BlockStateProperties.LIT),
            "the lamp starts unlit");

        clickFace(helper, REL, Direction.NORTH,
            playerWith(helper, new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get())));
        helper.assertTrue(machine.attachments().attachment(AttachmentSide.NORTH).isPresent(),
            "the emitter must be installed before the signal is set");

        machine.attachments().interact(
            AttachmentSide.NORTH,
            AttachmentInteraction.use(12, 2, false)
        );
        helper.assertTrue(
            Gt6Attachments.REDSTONE_EMITTER.weakSignal(
                machine.attachments().attachment(AttachmentSide.NORTH).orElseThrow()) == 1,
            "the emitter must be configured to a non-zero signal");
        helper.assertTrue(helper.getLevel().getSignal(absolute, Direction.NORTH) == 1,
            "the machine must expose the emitter's weak signal through the shared cover mapping");
        LOGGER.info("MACHINE-COVER-EMITTER-SIGNAL-OK machine={} signal={}",
            absolute, helper.getLevel().getSignal(absolute, Direction.NORTH));

        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> helper.assertTrue(
                helper.getLevel().getBlockState(lamp).getValue(BlockStateProperties.LIT),
                "the emitter cover must notify the neighbouring consumer"))
            .thenSucceed();
    }
}
