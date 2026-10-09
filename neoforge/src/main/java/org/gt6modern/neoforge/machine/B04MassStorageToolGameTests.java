// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.util.TriState;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassStorageToolGameTests {
    private static final long NOMINAL = 10000L;
    private static final BlockPos REL = new BlockPos(3, 2, 3);

    private B04MassStorageToolGameTests() { }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void modeToggles(GameTestHelper helper) {
        record Case(String tool, int mask) { }
        Case[] cases = {
            new Case("wirecutter", MassStorageState.MODE_OVERFLOW),
            new Case("screwdriver", MassStorageState.MODE_RESET_FILTER),
            new Case("monkey_wrench", MassStorageState.MODE_AUTO_OUTPUT),
        };
        try {
        for (boolean sneak : new boolean[] { false, true }) {
            for (Case c : cases) {
                Host host = host(helper, c.tool());
                if (sneak) {
                    host.player().setShiftKeyDown(true);
                }
                ItemStack before = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
                require((host.machine().massStorage().mode() & c.mask()) == 0, c.tool() + " starts clear");
                click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));
                require((host.machine().massStorage().mode() & c.mask()) != 0, c.tool() + " must set " + c.mask());
                assertWear(helper, host.player().getItemInHand(InteractionHand.MAIN_HAND), before, 100L);
                require(host.machine().massStorage().wholeCount() == 5, c.tool() + " whole unchanged");
                require(host.machine().massStorage().partialUnits() == 0L, c.tool() + " partial unchanged");
                require(host.machine().massStorage().filterStack().is(Items.STONE), c.tool() + " filter unchanged");
                require(host.machine().massStorage().filterStack().getCount() == 1, c.tool() + " filter count");
            }
        }

        Host off = host(helper, "screwdriver");
        int modeBefore = off.machine().massStorage().mode();
        ItemStack offStack = tool("screwdriver");
        off.player().setItemInHand(InteractionHand.OFF_HAND, offStack);
        off.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ItemStack offBefore = offStack.copy();
        click(off, InteractionHand.OFF_HAND, Direction.NORTH, northCenter(off));
        assertWear(helper, offStack, offBefore, 100L);
        require(off.player().getItemInHand(InteractionHand.MAIN_HAND).is(Items.STICK),
            "main-hand stick untouched");
        require(off.machine().massStorage().mode() == (modeBefore ^ MassStorageState.MODE_RESET_FILTER),
            "offhand toggles exactly once");
        } finally {
            cleanup(helper);
        }
        helper.succeed();
    }

    // ---- helpers below: reused by future appended tests ----

    public record Host(GameTestHelper helper, ServerPlayer player, BlockPos abs, MachineBlockEntity machine) { }

    public static Host host(GameTestHelper helper, String suffix) {
        cleanup(helper);
        var block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/storage_item/6996")).get();
        helper.setBlock(REL, block.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        BlockPos abs = helper.absolutePos(REL);
        ServerPlayer player = new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "mass-tools-test"));
        player.setGameMode(GameType.SURVIVAL);
        require(!player.isCreative(), "survival fixture must not be creative");
        player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 2.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool(suffix));
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(REL)) instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("expected MachineBlockEntity fixture");
        }
        machine.massStorage().insert(new ItemStack(Items.STONE, 5), false);
        return new Host(helper, player, abs, machine);
    }

    public static ItemStack tool(String suffix) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix));
        ItemStack stack = new ItemStack(item, 1);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), NOMINAL, 0L, 0L, 0L, 0L, "default"));
        return stack;
    }

    public static InteractionResult click(Host host, InteractionHand hand, Direction face, Vec3 world) {
        ServerPlayer player = host.player();
        BlockHitResult hit = new BlockHitResult(world, face, host.abs(), false);
        return player.gameMode.useItemOn(player, player.level(), player.getItemInHand(hand), hand, hit);
    }

    public static Vec3 northCenter(Host host) {
        BlockPos abs = host.abs();
        return new Vec3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ());
    }

    public static void cleanup(GameTestHelper helper) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(REL)) instanceof MachineBlockEntity machine) {
            CatalogMassStorageRuntime mass = machine.massStorage();
            mass.setMode(0);
            mass.extract(5, false);
        }
        helper.setBlock(REL, Blocks.AIR);
    }

    public static void assertWear(GameTestHelper helper, ItemStack after, ItemStack beforeStack, long delta) {
        ToolItemState beforeState = ToolItemStateAdapter.read(beforeStack).orElseThrow();
        ItemStack expected = beforeStack.copy();
        ToolItemStateAdapter.write(expected, beforeState.use(delta, true).orElseThrow());
        require(ItemStack.isSameItemSameComponents(expected, after), "wear mismatch (expected delta " + delta + ")");
        require(expected.getCount() == after.getCount(), "wear changed held count");
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void knifeScissorsAndMagnifier(GameTestHelper helper) {
        try {
            Host knife = host(helper, "knife");
            knife.machine().massStorage().setMode(MassStorageState.MODE_SEALED | MassStorageState.MODE_OVERFLOW);
            ItemStack knifeBefore = knife.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(knife, InteractionHand.MAIN_HAND, Direction.EAST, eastCenter(knife));
            assertWear(helper, knife.player().getItemInHand(InteractionHand.MAIN_HAND), knifeBefore, 10L);
            require((knife.machine().massStorage().mode() & MassStorageState.MODE_SEALED) == 0, "knife clears sealed");
            require((knife.machine().massStorage().mode() & MassStorageState.MODE_OVERFLOW) != 0, "knife keeps overflow");
            require(knife.machine().massStorage().wholeCount() == 5, "knife whole unchanged");
            require(knife.machine().massStorage().partialUnits() == 0L, "knife partial unchanged");
            require(knife.machine().massStorage().filterStack().is(Items.STONE), "knife filter unchanged");

            Host scissors = host(helper, "scissors");
            scissors.machine().massStorage().setMode(MassStorageState.MODE_SEALED | MassStorageState.MODE_OVERFLOW);
            ItemStack scissorsBefore = scissors.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(scissors, InteractionHand.MAIN_HAND, Direction.EAST, eastCenter(scissors));
            assertWear(helper, scissors.player().getItemInHand(InteractionHand.MAIN_HAND), scissorsBefore, 10L);
            require((scissors.machine().massStorage().mode() & MassStorageState.MODE_SEALED) == 0, "scissors clears sealed");
            require((scissors.machine().massStorage().mode() & MassStorageState.MODE_OVERFLOW) != 0, "scissors keeps overflow");
            require(scissors.machine().massStorage().wholeCount() == 5, "scissors whole unchanged");
            require(scissors.machine().massStorage().partialUnits() == 0L, "scissors partial unchanged");
            require(scissors.machine().massStorage().filterStack().is(Items.STONE), "scissors filter unchanged");

            Host repeat = host(helper, "knife");
            int repeatMode = repeat.machine().massStorage().mode() & ~MassStorageState.MODE_SEALED;
            repeat.machine().massStorage().setMode(repeatMode);
            ItemStack repeatBefore = repeat.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(repeat, InteractionHand.MAIN_HAND, Direction.EAST, eastCenter(repeat));
            require(repeat.machine().massStorage().mode() == repeatMode, "no mode change when unsealed");
            require(ItemStack.isSameItemSameComponents(repeat.player().getItemInHand(InteractionHand.MAIN_HAND), repeatBefore), "no wear when unsealed");
            require(repeat.machine().massStorage().wholeCount() == 5, "unsealed whole unchanged");
            require(repeat.machine().massStorage().partialUnits() == 0L, "unsealed partial unchanged");

            Host mag = host(helper, "magnifying_glass");
            mag.machine().massStorage().setMode(MassStorageState.MODE_OVERFLOW | MassStorageState.MODE_RESET_FILTER);
            int magMode = mag.machine().massStorage().mode();
            ItemStack magBefore = mag.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(mag, InteractionHand.MAIN_HAND, Direction.EAST, eastCenter(mag));
            assertWear(helper, mag.player().getItemInHand(InteractionHand.MAIN_HAND), magBefore, 1L);
            require(mag.machine().massStorage().mode() == magMode, "magnifier retains mode");
            require(mag.machine().massStorage().wholeCount() == 5, "magnifier whole unchanged");
            require(mag.machine().massStorage().partialUnits() == 0L, "magnifier partial unchanged");
            require(mag.machine().massStorage().filterStack().is(Items.STONE), "magnifier filter unchanged");
        } finally {
            cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void wrenchFacingAndCreative(GameTestHelper helper) {
        try {
            Host creativeMag = host(helper, "magnifying_glass");
            creativeMag.player().setGameMode(GameType.CREATIVE);
            ItemStack creativeMagBefore = creativeMag.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(creativeMag, InteractionHand.MAIN_HAND, Direction.EAST, eastCenter(creativeMag));
            require(ItemStack.isSameItemSameComponents(creativeMagBefore, creativeMag.player().getItemInHand(InteractionHand.MAIN_HAND)), "creative magnifier no wear");
            require(creativeMagBefore.getCount() == creativeMag.player().getItemInHand(InteractionHand.MAIN_HAND).getCount(), "creative magnifier count unchanged");
            require(creativeMag.machine().massStorage().wholeCount() == 5, "creative magnifier whole unchanged");
            require(creativeMag.machine().massStorage().filterStack().is(Items.STONE), "creative magnifier filter unchanged");

            Host creativeScrew = host(helper, "screwdriver");
            creativeScrew.player().setGameMode(GameType.CREATIVE);
            int modeBefore = creativeScrew.machine().massStorage().mode();
            ItemStack creativeScrewBefore = creativeScrew.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(creativeScrew, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(creativeScrew));
            require((creativeScrew.machine().massStorage().mode() & MassStorageState.MODE_RESET_FILTER) == ((modeBefore & MassStorageState.MODE_RESET_FILTER) ^ MassStorageState.MODE_RESET_FILTER), "creative screwdriver toggles");
            require(ItemStack.isSameItemSameComponents(creativeScrewBefore, creativeScrew.player().getItemInHand(InteractionHand.MAIN_HAND)), "creative screwdriver no wear");
            require(creativeScrewBefore.getCount() == creativeScrew.player().getItemInHand(InteractionHand.MAIN_HAND).getCount(), "creative screwdriver count unchanged");
            require(creativeScrew.machine().massStorage().wholeCount() == 5, "creative screwdriver whole unchanged");
            require(creativeScrew.machine().massStorage().filterStack().is(Items.STONE), "creative screwdriver filter unchanged");

            Host wrench = host(helper, "wrench");
            require(wrench.helper().getLevel().getBlockState(wrench.abs()).getValue(HorizontalDirectionalBlock.FACING) == Direction.NORTH, "wrench starts NORTH");
            ItemStack wrenchBefore = wrench.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(wrench, InteractionHand.MAIN_HAND, Direction.UP, new Vec3(wrench.abs().getX() + 0.9, wrench.abs().getY() + 1.0, wrench.abs().getZ() + 0.5));
            assertWear(helper, wrench.player().getItemInHand(InteractionHand.MAIN_HAND), wrenchBefore, 100L);
            require(wrench.helper().getLevel().getBlockState(wrench.abs()).getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "UP edge sets EAST");
            require(wrench.machine().massStorage().wholeCount() == 5, "wrench whole unchanged");
            require(wrench.machine().massStorage().partialUnits() == 0L, "wrench partial unchanged");
            require(wrench.machine().massStorage().filterStack().is(Items.STONE), "wrench filter unchanged");

            ItemStack secondBefore = wrench.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(wrench, InteractionHand.MAIN_HAND, Direction.UP, new Vec3(wrench.abs().getX() + 0.9, wrench.abs().getY() + 1.0, wrench.abs().getZ() + 0.5));
            assertWear(helper, wrench.player().getItemInHand(InteractionHand.MAIN_HAND), secondBefore, 100L);
            require(wrench.helper().getLevel().getBlockState(wrench.abs()).getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "repeat still EAST");

            ItemStack thirdBefore = wrench.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            click(wrench, InteractionHand.MAIN_HAND, Direction.UP, new Vec3(wrench.abs().getX() + 0.5, wrench.abs().getY() + 1.0, wrench.abs().getZ() + 0.5));
            require(ItemStack.isSameItemSameComponents(thirdBefore, wrench.player().getItemInHand(InteractionHand.MAIN_HAND)), "UP center no wear");
            require(wrench.helper().getLevel().getBlockState(wrench.abs()).getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST, "UP center leaves EAST");
            require(wrench.machine().massStorage().wholeCount() == 5, "wrench final whole unchanged");
            require(wrench.machine().massStorage().filterStack().is(Items.STONE), "wrench final filter unchanged");
        } finally {
            cleanup(helper);
        }
        helper.succeed();
    }

    public static Vec3 eastCenter(Host host) {
        BlockPos abs = host.abs();
        return new Vec3(abs.getX() + 1.0, abs.getY() + 0.5, abs.getZ() + 0.5);
    }

@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void eventRoutingRespectsDenials(GameTestHelper helper) {
        try {
            // --- direct route tests (no real click): event alone must not mutate state/wear ---
            Host host = host(helper, "screwdriver");
            host.player().setShiftKeyDown(true);
            int modeBeforeDirect = host.machine().massStorage().mode();
            ItemStack heldBeforeDirect = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            BlockPos targetAbs = host.abs();
            BlockHitResult directHit = new BlockHitResult(northCenter(host), Direction.NORTH, targetAbs, false);
            PlayerInteractEvent.RightClickBlock valid = new PlayerInteractEvent.RightClickBlock(
                host.player(), InteractionHand.MAIN_HAND, targetAbs, directHit);
            MassStorageToolRoutingEvents.onRightClickBlock(valid);
            require(valid.getUseBlock() == TriState.TRUE, "sneaking valid tool route sets TRUE");
            require(host.machine().massStorage().mode() == modeBeforeDirect, "direct route no mode mutation");
            require(ItemStack.isSameItemSameComponents(heldBeforeDirect, host.player().getItemInHand(InteractionHand.MAIN_HAND)), "direct route no wear");
            assertWear(helper, host.player().getItemInHand(InteractionHand.MAIN_HAND), heldBeforeDirect, 0L);

            Host nonSneakHost = host(helper, "screwdriver");
            nonSneakHost.player().setShiftKeyDown(false);
            BlockPos nonSneakAbs = nonSneakHost.abs();
            PlayerInteractEvent.RightClickBlock nonSneak = new PlayerInteractEvent.RightClickBlock(
                nonSneakHost.player(), InteractionHand.MAIN_HAND, nonSneakAbs,
                new BlockHitResult(northCenter(nonSneakHost), Direction.NORTH, nonSneakAbs, false));
            MassStorageToolRoutingEvents.onRightClickBlock(nonSneak);
            require(nonSneak.getUseBlock() == TriState.DEFAULT, "non-sneak route remains DEFAULT");

            Host stickHost = host(helper, "screwdriver");
            stickHost.player().setShiftKeyDown(true);
            stickHost.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            BlockPos stickAbs = stickHost.abs();
            PlayerInteractEvent.RightClickBlock stick = new PlayerInteractEvent.RightClickBlock(
                stickHost.player(), InteractionHand.MAIN_HAND, stickAbs,
                new BlockHitResult(northCenter(stickHost), Direction.NORTH, stickAbs, false));
            MassStorageToolRoutingEvents.onRightClickBlock(stick);
            require(stick.getUseBlock() == TriState.DEFAULT, "non-tool route remains DEFAULT");

            Host airHost = host(helper, "screwdriver");
            airHost.player().setShiftKeyDown(true);
            BlockPos airAbs = airHost.abs().offset(0, 0, 1);
            helper.setBlock(new BlockPos(REL.getX(), REL.getY(), REL.getZ() + 1), Blocks.AIR);
            BlockPos airAbsResolved = helper.absolutePos(new BlockPos(REL.getX(), REL.getY(), REL.getZ() + 1));
            PlayerInteractEvent.RightClickBlock nonMass = new PlayerInteractEvent.RightClickBlock(
                airHost.player(), InteractionHand.MAIN_HAND, airAbsResolved,
                new BlockHitResult(new Vec3(airAbsResolved.getX() + 0.5, airAbsResolved.getY() + 0.5, airAbsResolved.getZ()), Direction.NORTH, airAbsResolved, false));
            MassStorageToolRoutingEvents.onRightClickBlock(nonMass);
            require(nonMass.getUseBlock() == TriState.DEFAULT, "non-mass route remains DEFAULT");

            Host explicitHost = host(helper, "screwdriver");
            explicitHost.player().setShiftKeyDown(true);
            BlockPos explicitAbs = explicitHost.abs();
            PlayerInteractEvent.RightClickBlock explicit = new PlayerInteractEvent.RightClickBlock(
                explicitHost.player(), InteractionHand.MAIN_HAND, explicitAbs,
                new BlockHitResult(northCenter(explicitHost), Direction.NORTH, explicitAbs, false));
            explicit.setUseBlock(TriState.FALSE);
            MassStorageToolRoutingEvents.onRightClickBlock(explicit);
            require(explicit.getUseBlock() == TriState.FALSE, "explicit FALSE remains FALSE");

            Host canceledHost = host(helper, "screwdriver");
            canceledHost.player().setShiftKeyDown(true);
            BlockPos canceledAbs = canceledHost.abs();
            PlayerInteractEvent.RightClickBlock canceled = new PlayerInteractEvent.RightClickBlock(
                canceledHost.player(), InteractionHand.MAIN_HAND, canceledAbs,
                new BlockHitResult(northCenter(canceledHost), Direction.NORTH, canceledAbs, false));
            canceled.setCanceled(true);
            MassStorageToolRoutingEvents.onRightClickBlock(canceled);
            require(canceled.isCanceled(), "canceled stays canceled");
            require(canceled.getUseBlock() == TriState.FALSE, "canceled route set useBlock FALSE");

            // --- real deny cases via registered listener + real click() under gameMode ---
            Host deniedFalse = host(helper, "screwdriver");
            deniedFalse.player().setShiftKeyDown(true);
            int deniedFalseMode = deniedFalse.machine().massStorage().mode();
            ItemStack deniedFalseHeld = deniedFalse.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            DenyProbe probeFalse = new DenyProbe(deniedFalse.player(), deniedFalse.helper().getLevel(), deniedFalse.abs(), 1);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(probeFalse);
            try {
                click(deniedFalse, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(deniedFalse));
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(probeFalse);
            }
            require(probeFalse.hits == 1, "mode1 probe rejected exactly one event");
            require(deniedFalse.machine().massStorage().mode() == deniedFalseMode, "mode1 deny leaves mode unchanged");
            require(ItemStack.isSameItemSameComponents(deniedFalseHeld, deniedFalse.player().getItemInHand(InteractionHand.MAIN_HAND)), "mode1 deny leaves components unchanged");
            require(deniedFalseHeld.getCount() == deniedFalse.player().getItemInHand(InteractionHand.MAIN_HAND).getCount(), "mode1 deny count unchanged");
            require(deniedFalse.machine().massStorage().wholeCount() == 5, "mode1 deny whole unchanged");

            Host deniedCancel = host(helper, "screwdriver");
            deniedCancel.player().setShiftKeyDown(true);
            int deniedCancelMode = deniedCancel.machine().massStorage().mode();
            ItemStack deniedCancelHeld = deniedCancel.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            DenyProbe probeCancel = new DenyProbe(deniedCancel.player(), deniedCancel.helper().getLevel(), deniedCancel.abs(), 2);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(probeCancel);
            try {
                click(deniedCancel, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(deniedCancel));
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(probeCancel);
            }
            require(probeCancel.hits == 1, "mode2 probe canceled exactly one event");
            require(deniedCancel.machine().massStorage().mode() == deniedCancelMode, "mode2 cancel leaves mode unchanged");
            require(ItemStack.isSameItemSameComponents(deniedCancelHeld, deniedCancel.player().getItemInHand(InteractionHand.MAIN_HAND)), "mode2 cancel leaves components unchanged");
            require(deniedCancelHeld.getCount() == deniedCancel.player().getItemInHand(InteractionHand.MAIN_HAND).getCount(), "mode2 cancel count unchanged");
            require(deniedCancel.machine().massStorage().wholeCount() == 5, "mode2 cancel whole unchanged");

            // --- probe with mode0 must be inert; real click then toggles once + wear100 ---
            Host normal = host(helper, "screwdriver");
            normal.player().setShiftKeyDown(true);
            int normalMode = normal.machine().massStorage().mode();
            ItemStack normalHeld = normal.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
            DenyProbe inactive = new DenyProbe(normal.player(), normal.helper().getLevel(), normal.abs(), 0);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(inactive);
            try {
                click(normal, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(normal));
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(inactive);
            }
            require(inactive.hits == 1, "mode0 probe records one event without denying");
            require((normal.machine().massStorage().mode() & MassStorageState.MODE_RESET_FILTER) == ((normalMode & MassStorageState.MODE_RESET_FILTER) ^ MassStorageState.MODE_RESET_FILTER), "normal router toggles exactly once");
            assertWear(helper, normal.player().getItemInHand(InteractionHand.MAIN_HAND), normalHeld, 100L);
            require(normal.machine().massStorage().wholeCount() == 5, "normal whole unchanged");
        } finally {
            cleanup(helper);
        }
        helper.succeed();
    }

    public static final class DenyProbe {
        private final ServerPlayer player;
        private final net.minecraft.world.level.Level level;
        private final BlockPos pos;
        private final int mode;
        private int hits;

        DenyProbe(ServerPlayer player, net.minecraft.world.level.Level level, BlockPos pos, int mode) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.mode = mode;
        }

        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
        public void on(PlayerInteractEvent.RightClickBlock event) {
            if (event.getEntity() != player || event.getLevel() != level || !event.getPos().equals(pos)) {
                return;
            }
            hits++;
            if (mode == 1) {
                event.setUseBlock(TriState.FALSE);
            } else if (mode == 2) {
                event.setCanceled(true);
            }
        }
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void coverOwnsToolClick(GameTestHelper helper) {
        try {
            for (boolean sneak : new boolean[] { false, true }) {
                Host host = host(helper, "screwdriver");
                host.player().setShiftKeyDown(sneak);

                host.machine().attachments().install(AttachmentSide.NORTH,
                    Gt6Attachments.SHUTTER.defaultAttachment());

                int modeBefore = host.machine().massStorage().mode();
                ItemStack stackBefore = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
                long wholeBefore = host.machine().massStorage().wholeCount();

                click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                require(host.machine().massStorage().mode() == modeBefore,
                    "cover PASS owns click: mass mode unchanged");
                require(host.machine().massStorage().wholeCount() == 5 && wholeBefore == 5,
                    "cover PASS: whole count unchanged");
                require(host.machine().massStorage().partialUnits() == 0L,
                    "cover PASS: partial unchanged");
                require(host.machine().massStorage().filterStack().is(Items.STONE)
                        && host.machine().massStorage().filterStack().getCount() == 1,
                    "cover PASS: filter unchanged");
                require(ItemStack.isSameItemSameComponents(stackBefore,
                        host.player().getItemInHand(InteractionHand.MAIN_HAND)),
                    "cover PASS: no tool wear/component change");
                require(stackBefore.getCount()
                        == host.player().getItemInHand(InteractionHand.MAIN_HAND).getCount(),
                    "cover PASS: held count unchanged");

                host.machine().attachments().remove(AttachmentSide.NORTH);

                var controllerBehavior = Gt6Attachments.REGISTRY.behaviors().values().stream()
                    .filter(b -> b instanceof org.gt6modern.core.attachment.CatalogAttachmentBehavior c
                        && c.definition().legacyClass().equals("CoverControllerRedstone"))
                    .findFirst().orElseThrow();
                var catalog = (org.gt6modern.core.attachment.CatalogAttachmentBehavior) controllerBehavior;
                host.machine().attachments().install(AttachmentSide.NORTH,
                    catalog.defaultAttachment());

                SideAttachment controller = host.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
                boolean invertedBefore = catalog.inverted(controller);
                int selModeBefore = host.machine().massStorage().mode();
                ItemStack selStackBefore = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();

                click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                SideAttachment controllerAfter = host.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
                require(catalog.inverted(controllerAfter) == !invertedBefore,
                    "controller toggles inverted exactly once");
                assertWear(helper,
                    host.player().getItemInHand(InteractionHand.MAIN_HAND),
                    selStackBefore, 10L);
                require(host.machine().massStorage().mode() == selModeBefore,
                    "controller click must not toggle mass mode (helper bypassed)");
                require(host.machine().massStorage().wholeCount() == 5,
                    "controller click: mass whole unchanged");

                host.machine().attachments().remove(AttachmentSide.NORTH);
            }
        } finally {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(REL)) instanceof MachineBlockEntity machine) {
                machine.attachments().remove(AttachmentSide.NORTH);
            }
            cleanup(helper);
        }
        helper.succeed();
    }

@GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
public static void coverDelegationKeepsOwnActionsSingle(GameTestHelper helper) {
    record CoverCase(String cover, int numeric, String expectedId) { }
    CoverCase[] covers = {
        new CoverCase("redstone_conductor_in", 1029, "cover_redstone_conductor_in"),
        new CoverCase("redstone_conductor_out", 1030, "cover_redstone_conductor_out"),
        new CoverCase("redstone_emitter", 1021, "redstone_emitter_cover"),
    };
    try {
        for (boolean sneak : new boolean[] { false, true }) {
            for (CoverCase c : covers) {
                B04MassStorageExtractionToolGameTests.cleanup(helper);
                Host host = host(helper, "screwdriver");
                host.player().setShiftKeyDown(false);

                ItemStack coverStack = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + c.numeric())), 1);
                host.player().setItemInHand(InteractionHand.MAIN_HAND, coverStack);
                click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                SideAttachment installed = host.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
                require(installed.id().equals(
                    org.gt6modern.core.attachment.AttachmentId.gt6Modern(c.expectedId())),
                    c.cover() + " installed id");
                require(host.player().getItemInHand(InteractionHand.MAIN_HAND).isEmpty(),
                    c.cover() + " consumed cover");

                host.player().setShiftKeyDown(sneak);
                host.player().setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver"));
                int modeBefore = host.machine().massStorage().mode();
                ItemStack screwBefore = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();
                long wholeBefore = host.machine().massStorage().wholeCount();

                click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                require((host.machine().massStorage().mode() & MassStorageState.MODE_RESET_FILTER)
                        == ((modeBefore & MassStorageState.MODE_RESET_FILTER) ^ MassStorageState.MODE_RESET_FILTER),
                    c.cover() + " sneak=" + sneak + " screwdriver toggles reset once");
                assertWear(helper, host.player().getItemInHand(InteractionHand.MAIN_HAND), screwBefore, 100L);
                require(host.machine().massStorage().wholeCount() == 5 && wholeBefore == 5,
                    c.cover() + " whole unchanged");
                require(host.machine().massStorage().partialUnits() == 0L,
                    c.cover() + " partial unchanged");
                require(host.machine().massStorage().filterStack().is(Items.STONE)
                        && host.machine().massStorage().filterStack().getCount() == 1,
                    c.cover() + " filter unchanged");

                if (c.numeric() == 1021) {
                    SideAttachment afterEmitter = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    require(afterEmitter.id().equals(
                        org.gt6modern.core.attachment.AttachmentId.gt6Modern("redstone_emitter_cover")),
                        "emitter retains id");

                    host.player().setItemInHand(InteractionHand.MAIN_HAND, tool("wirecutter"));
                    boolean strongBefore = Gt6Attachments.REDSTONE_EMITTER.strong(afterEmitter);
                    int emitterModeBefore = host.machine().massStorage().mode();
                    ItemStack wireBefore = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();

                    click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                    SideAttachment afterWire = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    require(Gt6Attachments.REDSTONE_EMITTER.strong(afterWire) != strongBefore,
                        "wirecutter toggles strong once");
                    assertWear(helper, host.player().getItemInHand(InteractionHand.MAIN_HAND), wireBefore, 10L);
                    require((host.machine().massStorage().mode() & MassStorageState.MODE_OVERFLOW)
                            == (emitterModeBefore & MassStorageState.MODE_OVERFLOW),
                        "wirecutter does not toggle mass overflow");
                    require(host.machine().massStorage().wholeCount() == 5,
                        "wirecutter whole unchanged");
                    require(host.machine().massStorage().filterStack().is(Items.STONE),
                        "wirecutter filter unchanged");

                    host.player().setItemInHand(InteractionHand.MAIN_HAND, tool("magnifying_glass"));
                    SideAttachment magBefore = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    boolean magStrong = Gt6Attachments.REDSTONE_EMITTER.strong(magBefore);
                    int magMode = host.machine().massStorage().mode();
                    ItemStack magStack = host.player().getItemInHand(InteractionHand.MAIN_HAND).copy();

                    click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                    SideAttachment magAfter = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    require(magAfter.equals(magBefore), "magnifier leaves emitter state unchanged");
                    require(Gt6Attachments.REDSTONE_EMITTER.strong(magAfter) == magStrong,
                        "magnifier leaves strong unchanged");
                    assertWear(helper, host.player().getItemInHand(InteractionHand.MAIN_HAND), magStack, 1L);
                    require(host.machine().massStorage().mode() == magMode,
                        "magnifier leaves mass state unchanged");
                    require(host.machine().massStorage().wholeCount() == 5,
                        "magnifier whole unchanged");
                    require(host.machine().massStorage().filterStack().is(Items.STONE),
                        "magnifier filter unchanged");

                    host.player().setShiftKeyDown(false);
                    host.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                    SideAttachment shearsBefore = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    boolean shearsStrong = Gt6Attachments.REDSTONE_EMITTER.strong(shearsBefore);
                    int shearsMode = host.machine().massStorage().mode();

                    click(host, InteractionHand.MAIN_HAND, Direction.NORTH, northCenter(host));

                    SideAttachment shearsAfter = host.machine().attachments()
                        .attachment(AttachmentSide.NORTH).orElseThrow();
                    require(Gt6Attachments.REDSTONE_EMITTER.strong(shearsAfter) != shearsStrong,
                        "shears toggles strong once");
                    require(host.machine().massStorage().mode() == shearsMode,
                        "shears leaves mass state unchanged");
                    require(host.machine().massStorage().wholeCount() == 5,
                        "shears whole unchanged");
                    require(host.machine().massStorage().filterStack().is(Items.STONE)
                            && host.machine().massStorage().filterStack().getCount() == 1,
                        "shears filter unchanged");
                }

                B04MassStorageExtractionToolGameTests.cleanup(helper);
            }
        }
    } finally {
        B04MassStorageExtractionToolGameTests.cleanup(helper);
        cleanup(helper);
    }
    helper.succeed();
}

}
