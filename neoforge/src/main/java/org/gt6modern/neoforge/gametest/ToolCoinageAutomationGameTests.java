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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Source MoldCoinage 250-260 exposes one all-side plate/coin automation slot. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinageAutomationGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void everySideSimulatesThenInsertsOneTinyPlateButCannotExtractTheUnformedInput(GameTestHelper helper) {
        for (Direction side : Direction.values()) {
            var handler = placeAndGet(helper, side);
            ItemStack plate = copperPlate();
            require(handler.insertItem(0, plate, true).isEmpty() && handler.getStackInSlot(0).isEmpty(),
                "coinage automation simulation mutated or rejected a tiny plate on " + side);
            require(handler.insertItem(0, plate, false).isEmpty() && handler.getStackInSlot(0).getCount() == 1,
                "coinage automation did not insert exactly one tiny plate on " + side);
            require(handler.extractItem(0, 1, false).isEmpty() && handler.getStackInSlot(0).getCount() == 1,
                "coinage automation extracted an unformed source tiny plate on " + side);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualHammeredCoinBecomesExtractableThroughTheSameAutomationSlot(GameTestHelper helper) {
        var handler = placeAndGet(helper, Direction.NORTH);
        require(handler.insertItem(0, copperPlate(), false).isEmpty(),
            "coinage automation prerequisite did not insert its tiny plate");
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + 2);
        ItemStack hammer = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(hammer, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        ItemStack coin = handler.extractItem(0, 64, false);
        require(coin.getCount() == 1 && CoinItemStateAdapter.read(coin)
                .filter(state -> state.materialId().equals(MaterialId.gt6Modern("copper"))).isPresent()
                && handler.getStackInSlot(0).isEmpty(),
            "formed coin was not the only extractable automation result");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void breakingLoadedCoinageMoldDropsItsSingleSourceInventoryStack(GameTestHelper helper) {
        var handler = placeAndGet(helper, Direction.UP);
        ItemStack expected = copperPlate();
        require(handler.insertItem(0, expected, false).isEmpty(),
            "coinage drop prerequisite did not insert its source tiny plate");
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        helper.getLevel().destroyBlock(pos, true, player);
        int drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(1)).stream().map(ItemEntity::getItem)
            .filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
            .mapToInt(ItemStack::getCount).sum();
        require(drops == 1, "loaded coinage mold did not drop its source one-slot inventory exactly once");
        helper.succeed();
    }

    private static net.neoforged.neoforge.items.IItemHandler placeAndGet(GameTestHelper helper, Direction side) {
        helper.setBlock(RELATIVE, Blocks.AIR);
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32701")));
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
            helper.absolutePos(RELATIVE), side);
        require(handler != null && handler.getSlots() == 1,
            "coinage mold omitted its source one-slot item capability on " + side);
        return handler;
    }

    private static ItemStack copperPlate() {
        return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_tiny", 1);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
