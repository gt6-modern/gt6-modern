// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;

import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassStorageInteractionGameTests {

    private static final String BOX_TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BOX_ID = "gt6modern:machine/storage_item/6996";
    private static final int BOX_CAPACITY = 1024;

    public B04MassStorageInteractionGameTests() {
    }

    private static Block blockFor(String id) {
        Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get();
        return block;
    }

    private static CatalogMassStorageRuntime place(GameTestHelper helper, BlockPos rel,
                                                   Direction facing) {
        Block block = blockFor(BOX_ID);
        BlockState state = block.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing);
        helper.setBlock(rel, state);
        return (CatalogMassStorageRuntime) ((MachineBlockEntity)
                helper.getLevel().getBlockEntity(helper.absolutePos(rel))).massStorage();
    }

    private static ServerPlayer playerNear(GameTestHelper helper, BlockPos abs) {
        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().selected = 0;
        player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 2.5);
        return player;
    }

    private static BlockHitResult hit(BlockPos abs, Direction face, double u, double v) {
        Vec3 world = switch (face) {
            case NORTH -> new Vec3(abs.getX() + (1 - u), abs.getY() + (1 - v), abs.getZ());
            case SOUTH -> new Vec3(abs.getX() + u, abs.getY() + (1 - v), abs.getZ() + 1);
            case WEST -> new Vec3(abs.getX(), abs.getY() + (1 - v), abs.getZ() + u);
            case EAST -> new Vec3(abs.getX() + 1, abs.getY() + (1 - v), abs.getZ() + (1 - u));
            default -> throw new IllegalArgumentException("unsupported face " + face);
        };
        return new BlockHitResult(world, face, abs, false);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos abs,
                              Direction face, double u, double v) {
        BlockHitResult target = hit(abs, face, u, v);
        player.gameMode.useItemOn(player, helper.getLevel(),
                player.getItemInHand(InteractionHand.MAIN_HAND),
                InteractionHand.MAIN_HAND, target);
    }

    private static void collectAndDiscardDrops(GameTestHelper helper, BlockPos abs) {
        AABB query = new AABB(abs).inflate(2);
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, query)) {
            entity.discard();
        }
    }

    private static ItemStack namedStone(int count, String name) {
        ItemStack stack = new ItemStack(Items.STONE, count);
        CustomData data = CustomData.EMPTY.update(tag -> tag.putString("gt6_name", name));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, data);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal(name));
        return stack;
    }

    private static ItemStack cappedStone(int count) {
        ItemStack stack = namedStone(count, "capped");
        stack.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 16);
        return stack;
    }

    @GameTest(template = BOX_TEMPLATE)
    public void buttonsExtractExactAmounts(GameTestHelper helper) {
        Direction[] facings = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        double[][] buttons = {
                {2 / 16.0, 7 / 16.0, 8}, {14 / 16.0, 7 / 16.0, 64},
                {2 / 16.0, 10 / 16.0, 4}, {14 / 16.0, 10 / 16.0, 32},
                {2 / 16.0, 13 / 16.0, 1}, {14 / 16.0, 13 / 16.0, 16},
        };
        BlockPos rel = new BlockPos(3, 2, 3);
        for (Direction facing : facings) {
            CatalogMassStorageRuntime runtime = place(helper, rel, facing);
            BlockPos abs = helper.absolutePos(rel);
            runtime.insert(cappedStone(256), false);
            ItemStack filter = cappedStone(1);
            int before = runtime.wholeCount();
            ServerPlayer player = playerNear(helper, abs);
            player.getInventory().setItem(0, ItemStack.EMPTY);
            for (double[] button : buttons) {
                int amount = (int) button[2];
                click(helper, player, abs, facing, button[0], button[1]);
                int after = runtime.wholeCount();
                if (before - after != amount) {
                    helper.fail("expected extraction " + amount + " but got " + (before - after));
                }
                AABB query = new AABB(abs).inflate(2);
                int total = 0;
                for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, query)) {
                    ItemStack dropped = entity.getItem();
                    if (dropped.getCount() > 16) {
                        helper.fail("drop exceeded max stack size: " + dropped.getCount());
                    }
                    if (!ItemStack.isSameItemSameComponents(dropped, filter)) {
                        helper.fail("dropped stack components diverged from filter");
                    }
                    if (entity.getDeltaMovement().lengthSqr() != 0) {
                        helper.fail("dropped stack had velocity");
                    }
                    Vec3 spawn = entity.position();
                    double cx = abs.getX() + 0.5 + facing.getStepX();
                    double cy = abs.getY() + 0.5;
                    double cz = abs.getZ() + 0.5 + facing.getStepZ();
                    if (Math.abs(spawn.x - cx) > 0.01 || Math.abs(spawn.y - cy) > 0.01
                            || Math.abs(spawn.z - cz) > 0.01) {
                        helper.fail("drop spawned off front center");
                    }
                    total += dropped.getCount();
                }
                if (total != amount) {
                    helper.fail("drop total " + total + " != " + amount);
                }
                collectAndDiscardDrops(helper, abs);
                before = after;
            }
            collectAndDiscardDrops(helper, abs);
            helper.setBlock(rel, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            collectAndDiscardDrops(helper, abs);
        }
        helper.succeed();
    }

    @GameTest(template = BOX_TEMPLATE)
    public void heldItemPriorityAndBulk(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        CatalogMassStorageRuntime runtime = place(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);
        ItemStack filter = namedStone(1, "hand");
        runtime.insert(namedStone(32, "hand"), false);
        ServerPlayer player = playerNear(helper, abs);
        ItemStack held = namedStone(7, "hand");
        player.getInventory().setItem(0, held);

        click(helper, player, abs, Direction.NORTH, 2 / 16.0, 7 / 16.0);
        if (runtime.wholeCount() != 24) {
            helper.fail("held item button did not extract 8, count=" + runtime.wholeCount());
        }
        if (held.getCount() != 7 || !ItemStack.isSameItemSameComponents(held, namedStone(7, "hand"))) {
            helper.fail("held stack mutated on button click");
        }
        int drops = 0;
        AABB query = new AABB(abs).inflate(2);
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, query)) {
            ItemStack dropped = entity.getItem();
            if (!ItemStack.isSameItemSameComponents(dropped, namedStone(1, "hand"))) {
                helper.fail("held item drop components diverged from filter");
            }
            drops += dropped.getCount();
        }
        if (drops != 8) {
            helper.fail("expected 8 drops, got " + drops);
        }
        collectAndDiscardDrops(helper, abs);

        ItemStack panelHeld = namedStone(7, "hand");
        player.getInventory().setItem(0, panelHeld);
        click(helper, player, abs, Direction.NORTH, 0.5, 0.25);
        if (runtime.wholeCount() != 31) {
            helper.fail("panel insert did not yield 31, count=" + runtime.wholeCount());
        }
        if (panelHeld.getCount() != 0) {
            helper.fail("panel insert did not consume hand");
        }
        if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).isEmpty()) {
            helper.fail("unexpected drops after panel insert");
        }

        BlockPos rel2 = new BlockPos(5, 2, 3);
        CatalogMassStorageRuntime runtime2 = place(helper, rel2, Direction.NORTH);
        BlockPos abs2 = helper.absolutePos(rel2);
        ServerPlayer player2 = playerNear(helper, abs2);
        ItemStack bootstrap = namedStone(4, "boot");
        player2.getInventory().setItem(0, bootstrap);
        click(helper, player2, abs2, Direction.NORTH, 0.5, 0.25);
        if (runtime2.filterStack().isEmpty()) {
            helper.fail("held stack did not establish filter");
        }
        if (!ItemStack.isSameItemSameComponents(runtime2.filterStack(), namedStone(1, "boot"))) {
            helper.fail("established filter components diverged");
        }
        if (runtime2.wholeCount() != 4) {
            helper.fail("bootstrap insert count expected 4, got " + runtime2.wholeCount());
        }
        if (bootstrap.getCount() != 0) {
            helper.fail("bootstrap insert left " + bootstrap.getCount() + " held");
        }

        BlockPos rel3 = new BlockPos(1, 2, 3);
        CatalogMassStorageRuntime runtime3 = place(helper, rel3, Direction.NORTH);
        BlockPos abs3 = helper.absolutePos(rel3);
        runtime3.insert(namedStone(BOX_CAPACITY - 1, "near"), false);
        ServerPlayer player3 = playerNear(helper, abs3);
        ItemStack nearHeld = namedStone(7, "near");
        player3.getInventory().setItem(0, nearHeld);
        click(helper, player3, abs3, Direction.NORTH, 0.5, 0.25);
        if (runtime3.wholeCount() != BOX_CAPACITY) {
            helper.fail("near-capacity insert count expected " + BOX_CAPACITY
                    + ", got " + runtime3.wholeCount());
        }
        if (nearHeld.getCount() != 6) {
            helper.fail("near-capacity insert left " + nearHeld.getCount() + " held");
        }
        if (!ItemStack.isSameItemSameComponents(nearHeld, namedStone(6, "near"))) {
            helper.fail("near-capacity remainder components diverged");
        }
        helper.succeed();
    }

    @GameTest(template = BOX_TEMPLATE)
    public void centralBulkInsertsMainInventoryOnly(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        CatalogMassStorageRuntime runtime = place(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);

        MaterialId copper = MaterialId.gt6Modern("copper");
        ItemStack nugget = MaterialFormStacks.create(copper, "nugget", 1);
        runtime.insert(nugget, false);

        ServerPlayer player = playerNear(helper, abs);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().setItem(1, MaterialFormStacks.create(copper, "chunk_gt", 1));
        player.getInventory().setItem(2, new ItemStack(Items.DIRT, 3));
        player.getInventory().setItem(35, MaterialFormStacks.create(copper, "nugget", 2));
        ItemStack armor = MaterialFormStacks.create(copper, "nugget", 5);
        player.getInventory().armor.set(0, armor.copy());
        ItemStack offhand = MaterialFormStacks.create(copper, "nugget", 6);
        player.getInventory().offhand.set(0, offhand.copy());

        click(helper, player, abs, Direction.NORTH, 0.5, 0.5);

        if (runtime.wholeCount() != 5) {
            helper.fail("bulk insert count expected 5, got " + runtime.wholeCount());
        }
        if (runtime.partialUnits() != org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36) {
            helper.fail("bulk insert partial units expected " + (org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 36) + ", got " + runtime.partialUnits());
        }
        if (player.getInventory().items.get(1).getCount() != 0) {
            helper.fail("compatible chunk slot not emptied");
        }
        if (player.getInventory().items.get(35).getCount() != 0) {
            helper.fail("compatible nugget slot not emptied");
        }
        ItemStack dirt = player.getInventory().items.get(2);
        if (dirt.getCount() != 3 || !ItemStack.isSameItemSameComponents(dirt, new ItemStack(Items.DIRT, 3))) {
            helper.fail("incompatible dirt slot mutated");
        }
        if (!ItemStack.isSameItemSameComponents(player.getInventory().armor.get(0), armor)) {
            helper.fail("armor slot mutated");
        }
        if (player.getInventory().armor.get(0).getCount() != 5) {
            helper.fail("armor slot count expected 5, got "
                    + player.getInventory().armor.get(0).getCount());
        }
        if (!ItemStack.isSameItemSameComponents(player.getInventory().offhand.get(0), offhand)) {
            helper.fail("offhand slot mutated");
        }
        if (player.getInventory().offhand.get(0).getCount() != 6) {
            helper.fail("offhand slot count expected 6, got "
                    + player.getInventory().offhand.get(0).getCount());
        }
        if ((runtime.mode() & MassStorageState.MODE_SEALED) != 0) {
            helper.fail("runtime unexpectedly sealed");
        }
        if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).isEmpty()) {
            helper.fail("bulk insert produced drops");
        }
        helper.succeed();
    }

    @GameTest(template = BOX_TEMPLATE)
    public void retainedFilterAndReset(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        CatalogMassStorageRuntime runtime = place(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);
        ItemStack filter = namedStone(1, "keep");
        runtime.insert(namedStone(1, "keep"), false);
        ServerPlayer player = playerNear(helper, abs);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().setItem(1, namedStone(3, "keep"));
        click(helper, player, abs, Direction.NORTH, 2 / 16.0, 7 / 16.0);
        if (runtime.wholeCount() != 0) {
            helper.fail("extract1 left count " + runtime.wholeCount());
        }
        if (runtime.filterStack().isEmpty()
                || !ItemStack.isSameItemSameComponents(runtime.filterStack(), filter)) {
            helper.fail("filter lost after extraction");
        }
        collectAndDiscardDrops(helper, abs);
        click(helper, player, abs, Direction.NORTH, 0.5, 0.5);
        if (runtime.wholeCount() != 3) {
            helper.fail("central reinsert expected 3, got " + runtime.wholeCount());
        }
        if (player.getInventory().items.get(1).getCount() != 0) {
            helper.fail("slot1 not consumed on reinsert");
        }
        click(helper, player, abs, Direction.NORTH, 2 / 16.0, 7 / 16.0);
        if (runtime.wholeCount() != 0) {
            helper.fail("second extract8 expected count 0, got " + runtime.wholeCount());
        }
        collectAndDiscardDrops(helper, abs);
        ServerPlayer resetter = playerNear(helper, abs);
        resetter.getInventory().selected = 0;
        resetter.getInventory().setItem(0, ItemStack.EMPTY);
        resetter.getInventory().setItem(1, namedStone(3, "keep"));
        runtime.setMode(runtime.mode() | MassStorageState.MODE_RESET_FILTER);
        if (!runtime.filterStack().isEmpty()) {
            helper.fail("reset filter mode did not clear filter");
        }
        click(helper, resetter, abs, Direction.NORTH, 0.5, 0.5);
        if (resetter.getInventory().items.get(1).getCount() != 3
                || !ItemStack.isSameItemSameComponents(resetter.getInventory().items.get(1),
                        namedStone(3, "keep"))) {
            helper.fail("post-reset central click mutated slot1");
        }
        if (runtime.wholeCount() != 0) {
            helper.fail("post-reset runtime count changed to " + runtime.wholeCount());
        }
        helper.succeed();
    }

    @GameTest(template = BOX_TEMPLATE)
    public void rejectSideBorderCoverSealed(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        CatalogMassStorageRuntime runtime = place(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);
        MaterialId copper = MaterialId.gt6Modern("copper");
        ItemStack held = MaterialFormStacks.create(copper, "nugget", 7);
        runtime.insert(MaterialFormStacks.create(copper, "nugget", 20), false);
        ServerPlayer player = playerNear(helper, abs);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, held.copy());

        click(helper, player, abs, Direction.WEST, 0.5, 0.5);
        click(helper, player, abs, Direction.SOUTH, 0.5, 0.5);
        click(helper, player, abs, Direction.NORTH, 0.0, 0.5);
        click(helper, player, abs, Direction.NORTH, 0.5, 0.0);

        machineHost(helper, rel).attachments().install(org.gt6modern.core.attachment.AttachmentSide.NORTH,
                org.gt6modern.neoforge.attachment.Gt6Attachments.ITEM_FILTER.defaultAttachment());
        click(helper, player, abs, Direction.NORTH, 0.5, 0.25);
        machineHost(helper, rel).attachments().remove(org.gt6modern.core.attachment.AttachmentSide.NORTH);

        runtime.setMode(runtime.mode() | MassStorageState.MODE_SEALED);
        click(helper, player, abs, Direction.NORTH, 0.5, 0.25);

        if (runtime.wholeCount() != 20) {
            helper.fail("rejection left count " + runtime.wholeCount());
        }
        if (runtime.partialUnits() != 0) {
            helper.fail("rejection left partial " + runtime.partialUnits());
        }
        if (runtime.filterStack().isEmpty()
                || !ItemStack.isSameItemSameComponents(runtime.filterStack(),
                        MaterialFormStacks.create(copper, "nugget", 1))) {
            helper.fail("rejection filter components diverged");
        }
        if (!ItemStack.isSameItemSameComponents(player.getInventory().items.get(0), held)) {
            helper.fail("held stack diverged during rejection");
        }
        if (player.getInventory().items.get(0).getCount() != 7) {
            helper.fail("held stack count " + player.getInventory().items.get(0).getCount());
        }
        if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).isEmpty()) {
            helper.fail("rejection produced drops");
        }
        helper.succeed();
    }

    @GameTest(template = BOX_TEMPLATE)
    public void boundaryAndOneDispatch(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        CatalogMassStorageRuntime runtime = place(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);
        MaterialId copper = MaterialId.gt6Modern("copper");
        ItemStack nugget = MaterialFormStacks.create(copper, "nugget", 1);
        runtime.insert(MaterialFormStacks.create(copper, "nugget", 100), false);
        ServerPlayer player = playerNear(helper, abs);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().setItem(1, MaterialFormStacks.create(copper, "nugget", 5));

        click(helper, player, abs, Direction.NORTH, 1 / 16.0, 6 / 16.0);
        if (runtime.wholeCount() != 92) {
            helper.fail("left button edge expected 92, got " + runtime.wholeCount());
        }
        int dropped = 0;
        AABB query = new AABB(abs).inflate(2);
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, query)) {
            if (!ItemStack.isSameItemSameComponents(entity.getItem(), nugget)) {
                helper.fail("edge drop components diverged");
            }
            dropped += entity.getItem().getCount();
        }
        if (dropped != 8) {
            helper.fail("edge drop total " + dropped);
        }
        collectAndDiscardDrops(helper, abs);

        if (!player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND, hit(abs, Direction.NORTH, 3.5 / 16.0, 7 / 16.0)).consumesAction()) {
            helper.fail("block click at 3.5/16,7/16 did not consume action");
        }
        if (runtime.wholeCount() != 92) {
            helper.fail("gap click changed count to " + runtime.wholeCount());
        }
        if (player.getInventory().items.get(1).getCount() != 5) {
            helper.fail("gap click mutated slot1");
        }

        if (!player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND, hit(abs, Direction.NORTH, 15 / 16.0, 15 / 16.0)).consumesAction()) {
            helper.fail("block click at 15/16,15/16 did not consume action");
        }
        if (runtime.wholeCount() != 92) {
            helper.fail("outer corner changed count to " + runtime.wholeCount());
        }

        ItemStack held = MaterialFormStacks.create(copper, "nugget", 7);
        player.getInventory().setItem(0, held.copy());
        click(helper, player, abs, Direction.NORTH, 15.01 / 16.0, 7 / 16.0);
        if (runtime.wholeCount() != 92) {
            helper.fail("just-outside insert changed count to " + runtime.wholeCount());
        }
        if (player.getInventory().items.get(0).getCount() != 7 || !ItemStack.isSameItemSameComponents(player.getInventory().items.get(0), held)) {
            helper.fail("just-outside click mutated held");
        }

        player.getInventory().setItem(0, ItemStack.EMPTY);
        click(helper, player, abs, Direction.NORTH, 0.5, 0.5);
        if (runtime.wholeCount() != 97) {
            helper.fail("central dispatch expected 97, got " + runtime.wholeCount());
        }
        if (player.getInventory().items.get(1).getCount() != 0) {
            helper.fail("central dispatch consumed slot1 count="
                    + player.getInventory().items.get(1).getCount());
        }
        if (!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).isEmpty()) {
            helper.fail("central dispatch produced extra drops");
        }
        helper.succeed();
    }

    private static MachineBlockEntity machineHost(GameTestHelper helper, BlockPos rel) {
        return (MachineBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
    }

}
