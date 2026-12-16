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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzePressAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void craftPlaceAndRunBronzePress(GameTestHelper helper) {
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
        var plate = material(helper, "bronze", "plate_double");
        var grid = List.of(material(helper, "bronze", "stick"), material(helper, "bronze", "spring"),
            plate, material(helper, "bronze", "casing_machine"), plate.copy(), wrench);
        var slots = new int[]{1, 2, 4, 5, 7, 8};
        for (int i = 0; i < slots.length; i++) {
            require(!grid.get(i).isEmpty(), "missing source ingredient at slot " + slots[i]);
            crafting.getSlot(slots[i]).set(grid.get(i));
        }
        var machine = item("machine/basic_processing/20231");
        require(!machine.isEmpty(), "20231 is not registered");
        var loadedProducer = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
            .stream().anyMatch(recipe -> recipe.value().getResultItem(level.registryAccess()).is(machine.getItem()));
        require(loadedProducer || !crafting.getSlot(0).getItem().isEmpty(),
            "no loaded crafting producer and source pattern has no result for Bronze Press 20231");
        require(ItemStack.matches(machine, crafting.getSlot(0).getItem()), "source pattern did not preview one Bronze Press");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the source machine");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 2, 4, 5, 7}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid bronze input in slot " + slot);
        }
        require(damage(crafting.getSlot(8).getItem()) > wrenchDamage, "wrench must pay wear");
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
            require(player.containerMenu instanceof BasicProcessingMenu, "press menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var inputs = List.of(material(helper, "plastic", "plate"), material(helper, "quartzite", "dust"));
            for (int slot = 0; slot < inputs.size(); slot++) {
                var input = inputs.get(slot);
                menu.setCarried(input.copy());
                menu.clicked(slot, 0, ClickType.PICKUP, player);
                require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(slot).getItem()),
                    "press rejected published substrate input at slot " + slot);
            }
            var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
            require(energy != null && energy.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),
                "source top face must expose KU");
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN) == null,
                "bottom is not a source energy input");
            var output = item("standalone_multi_item_technological_30000");
            require(!output.isEmpty(), "published circuit substrate is not registered");
            // Allow one tick for the host to start the 64-tick press recipe.
            helper.startSequence().thenExecuteFor(65, () -> {
                var received = energy.receive(new EnergyPacket(energy.energyType(), 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source KU packet rejected");
            }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting one source circuit substrate")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(),
                        "press did not consume one plate and one dust");
                    require(!menu.quickMoveStack(player, 12).isEmpty()
                        && menu.quickMoveStack(player, 12).isEmpty()
                        && player.getInventory().countItem(output.getItem()) == 1,
                        "extracting the output must give exactly one circuit substrate");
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
