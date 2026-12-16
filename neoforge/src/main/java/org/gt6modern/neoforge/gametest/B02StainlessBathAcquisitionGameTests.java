// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02StainlessBathAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void craftPlaceAndRunStainlessBath(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        var wrench = tool(helper, "iron_wrench");
        long wrenchDamage = damage(wrench);
        var plate = material(helper, "stainless_steel", "plate");
        var small = material(helper, "stainless_steel", "casing_small");
        var grid = List.of(small, wrench, small.copy(), plate,
            material(helper, "stainless_steel", "casing_machine"),
            plate.copy(), plate.copy(), plate.copy(), plate.copy());
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing source ingredient at slot " + (i + 1));
            crafting.getSlot(i + 1).set(grid.get(i));
        }
        var machine = item("machine/basic_processing/22002");
        require(!machine.isEmpty(), "22002 is not registered");
        var loadedProducer = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
            .stream().anyMatch(recipe -> recipe.value().getResultItem(level.registryAccess()).is(machine.getItem()));
        require(loadedProducer || !crafting.getSlot(0).getItem().isEmpty(),
            "no loaded crafting producer and source pattern has no result for Stainless Bath 22002");
        require(ItemStack.matches(machine, crafting.getSlot(0).getItem()), "source pattern did not preview one Stainless Bath");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the source machine");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 3, 4, 5, 6, 7, 8, 9}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid stainless input in slot " + slot);
        }
        require(damage(crafting.getSlot(2).getItem()) > wrenchDamage, "wrench must pay wear");
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement must spend the crafted machine");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "bath menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var board = item("standalone_multi_item_technological_30201");
            menu.setCarried(board.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(!board.isEmpty() && menu.getCarried().isEmpty()
                && ItemStack.matches(board, menu.getSlot(0).getItem()), "bath rejected the source board");
            var tin = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:molten_tin"));
            var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
            require(tank != null && tank.fill(new FluidStack(tin, 73), IFluidHandler.FluidAction.EXECUTE) == 73,
                "source top fluid inlet rejected tin");
            var output = item("standalone_multi_item_technological_30301");
            require(!output.isEmpty(), "source basic circuit is not registered");
            helper.startSequence().thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting one basic circuit without external energy")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty(), "bath did not consume the board");
                    var runtime = ((MachineBlockEntity) level.getBlockEntity(pos)).basicProcessing();
                    var inputs = runtime.fluids().inputView();
                    int remaining = 0;
                    for (int i = 0; i < inputs.getTanks(); i++) remaining += inputs.getFluidInTank(i).getAmount();
                    require(remaining == 1, "bath did not spend exactly 72 mB of tin");
                    require(runtime.energyBuffer().storedUnits() == 0, "bath used external energy");
                    require(!menu.quickMoveStack(player, 12).isEmpty()
                        && menu.quickMoveStack(player, 12).isEmpty()
                        && player.getInventory().countItem(output.getItem()) == 1,
                        "extracting the output must give exactly one basic circuit");
                    player.closeContainer();
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }).thenSucceed();
        });
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack material(GameTestHelper helper, String material, String form) {
        var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, 1).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(stack, helper.getLevel().registryAccess());
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static ItemStack tool(GameTestHelper helper, String path) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + path))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long damage(ItemStack tool) {
        return ToolItemStateAdapter.read(tool).orElseThrow().damage();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
