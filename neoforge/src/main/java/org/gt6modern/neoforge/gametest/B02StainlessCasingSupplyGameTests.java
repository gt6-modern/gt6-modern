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
import net.minecraft.world.phys.Vec3;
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
public final class B02StainlessCasingSupplyGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void craftStainlessCasingsAndBath(GameTestHelper helper) {
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var first = strikeSmallCasing(helper, player, new BlockPos(2, 1, 3));
        var second = strikeSmallCasing(helper, player, new BlockPos(4, 1, 3));
        require(first.getCount() == 1 && second.getCount() == 1, "two independently paid small casings required");
        helper.succeed();
    }

    private static ItemStack strikeSmallCasing(GameTestHelper helper, ServerPlayer player, BlockPos local) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(local);
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")).defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        var plate = material(helper, "stainless_steel", "plate");
        player.setItemInHand(InteractionHand.MAIN_HAND, plate);
        var insert = new BlockHitResult(new Vec3(pos.getX() + .25, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, level, plate, InteractionHand.MAIN_HAND, insert);
        require(player.getMainHandItem().isEmpty(), "anvil did not accept stainless plate");
        var hammer = tool(helper, "iron_hardhammer");
        long before = damage(hammer);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        var strike = new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, level, hammer, InteractionHand.MAIN_HAND, strike);
        require(damage(player.getMainHandItem()) == before + 100, "anvil strike did not pay hammer wear");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var expected = material(helper, "stainless_steel", "casing_small");
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var actual = player.getInventory().getItem(slot);
            if (ItemStack.matches(expected, actual)) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                return actual;
            }
        }
        throw new GameTestAssertException("no actual stainless small casing after anvil strike");
    }

    private static ItemStack craft(CraftingMenu menu, ServerPlayer player, List<ItemStack> grid,
            ItemStack expected, int toolIndex, String source) {
        for (int i = 1; i <= 9; i++) menu.getSlot(i).set(ItemStack.EMPTY);
        long before = toolIndex < 0 ? 0 : damage(grid.get(toolIndex));
        require(!expected.isEmpty(), "expected item not registered: " + source);
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "fixture missing at slot " + (i + 1) + ": " + source);
            menu.getSlot(i + 1).set(grid.get(i));
        }
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "actual workbench result " + menu.getSlot(0).getItem() + " differed: " + source);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var taken = menu.getCarried();
        require(ItemStack.matches(expected, taken), "actual paid take differed: " + source);
        menu.setCarried(ItemStack.EMPTY);
        for (int i = 0; i < grid.size(); i++) {
            var remaining = menu.getSlot(i + 1).getItem();
            if (i == toolIndex) require(damage(remaining) > before, "tool was not charged: " + source);
            else require(remaining.isEmpty(), "unpaid ingredient in slot " + (i + 1) + ": " + source);
        }
        require(menu.getSlot(0).getItem().isEmpty(), "unexpected repeat output: " + source);
        return taken;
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
