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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.recipe.B02OvenSmeltingNativeDomain;
import org.gt6modern.neoforge.recipe.NativeRecipeEdits;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelHeatOvenAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 260)
    public void craftPlaceAndSmeltInSteelHeatOven(GameTestHelper helper) {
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
        var brick = new ItemStack(Blocks.BRICKS);
        var grid = List.of(wrench, material(helper, "steel", "casing_machine"), hammer, brick,
            material(helper, "copper", "plate_double"), brick.copy());
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing declared Oven fixture");
            crafting.getSlot(i + 1).set(grid.get(i).copy());
        }
        var single = material(helper, "copper", "plate");
        crafting.getSlot(5).set(single);
        require(crafting.getSlot(0).getItem().isEmpty(), "single copper plate is not the source double plate");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty() && ItemStack.matches(single, crafting.getSlot(5).getItem()),
            "invalid assembly consumed the single plate");
        crafting.getSlot(5).set(grid.get(4).copy());
        var machine = item("machine/basic_processing/20001");
        require(!machine.isEmpty() && ItemStack.matches(machine, crafting.getSlot(0).getItem()),
            "source pattern did not preview one Steel Heat Oven");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machine, paid), "paid take did not return the Steel Heat Oven");
        crafting.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{2, 4, 5, 6}) {
            require(crafting.getSlot(slot).getItem().isEmpty(), "unpaid Oven input in slot " + slot);
        }
        require(damage(crafting.getSlot(3).getItem()) > hammerWear && damage(crafting.getSlot(1).getItem()) > wrenchWear,
            "both tools must pay wear");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "spent grid produced another Oven");
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement must spend the crafted machine");

        var machineEntity = MachineBlockEntities.machine(helper, new BlockPos(3, 1, 3));
        // Recipe admission is bound by the machine tick, not by the GameTest clock.
        helper.startSequence().thenWaitUntil(() -> require(machineEntity.observedServerTicks() > 0,
            "waiting for the Steel Heat Oven's first server tick")).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "Steel Heat Oven menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            runSmelt(helper, player, menu, pos, machineEntity, Items.RAW_IRON, () ->
                runSmelt(helper, player, menu, pos, machineEntity, Items.RAW_COPPER, () -> {
                    player.closeContainer();
                    helper.succeed();
                }));
        });
    }

    private static void runSmelt(GameTestHelper helper, ServerPlayer player, BasicProcessingMenu menu,
            BlockPos pos, org.gt6modern.neoforge.machine.MachineBlockEntity host, Item input, Runnable after) {
        var level = helper.getLevel();
        var stack = new ItemStack(input);
        var expected = expectedNative(helper, stack);
        menu.setCarried(stack.copy());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(stack, menu.getSlot(0).getItem()),
            "Oven did not admit the current native smelting input " + stack);
        var bottom = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(bottom != null && bottom.energyType().equals(StarterEnergyTypes.HEAT)
            && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP) == null,
            "source heat must enter the bottom only");
        int[] paid = {0};
        helper.startSequence().thenWaitUntil(() -> {
            if (paid[0] == 16) return;
            // HU packet size is irrelevant: 16 single-unit heat packets pay one processing tick.
            var received = bottom.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, 16), false);
            require(!received.overcharged() && received.acceptedPackets() == 16, "source heat refused");
            paid[0]++;
            require(paid[0] == 16, "paying the 16 source heat ticks");
        }).thenWaitUntil(() -> require(ItemStack.matches(expected, menu.getSlot(12).getItem()),
            "awaiting the live native smelt result")).thenExecute(() -> {
            require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                "Oven failed item or heat accounting");
            menu.clicked(12, 0, ClickType.PICKUP, player);
            require(ItemStack.matches(expected, menu.getCarried()) && menu.getSlot(12).getItem().isEmpty(),
                "expected exactly the current native result");
            require(player.getInventory().add(menu.getCarried().copy()), "fixture inventory could not hold paid output");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(12, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "spent ore produced another output");
            after.run();
        });
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE)
    public void ovenProjectionTracksNativeSmeltingGeneration(GameTestHelper helper) {
        var level = helper.getLevel();
        var manager = level.getRecipeManager();
        var source = List.copyOf(manager.getRecipes());
        var rawIron = new ItemStack(Items.RAW_IRON);
        var rawCopper = new ItemStack(Items.RAW_COPPER);
        var iron = expectedNative(helper, rawIron);
        var copper = expectedNative(helper, rawCopper);
        require(ItemStack.matches(iron, projected(helper, rawIron))
            && ItemStack.matches(copper, projected(helper, rawCopper)), "startup projection differs from native smelting");
        try {
            NativeRecipeEdits.apply(manager, level, List.of(editor -> {
                require(editor.removeCooking(RecipeType.SMELTING, Ingredient.of(Items.RAW_IRON)) > 0,
                    "temporary fixture failed to remove native raw iron");
                B02OvenSmeltingNativeDomain.stage(editor);
            }));
            require(projected(helper, rawIron).isEmpty(), "removed smelting persisted in Oven publication");
            require(ItemStack.matches(copper, projected(helper, rawCopper))
                && ItemStack.matches(copper, expectedNative(helper, rawCopper)), "unrelated copper changed");
        } finally {
            manager.replaceRecipes(source);
            NativeRecipeEdits.apply(manager, level, List.of(B02OvenSmeltingNativeDomain::stage));
        }
        require(ItemStack.matches(iron, expectedNative(helper, rawIron))
            && ItemStack.matches(iron, projected(helper, rawIron)), "restoring native smelting did not restore Oven input");
        helper.succeed();
    }

    private static ItemStack expectedNative(GameTestHelper helper, ItemStack input) {
        var level = helper.getLevel();
        var recipeInput = new SingleRecipeInput(input);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level).orElseThrow()
            .value().assemble(recipeInput, level.registryAccess());
    }

    private static ItemStack projected(GameTestHelper helper, ItemStack stack) {
        var reg = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(stack, reg).orElseThrow();
        return UniversalProcessingRecipeManager.instance().index(reg)
            .findMachineDriven(StarterRecipeMaps.FURNACE, 0, List.of(input), List.of(), 16)
            .map(m -> adapter.toMinecraftOutput(m.recipe().itemOutputs().getFirst(), reg)).orElse(ItemStack.EMPTY);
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
