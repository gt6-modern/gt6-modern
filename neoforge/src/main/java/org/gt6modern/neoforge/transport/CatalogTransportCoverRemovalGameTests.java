// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class CatalogTransportCoverRemovalGameTests {

    private static final BlockPos SUPPORT = new BlockPos(3, 1, 3);
    private static final BlockPos POS = SUPPORT.above();
    private static final BlockPos NEIGHBOR = POS.relative(Direction.EAST);
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void itemPipeConservesInstalledCoverAndPreservesOnConnectionChange(GameTestHelper helper) {
        runRemovalScenario(helper, "gt6modern:transport/item_pipe/25003");
    }

    @GameTest(template = TEMPLATE)
    public void fluidPipeConservesInstalledCoverAndPreservesOnConnectionChange(GameTestHelper helper) {
        runRemovalScenario(helper, "gt6modern:transport/fluid_pipe/26003");
    }

    @GameTest(template = TEMPLATE)
    public void redstoneWireConservesInstalledCoverAndPreservesOnConnectionChange(GameTestHelper helper) {
        runRemovalScenario(helper, "gt6modern:transport/redstone_wire/27000");
    }

    @GameTest(template = TEMPLATE)
    public void electricCableConservesInstalledCoverAndPreservesOnConnectionChange(GameTestHelper helper) {
        runRemovalScenario(helper, "gt6modern:transport/electric_cable/28066");
    }

    private static void runRemovalScenario(GameTestHelper helper, String transportId) {
        Block block = blockForTransport(transportId);
        require(block instanceof CatalogTransportBlock,
            "catalog transport block expected for " + transportId);

        helper.setBlock(SUPPORT, Blocks.STONE);
        BlockState state = block.defaultBlockState();
        helper.setBlock(POS, state);
        require(helper.getBlockEntity(POS) instanceof CatalogTransportBlockEntity,
            "catalog transport BE expected for " + transportId);
        CatalogTransportBlockEntity transport =
            (CatalogTransportBlockEntity) helper.getBlockEntity(POS);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<ItemStack> expected = new ArrayList<>();
        installOneStarterCover(helper, player, expected);

        AABB area = new AABB(helper.absolutePos(POS)).inflate(2.0D);
        require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
            "no drops after install for " + transportId);

        // Genuine native connection change: place a real compatible same-family
        // catalog neighbor. The block's own onPlace/neighborChanged refreshes the
        // state via world notifications; no test-side mask mutation.
        require(!helper.getBlockState(POS)
                .getValue(TransportConnectionGeometry.property(Direction.EAST)),
            "EAST must start disconnected for " + transportId);
        helper.setBlock(NEIGHBOR, block.defaultBlockState());
        require(helper.getBlockEntity(POS) == transport,
            "neighbor place kept BE for " + transportId);
        require(helper.getBlockState(POS)
                .getValue(TransportConnectionGeometry.property(Direction.EAST)),
            "neighbor place connected EAST for " + transportId);
        require(installedCount(transport.attachments()) == 1,
            "neighbor place dropped cover for " + transportId);
        require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
            "no drops from neighbor place for " + transportId);

        // Removing the neighbor must genuinely disconnect and still preserve
        // the BE, the cover and produce no drops.
        helper.getLevel().setBlock(
            helper.absolutePos(NEIGHBOR), Blocks.AIR.defaultBlockState(), 3);
        require(helper.getBlockEntity(POS) == transport,
            "neighbor removal kept BE for " + transportId);
        require(!helper.getBlockState(POS)
                .getValue(TransportConnectionGeometry.property(Direction.EAST)),
            "neighbor removal disconnected EAST for " + transportId);
        require(installedCount(transport.attachments()) == 1,
            "neighbor removal dropped cover for " + transportId);
        require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
            "no drops from neighbor removal for " + transportId);

        helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
        assertWorldMultiset(helper, area, expected);
        require(installedCount(transport.attachments()) == 0,
            "covers cleared on removal for " + transportId);

        SideAttachmentComponent stale = transport.attachments();
        helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
        SideAttachmentInteractions.dropCovers(helper.getLevel(), helper.absolutePos(POS), stale);
        assertWorldMultiset(helper, area, expected);
        require(installedCount(stale) == 0, "stale covers empty for " + transportId);

        discardItems(helper, area);
        helper.succeed();
    }

    private static void installOneStarterCover(
        GameTestHelper helper, Player player, List<ItemStack> installed
    ) {
        ItemStack cover = new ItemStack(Gt6Items.SHUTTER_COVER.get());
        installed.add(cover.copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, cover.copy());
        BlockHitResult hit = hitFor(helper, Direction.NORTH);
        InteractionHand hand = InteractionHand.MAIN_HAND;
        int before = player.getItemInHand(hand).getCount();
        ItemInteractionResult used = SideAttachmentInteractions.useItemOn(
            player.getItemInHand(hand), helper.getLevel(), helper.absolutePos(POS), player, hit);
        require(used == ItemInteractionResult.SUCCESS, "cover install handled");
        require(player.getItemInHand(hand).getCount() == before - 1, "cover consumed");
        SideAttachmentHost host = (SideAttachmentHost) helper.getBlockEntity(POS);
        require(host.attachments().attachment(AttachmentSide.NORTH).isPresent(),
            "cover present on NORTH");
        require(installedCount(host.attachments()) == 1, "one cover installed");
    }

    private static Block blockForTransport(String id) {
        ResourceLocation key = ResourceLocation.parse(id);
        Block block = Gt6Blocks.catalogTransportBlocks().get(key).get();
        require(block != null, "catalog transport registered: " + id);
        return block;
    }

    private static BlockHitResult hitFor(GameTestHelper helper, Direction direction) {
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
        Vec3 hitPos = center.add(
            direction.getStepX() * 0.5D,
            direction.getStepY() * 0.5D,
            direction.getStepZ() * 0.5D);
        return new BlockHitResult(hitPos, direction, helper.absolutePos(POS), false);
    }

    private static int installedCount(SideAttachmentComponent component) {
        int count = 0;
        for (AttachmentSide side : AttachmentSide.values()) {
            if (component.attachment(side).isPresent()) {
                count++;
            }
        }
        return count;
    }

    private static void assertWorldMultiset(
        GameTestHelper helper, AABB area, List<ItemStack> expected
    ) {
        List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        int totalExpected = 0;
        for (ItemStack stack : expected) {
            totalExpected += stack.getCount();
        }
        int totalActual = 0;
        for (ItemEntity entity : entities) {
            totalActual += entity.getItem().getCount();
        }
        require(totalActual == totalExpected,
            "world item total expected " + totalExpected + " got " + totalActual);
        for (ItemStack wanted : expected) {
            int expectedCount = 0;
            for (ItemStack stack : expected) {
                if (ItemStack.isSameItemSameComponents(stack, wanted)) {
                    expectedCount += stack.getCount();
                }
            }
            int actualCount = 0;
            for (ItemEntity entity : entities) {
                if (ItemStack.isSameItemSameComponents(entity.getItem(), wanted)) {
                    actualCount += entity.getItem().getCount();
                }
            }
            require(actualCount == expectedCount,
                "world item count for " + wanted.getHoverName().getString()
                    + " expected " + expectedCount + " got " + actualCount);
        }
    }

    private static void discardItems(GameTestHelper helper, AABB area) {
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
            entity.discard();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
