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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvNanofabAcquisitionGameTests {
    private static final int SELECTOR_SLOT = 5;
    private static final int OUTPUT_SLOT = 12;
    private static final int NO_MATCHING_SELECTOR = 24;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 420)
    public void craftPlaceAndRunLvNanofabForGraphene(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        var circuit = component(30306);
        var grid = List.of(component(11004), component(11003), component(11005), component(12141),
            MaterialFormStacks.create(MaterialId.gt6Modern("steel_galvanized"), "casing_machine", 1),
            component(12121), circuit, component(30504), circuit.copy());
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing assembly fixture");
            crafting.getSlot(i + 1).set(grid.get(i).copy());
        }
        var wrongCircuit = component(30301);
        crafting.getSlot(7).set(wrongCircuit);
        require(crafting.getSlot(0).getItem().isEmpty(), "wrong circuit tier previewed the source machine");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty() && ItemStack.matches(wrongCircuit, crafting.getSlot(7).getItem()),
            "invalid input paid or consumed the wrong circuit");
        crafting.getSlot(7).set(circuit.copy());
        var expected = item("machine/basic_processing/20441");
        require(!expected.isEmpty() && ItemStack.matches(expected, crafting.getSlot(0).getItem()),
            "source pattern did not preview one LV Nanoscale Fabricator");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(expected, paid), "paid take failed");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot = 1; slot <= 9; slot++) require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid part " + slot);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "spent grid produced another machine");
        player.closeContainer();

        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement must spend the exact paid machine");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "fabricator menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
            var rear = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing.getOpposite());
            require(rear != null && rear.energyType().equals(StarterEnergyTypes.ELECTRICITY)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing) == null,
                "energy must enter by the rear and not the front");
            var carbon = MaterialFormStacks.create(MaterialId.gt6Modern("carbon"), "dust", 1);
            var graphene = MaterialFormStacks.create(MaterialId.gt6Modern("graphene"), "plate", 1);
            require(!carbon.isEmpty() && !graphene.isEmpty(), "bound input and output must exist");
            var badTag = tag(NO_MATCHING_SELECTOR);
            var plateTag = tag(1);
            load(menu, player, SELECTOR_SLOT, badTag);
            load(menu, player, 0, carbon);
            Runnable offer = () -> {
                var received = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 1), false);
                require(received.acceptedPackets() == 1 && !received.overcharged(), "16 EU packet rejected");
            };
            offer.run();
            helper.startSequence().thenIdle(4).thenExecute(() -> {
                menu.broadcastChanges();
                require(menu.recipeSelector() == NO_MATCHING_SELECTOR
                    && ItemStack.matches(carbon, menu.getSlot(0).getItem())
                    && menu.getSlot(OUTPUT_SLOT).getItem().isEmpty(), "no-match tag must not spend input");
                menu.clicked(SELECTOR_SLOT, 0, ClickType.PICKUP, player);
                require(ItemStack.matches(badTag, menu.getCarried()), "wrong tag was not recoverable");
                menu.setCarried(ItemStack.EMPTY);
                load(menu, player, SELECTOR_SLOT, plateTag);
                menu.broadcastChanges();
                require(menu.recipeSelector() == 1, "physical plate tag did not select recipe 1");
            }).thenExecuteFor(255, offer).thenWaitUntil(() ->
                require(ItemStack.matches(graphene, menu.getSlot(OUTPUT_SLOT).getItem()), "waiting for one paid graphene plate")
            ).thenExecute(() -> {
                require(menu.getSlot(0).getItem().isEmpty()
                    && ItemStack.matches(plateTag, menu.getSlot(SELECTOR_SLOT).getItem()), "input or physical tag accounting changed");
                menu.clicked(OUTPUT_SLOT, 0, ClickType.PICKUP, player);
                require(ItemStack.matches(graphene, menu.getCarried()) && menu.getSlot(OUTPUT_SLOT).getItem().isEmpty(),
                    "output must be exactly one paid graphene plate");
                player.getInventory().setItem(9, menu.getCarried());
                menu.setCarried(ItemStack.EMPTY);
                menu.clicked(OUTPUT_SLOT, 0, ClickType.PICKUP, player);
                require(menu.getCarried().isEmpty(), "spent input produced a duplicated plate");
                player.closeContainer();
            }).thenSucceed();
        });
    }

    private static ItemStack tag(int selector) {
        var tag = item("selector_tag");
        tag.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), selector);
        return tag;
    }

    private static void load(BasicProcessingMenu menu, ServerPlayer player, int slot, ItemStack stack) {
        menu.setCarried(stack.copy());
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(stack, menu.getSlot(slot).getItem()), "menu rejected slot " + slot);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack component(int meta) {
        return item("standalone_multi_item_technological_" + meta);
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
