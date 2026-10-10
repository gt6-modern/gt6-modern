// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.covers.CoverControllerMode;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.machine.B04MassStorageToolGameTests.Host;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04MassControllerCoverToolGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerOwnToolSubset(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            place(h, 1025, Direction.NORTH);

            ItemStack tool = B04MassStorageToolGameTests.tool("screwdriver");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, tool);

            ItemStack beforeOne = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeOne, 10);
            controlMode(helper, h.abs(), AttachmentSide.NORTH, CoverControllerMode.INPUT_OFF);

            ItemStack beforeTwo = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeTwo, 10);
            controlMode(helper, h.abs(), AttachmentSide.NORTH, CoverControllerMode.INPUT_ON);

            ItemStack magnifier = B04MassStorageToolGameTests.tool("magnifying_glass");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, magnifier);
            ItemStack beforeMag = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeMag, 1);
            controlMode(helper, h.abs(), AttachmentSide.NORTH, CoverControllerMode.INPUT_ON);

            assertMass(h);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    private static void place(Host h, int suffix, Direction side) {
        ResourceLocation registryId = ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + suffix);
        Item item = BuiltInRegistries.ITEM.get(registryId);
        B04MassStorageToolGameTests.require(item != Items.AIR, "Missing cover item " + registryId);
        h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
        Vec3 world = Vec3.atCenterOf(h.abs()).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5);
        B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, side, world);
        B04MassStorageToolGameTests.require(
            h.player().getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1,
            "Expected one cover item left in main hand after placing on " + side);
        AttachmentId expected = Gt6Attachments.CATALOG.byItem(NamespacedId.parse(registryId.toString())).orElseThrow().id();
        AttachmentId actual = h.machine().attachments()
            .attachment(AttachmentSide.valueOf(side.name()))
            .orElseThrow()
            .id();
        B04MassStorageToolGameTests.require(
            actual.equals(expected),
            "Expected attachment " + expected + " on " + side + " but got " + actual);
    }

    private static void controlMode(GameTestHelper helper, BlockPos abs, AttachmentSide side, CoverControllerMode mode) {
        MachineBlockEntity machine = (MachineBlockEntity) helper.getLevel().getBlockEntity(abs);
        require(machine != null, "expected machine block entity");
        require(machine.attachments().attachment(side).isPresent(), "expected attachment on " + side);
        require(Gt6Attachments.COVER_CONTROLLER.mode(machine.attachments().attachment(side).orElseThrow()) == mode, "controller mode mismatch");
    }

    private static void assertMass(Host h) {
        require(h.machine().massStorage().wholeCount() == 5, "wholeCount must be 5");
        require(h.machine().massStorage().partialUnits() == 0, "partialUnits must be 0");
        require(h.machine().massStorage().mode() == 0, "mass mode must be 0");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(message);
        }
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerEdgeToWestEmitter(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "wirecutter");
        try {
            place(h, 1025, Direction.NORTH);
            place(h, 1021, Direction.WEST);
            SideAttachment northBefore = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westBefore = h.machine().attachments()
                    .attachment(AttachmentSide.WEST).orElseThrow();
            require(!Gt6Attachments.REDSTONE_EMITTER.strong(westBefore), "west emitter starts weak");

            h.player().setItemInHand(InteractionHand.MAIN_HAND,
                    B04MassStorageToolGameTests.tool("wirecutter"));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));

            SideAttachment westAfter = h.machine().attachments()
                    .attachment(AttachmentSide.WEST).orElseThrow();
            require(Gt6Attachments.REDSTONE_EMITTER.strong(westAfter), "west emitter becomes strong");
            B04MassStorageToolGameTests.assertWear(
                    helper, h.player().getMainHandItem(), before, 10);
            SideAttachment northAfter = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfter.equals(northBefore), "north controller unchanged");
            assertMass(h);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerEdgeToEastProgress(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            place(h, 1025, Direction.NORTH);
            place(h, 1018, Direction.EAST);
            SideAttachment northBefore = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment eastBefore = h.machine().attachments()
                    .attachment(AttachmentSide.EAST).orElseThrow();
            CatalogAttachmentBehavior progress = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(eastBefore.id());
            boolean invertedBefore = progress.inverted(eastBefore);
            boolean strongBefore = progress.strong(eastBefore);

            h.player().setItemInHand(InteractionHand.MAIN_HAND,
                    B04MassStorageToolGameTests.tool("screwdriver"));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.9, h.abs().getY() + 0.5, h.abs().getZ()));

            SideAttachment eastAfter = h.machine().attachments()
                    .attachment(AttachmentSide.EAST).orElseThrow();
            require(progress.inverted(eastAfter) != invertedBefore, "east progress inverted toggled");
            require(progress.strong(eastAfter) == strongBefore, "east progress strong unchanged");
            B04MassStorageToolGameTests.assertWear(
                    helper, h.player().getMainHandItem(), before, 10);
            SideAttachment northAfter = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfter.equals(northBefore), "north controller unchanged");
            assertMass(h);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.EAST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerEdgeToUpperController(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            place(h, 1025, Direction.NORTH);
            place(h, 1025, Direction.UP);
            SideAttachment northBefore = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            controlMode(helper, h.abs(), AttachmentSide.UP, CoverControllerMode.INPUT_ON);

            h.player().setItemInHand(InteractionHand.MAIN_HAND,
                    B04MassStorageToolGameTests.tool("screwdriver"));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.5, h.abs().getY() + 0.9, h.abs().getZ()));

            B04MassStorageToolGameTests.assertWear(
                    helper, h.player().getMainHandItem(), before, 10);
            controlMode(helper, h.abs(), AttachmentSide.UP, CoverControllerMode.INPUT_OFF);
            SideAttachment northAfter = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfter.equals(northBefore), "north controller unchanged");
            controlMode(helper, h.abs(), AttachmentSide.NORTH, CoverControllerMode.INPUT_ON);
            assertMass(h);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.UP);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerEmitterHostUsesOriginalFace(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "wrench");
        try {
            helper.getLevel().setBlock(h.abs(), helper.getLevel().getBlockState(h.abs()).setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH), 3);
            require(helper.getLevel().getBlockState(h.abs()).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.SOUTH, "facing must be SOUTH");
            require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "block entity must remain");
            place(h, 1025, Direction.NORTH);
            place(h, 1021, Direction.WEST);
            SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
            h.player().setItemInHand(InteractionHand.MAIN_HAND, B04MassStorageToolGameTests.tool("wrench"));
            ItemStack before = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
            require(helper.getLevel().getBlockState(h.abs()).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.WEST, "facing must become WEST");
            B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), before, 100);
            require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore), "north controller unchanged");
            require(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore), "west emitter unchanged");
            assertMass(h);
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerConductorHostUsesTargetFace(GameTestHelper helper) {
        for (int suffix : new int[]{1029, 1030}) {
            Host h = B04MassStorageToolGameTests.host(helper, "wrench");
            try {
                helper.getLevel().setBlock(h.abs(), helper.getLevel().getBlockState(h.abs()).setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH), 3);
                require(helper.getLevel().getBlockState(h.abs()).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.SOUTH, "suffix " + suffix + ": facing must be SOUTH");
                require(helper.getLevel().getBlockEntity(h.abs()) == h.machine(), "suffix " + suffix + ": block entity must remain");
                place(h, 1025, Direction.NORTH);
                place(h, suffix, Direction.WEST);
                SideAttachment northBefore = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
                SideAttachment westBefore = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                h.player().setItemInHand(InteractionHand.MAIN_HAND, B04MassStorageToolGameTests.tool("wrench"));
                ItemStack before = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                        new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ()));
                require(helper.getLevel().getBlockState(h.abs()).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.NORTH, "suffix " + suffix + ": facing must become NORTH");
                B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), before, 100);
                require(h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow().equals(northBefore), "suffix " + suffix + ": north controller unchanged");
                require(h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow().equals(westBefore), "suffix " + suffix + ": west conductor unchanged");
                assertMass(h);
            } finally {
                h.machine().attachments().remove(AttachmentSide.NORTH);
                h.machine().attachments().remove(AttachmentSide.WEST);
                B04MassStorageToolGameTests.cleanup(helper);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerSixFaceCenters(GameTestHelper helper) {
        for (Direction face : Direction.values()) {
            Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
            try {
                place(h, 1025, face);

                ItemStack tool = B04MassStorageToolGameTests.tool("screwdriver");
                h.player().setItemInHand(InteractionHand.MAIN_HAND, tool);

                Vec3 center = Vec3.atCenterOf(h.abs())
                        .add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);

                ItemStack beforeOne = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, face, center);
                B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeOne, 10);
                controlMode(helper, h.abs(), AttachmentSide.valueOf(face.name()), CoverControllerMode.INPUT_OFF);

                ItemStack beforeTwo = h.player().getMainHandItem().copy();
                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, face, center);
                B04MassStorageToolGameTests.assertWear(helper, h.player().getMainHandItem(), beforeTwo, 10);
                controlMode(helper, h.abs(), AttachmentSide.valueOf(face.name()), CoverControllerMode.INPUT_ON);

                assertMass(h);
            } finally {
                h.machine().attachments().remove(AttachmentSide.valueOf(face.name()));
                B04MassStorageToolGameTests.cleanup(helper);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerExactBoundariesAndCorner(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "wirecutter");
        Direction[] fixtureSides = { Direction.NORTH, Direction.WEST, Direction.EAST, Direction.SOUTH };
        try {
            place(h, 1025, Direction.NORTH);
            place(h, 1021, Direction.WEST);
            place(h, 1021, Direction.EAST);
            place(h, 1021, Direction.SOUTH);

            double baseX = h.abs().getX();
            double baseY = h.abs().getY();
            double baseZ = h.abs().getZ();

            double[] caseX = {
                baseX + 0.25,
                baseX + 0.75,
                Math.nextDown(baseX + 0.25),
                Math.nextUp(baseX + 0.75),
                baseX + 0.1
            };
            double[] caseY = {
                baseY + 0.5,
                baseY + 0.5,
                baseY + 0.5,
                baseY + 0.5,
                baseY + 0.1
            };
            Direction[] expected = {
                null,
                null,
                Direction.WEST,
                Direction.EAST,
                Direction.SOUTH
            };

            for (int i = 0; i < caseX.length; i++) {
                SideAttachment northSaved = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
                SideAttachment westSaved = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment eastSaved = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                SideAttachment southSaved = h.machine().attachments().attachment(AttachmentSide.SOUTH).orElseThrow();

                SideAttachment westPre = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment eastPre = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                SideAttachment southPre = h.machine().attachments().attachment(AttachmentSide.SOUTH).orElseThrow();

                ItemStack cutter = B04MassStorageToolGameTests.tool("wirecutter");
                h.player().setItemInHand(InteractionHand.MAIN_HAND, cutter);
                ItemStack before = h.player().getMainHandItem().copy();

                B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                        new Vec3(caseX[i], caseY[i], baseZ));

                ItemStack after = h.player().getMainHandItem();

                SideAttachment northAfter = h.machine().attachments().attachment(AttachmentSide.NORTH).orElseThrow();
                SideAttachment westAfter = h.machine().attachments().attachment(AttachmentSide.WEST).orElseThrow();
                SideAttachment eastAfter = h.machine().attachments().attachment(AttachmentSide.EAST).orElseThrow();
                SideAttachment southAfter = h.machine().attachments().attachment(AttachmentSide.SOUTH).orElseThrow();

                B04MassStorageToolGameTests.require(
                    northAfter.equals(northSaved),
                    "Case " + i + ": NORTH controller attachment changed");

                Direction expectedSide = expected[i];
                if (expectedSide == null) {
                    B04MassStorageToolGameTests.require(
                        ItemStack.isSameItemSameComponents(before, after),
                        "Case " + i + ": wirecutter item/components changed");
                    B04MassStorageToolGameTests.require(
                        before.getCount() == after.getCount(),
                        "Case " + i + ": wirecutter count changed");
                    B04MassStorageToolGameTests.require(
                        westAfter.equals(westSaved),
                        "Case " + i + ": WEST attachment changed");
                    B04MassStorageToolGameTests.require(
                        eastAfter.equals(eastSaved),
                        "Case " + i + ": EAST attachment changed");
                    B04MassStorageToolGameTests.require(
                        southAfter.equals(southSaved),
                        "Case " + i + ": SOUTH attachment changed");
                } else {
                    SideAttachment targetPre;
                    SideAttachment targetAfter;
                    SideAttachment other1Pre;
                    SideAttachment other1After;
                    SideAttachment other2Pre;
                    SideAttachment other2After;
                    switch (expectedSide) {
                        case WEST:
                            targetPre = westPre;
                            targetAfter = westAfter;
                            other1Pre = eastPre;
                            other1After = eastAfter;
                            other2Pre = southPre;
                            other2After = southAfter;
                            break;
                        case EAST:
                            targetPre = eastPre;
                            targetAfter = eastAfter;
                            other1Pre = westPre;
                            other1After = westAfter;
                            other2Pre = southPre;
                            other2After = southAfter;
                            break;
                        case SOUTH:
                            targetPre = southPre;
                            targetAfter = southAfter;
                            other1Pre = westPre;
                            other1After = westAfter;
                            other2Pre = eastPre;
                            other2After = eastAfter;
                            break;
                        default:
                            throw new net.minecraft.gametest.framework.GameTestAssertException(
                                "Case " + i + ": unexpected expected side " + expectedSide);
                    }

                    B04MassStorageToolGameTests.require(
                        !Gt6Attachments.REDSTONE_EMITTER.strong(targetPre),
                        "Case " + i + ": target was already strong before");
                    B04MassStorageToolGameTests.require(
                        Gt6Attachments.REDSTONE_EMITTER.strong(targetAfter),
                        "Case " + i + ": target not strong after");
                    B04MassStorageToolGameTests.require(
                        other1After.equals(other1Pre),
                        "Case " + i + ": other emitter attachment changed");
                    B04MassStorageToolGameTests.require(
                        other2After.equals(other2Pre),
                        "Case " + i + ": other emitter attachment changed");

                    B04MassStorageToolGameTests.assertWear(helper, after, before, 10);
                }

                assertMass(h);
            }
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            h.machine().attachments().remove(AttachmentSide.EAST);
            h.machine().attachments().remove(AttachmentSide.SOUTH);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerMissingAndShutterTargetsBlockWrench(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "wrench");
        try {
            place(h, 1025, Direction.NORTH);
            require(h.machine().attachments().attachment(AttachmentSide.WEST).isEmpty(),
                    "WEST should be empty initially");

            SideAttachment northBefore = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            Direction facingBefore = h.machine().getBlockState().getValue(
                    net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);

            ItemStack wrench = B04MassStorageToolGameTests.tool("wrench");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, wrench);
            ItemStack beforeFirst = h.player().getMainHandItem().copy();
            Vec3 hit = new Vec3(h.abs().getX() + 0.1, h.abs().getY() + 0.5, h.abs().getZ());
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, hit);

            Direction facingAfter = h.machine().getBlockState().getValue(
                    net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            require(facingAfter == facingBefore, "facing must be unchanged after wrench on missing target");
            ItemStack afterFirst = h.player().getMainHandItem();
            require(ItemStack.isSameItemSameComponents(afterFirst, beforeFirst),
                    "tool item/components must be unchanged");
            require(afterFirst.getCount() == beforeFirst.getCount(),
                    "tool count must be unchanged");
            SideAttachment northAfter = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfter.equals(northBefore),
                    "NORTH attachment must be unchanged");
            require(h.machine().attachments().attachment(AttachmentSide.WEST).isEmpty(),
                    "WEST must still be empty");
            assertMass(h);

            place(h, 1026, Direction.WEST);
            SideAttachment northSaved = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westSaved = h.machine().attachments()
                    .attachment(AttachmentSide.WEST).orElseThrow();

            ItemStack wrench2 = B04MassStorageToolGameTests.tool("wrench");
            h.player().setItemInHand(InteractionHand.MAIN_HAND, wrench2);
            ItemStack beforeSecond = h.player().getMainHandItem().copy();
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH, hit);

            Direction facingAfterSecond = h.machine().getBlockState().getValue(
                    net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            require(facingAfterSecond == facingBefore, "facing must be unchanged after wrench on shutter target");
            ItemStack afterSecond = h.player().getMainHandItem();
            require(ItemStack.isSameItemSameComponents(afterSecond, beforeSecond),
                    "tool item/components must be unchanged (zero wear)");
            require(afterSecond.getCount() == beforeSecond.getCount(),
                    "tool count must be unchanged (zero wear)");
            SideAttachment northAfterSecond = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            SideAttachment westAfterSecond = h.machine().attachments()
                    .attachment(AttachmentSide.WEST).orElseThrow();
            require(northAfterSecond.equals(northSaved),
                    "NORTH attachment must be unchanged");
            require(westAfterSecond.equals(westSaved),
                    "WEST attachment must be unchanged");
            assertMass(h);

        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            h.machine().attachments().remove(AttachmentSide.WEST);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void controllerOrdinaryCenterDoesNotToggle(GameTestHelper helper) {
        Host h = B04MassStorageToolGameTests.host(helper, "screwdriver");
        try {
            h.player().setShiftKeyDown(false);
            place(h, 1025, Direction.NORTH);
            SideAttachment northBefore = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(Gt6Attachments.COVER_CONTROLLER.mode(northBefore) == CoverControllerMode.INPUT_ON,
                    "controller should start INPUT_ON");
            SideAttachment northSaved = northBefore;

            h.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            SideAttachment northAfterEmpty = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfterEmpty.equals(northSaved), "north controller unchanged");
            require(Gt6Attachments.COVER_CONTROLLER.mode(northAfterEmpty) == CoverControllerMode.INPUT_ON,
                    "controller mode must remain INPUT_ON");

            h.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 1));
            B04MassStorageToolGameTests.click(h, InteractionHand.MAIN_HAND, Direction.NORTH,
                    Vec3.atCenterOf(h.abs()).add(0, 0, -0.5));
            SideAttachment northAfterStick = h.machine().attachments()
                    .attachment(AttachmentSide.NORTH).orElseThrow();
            require(northAfterStick.equals(northSaved), "north controller unchanged");
            require(Gt6Attachments.COVER_CONTROLLER.mode(northAfterStick) == CoverControllerMode.INPUT_ON,
                    "controller mode must remain INPUT_ON");
        } finally {
            h.machine().attachments().remove(AttachmentSide.NORTH);
            B04MassStorageToolGameTests.cleanup(helper);
        }
        helper.succeed();
    }
}
