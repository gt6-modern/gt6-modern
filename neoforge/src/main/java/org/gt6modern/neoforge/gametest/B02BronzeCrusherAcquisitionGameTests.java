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
import net.minecraft.world.item.Items;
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
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeCrusherAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 260)
    public void craftPlaceAndRunBronzeCrusher(GameTestHelper helper) {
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
        var hammer = tool(helper, "iron_hardhammer");
        long wrenchWear = damage(wrench), hammerWear = damage(hammer);
        var diamond = new ItemStack(Items.DIAMOND);
        var grid = List.of(diamond, material(helper, "bronze", "casing_machine_double"), diamond.copy(),
            hammer, material(helper, "bronze", "spring"), wrench);
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing declared Crusher fixture");
            crafting.getSlot(i + 1).set(grid.get(i).copy());
        }
        var single = material(helper, "bronze", "casing_machine");
        crafting.getSlot(2).set(single);
        require(crafting.getSlot(0).getItem().isEmpty(), "single casing is not the source double casing");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty() && ItemStack.matches(single, crafting.getSlot(2).getItem()),
            "invalid assembly consumed the single casing");
        crafting.getSlot(2).set(grid.get(1).copy());
        var machine = item("machine/basic_processing/20021");
        require(!machine.isEmpty() && ItemStack.matches(machine, crafting.getSlot(0).getItem()),
            "source pattern did not preview one Bronze Crusher");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the Bronze Crusher");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 2, 3, 5}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid Crusher input in slot " + slot);
        }
        require(damage(crafting.getSlot(4).getItem()) > hammerWear && damage(crafting.getSlot(6).getItem()) > wrenchWear,
            "both tools must pay wear");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "spent grid produced another Crusher");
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
            require(player.containerMenu instanceof BasicProcessingMenu, "Crusher menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var ore = new ItemStack(Items.COPPER_ORE);
            menu.setCarried(ore.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(ore, menu.getSlot(0).getItem()),
                "Crusher rejected the actual published copper ore input");
            var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
            var rear = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing.getOpposite());
            require(rear != null && rear.energyType().equals(StarterEnergyTypes.KINETIC_PUSH)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, facing) == null,
                "only the source rear face should accept KU");
            var output = item("copper_crushed");
            output.setCount(2);
            require(!output.isEmpty(), "registered crushed copper output absent");
            int[] accepted = {0};
            helper.startSequence().thenWaitUntil(() -> {
                if (accepted[0] == 128) return;
                var received = rear.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source KU packet rejected");
                accepted[0]++;
                require(accepted[0] == 128, "waiting to pay all 128 KU packets");
            }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(12).getItem()),
                "awaiting two paid crushed copper output")).thenExecute(() -> {
                    require(menu.getSlot(0).getItem().isEmpty(), "must consume the actual copper ore");
                    require(MachineBlockEntities.machine(helper, new BlockPos(3, 1, 3))
                        .basicProcessing().energyBuffer().storedUnits() == 0, "unexpected unspent supply");
                    require(!menu.quickMoveStack(player, 12).isEmpty()
                        && menu.quickMoveStack(player, 12).isEmpty()
                        && player.getInventory().countItem(output.getItem()) == 2,
                        "extracting the output must yield exactly two crushed copper once");
                    player.closeContainer();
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
