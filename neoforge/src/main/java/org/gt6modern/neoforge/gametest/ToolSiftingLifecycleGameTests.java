// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSiftingLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public void heldTopStartsWorkAndHeldSideReturnsOutputsWithoutConsumingHeldItem(GameTestHelper helper) {
        Fixture f = place(helper);
        admit(f, 1);
        f.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(f, Direction.UP);
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            use(f, Direction.EAST);
            require(f.player.getMainHandItem().is(Items.STICK), "held sifting interaction consumed its unrelated held item");
            require(f.player.getInventory().items.stream().anyMatch(stack -> stack.is(
                MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1).getItem())),
                "held side interaction did not return completed sifting output");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public void leavingRangeInvalidatesTheTargetEvenAfterReturning(GameTestHelper helper) {
        Fixture f = place(helper);
        admit(f, 1);
        f.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(f, Direction.UP);
        f.player.setPos(f.pos.getX() + 8, f.pos.getY(), f.pos.getZ());
        helper.startSequence().thenIdle(10).thenExecute(() -> f.player.setPos(
            f.pos.getX() + 2, f.pos.getY(), f.pos.getZ())).thenIdle(45).thenExecute(() -> {
            var data = helper.getLevel().getBlockEntity(f.pos).saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_sifting");
            require(ItemStack.parse(helper.getLevel().registryAccess(), data.getCompound("input")).orElse(ItemStack.EMPTY).getCount() == 1,
                "departed sifting target resumed without a new actual top interaction");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void breakingLoadedTableDropsItsWholeInputExactlyOnce(GameTestHelper helper) {
        Fixture f = place(helper);
        ItemStack expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 2);
        admit(f, 2);
        helper.getLevel().destroyBlock(f.pos, true, f.player);
        long count = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(f.pos).inflate(2)).stream()
            .filter(entity -> ItemStack.isSameItemSameComponents(entity.getItem(), expected))
            .mapToLong(entity -> entity.getItem().getCount()).sum();
        require(count == 2, "breaking loaded sifting table lost or duplicated its source input");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public void partialInventoryAcceptanceDropsOnlyTheExactOutputRemainder(GameTestHelper helper) {
        Fixture f = place(helper);
        admit(f, 1);
        f.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(f, Direction.UP);
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            ItemStack dust = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
            for (int slot = 0; slot < f.player.getInventory().items.size(); slot++)
                f.player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
            f.player.getInventory().items.set(0, dust.copyWithCount(dust.getMaxStackSize() - 1));
            f.player.getInventory().selected = 8;
            f.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            use(f, Direction.EAST);
            long dropped = f.helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(f.pos).inflate(2)).stream()
                .filter(entity -> ItemStack.isSameItemSameComponents(entity.getItem(), dust))
                .mapToLong(entity -> entity.getItem().getCount()).sum();
            require(f.player.getInventory().items.get(0).getCount() == dust.getMaxStackSize() && dropped == 2,
                "partial sifting collection lost or duplicated the exact inventory remainder");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 65)
    public void removedRecipeReturnsItsLoadedInputToTheOutputPath(GameTestHelper helper) {
        Fixture f = place(helper);
        var saved = f.helper.getLevel().getBlockEntity(f.pos).saveWithoutMetadata(f.helper.getLevel().registryAccess());
        var data = saved.getCompound("gt6modern_sifting");
        data.putInt("version", 1);
        data.put("input", new ItemStack(Items.COBBLESTONE, 2).save(f.helper.getLevel().registryAccess()));
        saved.put("gt6modern_sifting", data);
        f.helper.getLevel().getBlockEntity(f.pos).loadWithComponents(saved, f.helper.getLevel().registryAccess());
        f.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(f, Direction.UP);
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            use(f, Direction.EAST);
            long returned = f.player.getInventory().items.stream().filter(stack -> stack.is(Items.COBBLESTONE))
                .mapToLong(ItemStack::getCount).sum();
            require(returned == 2, "missing sifting recipe trapped or destroyed its loaded source input");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void clickingAnotherBlockInvalidatesThePreviousSiftingTarget(GameTestHelper helper) {
        Fixture first = place(helper);
        admit(first, 1);
        first.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(first, Direction.UP);
        BlockPos other = helper.absolutePos(new BlockPos(5, 1, 3));
        helper.setBlock(new BlockPos(5, 1, 3), net.minecraft.world.level.block.Blocks.STONE);
        first.player.gameMode.useItemOn(first.player, helper.getLevel(), first.player.getMainHandItem(),
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(other).add(0, .5, 0), Direction.UP, other, false));
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            var data = helper.getLevel().getBlockEntity(first.pos).saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_sifting");
            require(ItemStack.parse(helper.getLevel().registryAccess(), data.getCompound("input"))
                .orElse(ItemStack.EMPTY).getCount() == 1,
                "sifting continued after the player actually clicked another block");
        }).thenSucceed();
    }

    private static Fixture place(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32702")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL); player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(helper, pos, player);
    }
    private static void admit(Fixture f, int count) {
        f.player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", count));
        use(f, Direction.UP);
    }
    private static void use(Fixture f, Direction side) {
        Vec3 hit = Vec3.atCenterOf(f.pos).add(side.getStepX() * .5, side == Direction.UP ? .5 : 0, side.getStepZ() * .5);
        f.player.gameMode.useItemOn(f.player, f.helper.getLevel(), f.player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, f.pos, false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
