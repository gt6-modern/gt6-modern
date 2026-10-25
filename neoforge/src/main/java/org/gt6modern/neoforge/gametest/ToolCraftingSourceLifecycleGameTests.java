// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingSourceLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos TABLE = new BlockPos(3, 1, 3);
    private static final ResourceLocation EMPTY_BLUEPRINT = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "standalone_multi_item_random_tools_7010");
    private static final ResourceLocation USED_BLUEPRINT = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "standalone_multi_item_random_tools_7011");

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void shiftClickEncodesTheNineSlotBlueprintWithoutCreatingFreeMaterials(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.table.inventory().setStackInSlot(21, new ItemStack(Items.OAK_LOG));
        fixture.table.inventory().setStackInSlot(30, item(EMPTY_BLUEPRINT));
        ToolCraftingTableMenu menu = open(fixture);
        menu.quickMoveStack(fixture.player, 30);
        require(fixture.table.inventory().getStackInSlot(30).is(item(USED_BLUEPRINT).getItem()),
            "shift-click did not encode the source blueprint identity");
        fixture.table.inventory().setStackInSlot(21, ItemStack.EMPTY);
        menu.broadcastChanges();
        clickOutput(menu, fixture.player);
        require(menu.getCarried().isEmpty(), "blueprint template created crafting output without supplied material");
        fixture.table.inventory().setStackInSlot(35, new ItemStack(Items.OAK_LOG));
        menu.broadcastChanges();
        clickOutput(menu, fixture.player);
        require(menu.getCarried().is(Items.OAK_PLANKS)
            && fixture.table.inventory().getStackInSlot(35).isEmpty(),
            "encoded blueprint did not craft from actual owned storage supply");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void automationHologramsExposeFlushThenSortTheRealGrid(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.table.inventory().setStackInSlot(21, new ItemStack(Items.OAK_LOG));
        ToolCraftingTableMenu menu = open(fixture);
        menu.clicked(34, 0, ClickType.PICKUP, fixture.player);
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
            fixture.pos, Direction.NORTH);
        require(handler != null, "advanced table omitted its source automation item capability");
        int gridView = -1;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).is(Items.OAK_LOG)) { gridView = slot; break; }
        }
        require(gridView >= 0 && handler.extractItem(gridView, 1, false).is(Items.OAK_LOG),
            "flush hologram did not expose the source crafting grid for extraction");
        fixture.table.inventory().setStackInSlot(21, new ItemStack(Items.OAK_LOG));
        menu.clicked(35, 0, ClickType.PICKUP, fixture.player);
        require(fixture.table.inventory().getStackInSlot(21).isEmpty()
            && count(fixture.table, 35, 71, Items.OAK_LOG) == 1,
            "sort hologram did not move the real crafting grid into storage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void containerRemaindersUseAnAdjacentItemCapabilityWithoutDuplication(GameTestHelper helper) {
        Fixture fixture = place(helper);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.CHEST);
        fixture.table.inventory().setStackInSlot(30, blueprint(helper, List.of(
            new ItemStack(Items.HONEY_BOTTLE), new ItemStack(Items.HONEY_BOTTLE), ItemStack.EMPTY,
            new ItemStack(Items.HONEY_BOTTLE), new ItemStack(Items.HONEY_BOTTLE), ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)));
        for (int slot = 0; slot <= 70; slot++) {
            if (slot <= 20 || slot >= 35) fixture.table.inventory().setStackInSlot(slot, new ItemStack(Items.STONE, 64));
        }
        for (int slot = 35; slot < 39; slot++) fixture.table.inventory().setStackInSlot(slot,
            new ItemStack(Items.HONEY_BOTTLE, 2));
        for (int slot = 0; slot < fixture.player.getInventory().items.size(); slot++)
            fixture.player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        ToolCraftingTableMenu menu = open(fixture);
        menu.broadcastChanges();
        clickOutput(menu, fixture.player);
        var chest = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
            helper.absolutePos(new BlockPos(3, 1, 2)), Direction.SOUTH);
        require(menu.getCarried().is(Items.HONEY_BLOCK) && chest != null
            && count(chest, Items.GLASS_BOTTLE) == 4
            && count(fixture.table, 35, 39, Items.HONEY_BOTTLE) == 4,
            "adjacent item remainder route lost, duplicated, or consumed the wrong source stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void adjacentFluidCapabilityRefillsTheSourceWaterBucketAtomically(GameTestHelper helper) {
        Fixture fixture = place(helper);
        BlockPos drumRelative = new BlockPos(3, 1, 2);
        helper.setBlock(drumRelative, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32102")).get().defaultBlockState());
        fixture.table.inventory().setStackInSlot(30, blueprint(helper, List.of(
            new ItemStack(Items.WATER_BUCKET), ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)));
        fixture.table.inventory().setStackInSlot(35, new ItemStack(Items.WATER_BUCKET));
        var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
            helper.absolutePos(drumRelative), Direction.SOUTH);
        FluidStack water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
        require(tank != null && tank.fill(water, IFluidHandler.FluidAction.EXECUTE) == 1000,
            "adjacent fixture did not accept one source water unit");
        var recipes = helper.getLevel().getRecipeManager();
        var original = List.copyOf(recipes.getRecipes());
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.add(Ingredient.of(Items.WATER_BUCKET));
        var scoped = new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("gt6modern", "e04_test_water_refill"),
            new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(Items.CLAY), ingredients));
        var withScoped = new java.util.ArrayList<RecipeHolder<?>>(original);
        withScoped.add(scoped);
        recipes.replaceRecipes(withScoped);
        try {
            ToolCraftingTableMenu menu = open(fixture);
            menu.broadcastChanges();
            clickOutput(menu, fixture.player);
            require(menu.getCarried().is(Items.CLAY)
                && fixture.table.inventory().getStackInSlot(35).is(Items.WATER_BUCKET)
                && tank.getFluidInTank(0).isEmpty(),
                "adjacent fluid refill did not preserve the filled source container exactly once");
            helper.succeed();
        } finally {
            recipes.replaceRecipes(original);
        }
    }

    private static Fixture place(GameTestHelper helper) {
        helper.setBlock(TABLE, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
        BlockPos pos = helper.absolutePos(TABLE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(pos, player, (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos));
    }

    private static ToolCraftingTableMenu open(Fixture fixture) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.player.serverLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(fixture.pos).add(0, .5, 0),
                Direction.UP, fixture.pos, false));
        return (ToolCraftingTableMenu) fixture.player.containerMenu;
    }

    private static void clickOutput(ToolCraftingTableMenu menu, net.minecraft.server.level.ServerPlayer player) {
        menu.broadcastChanges();
        menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
    }

    private static ItemStack blueprint(GameTestHelper helper, List<ItemStack> grid) {
        ItemStack blueprint = item(USED_BLUEPRINT);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        for (int slot = 0; slot < 9; slot++) {
            if (!grid.get(slot).isEmpty()) data.put("slot_" + slot,
                grid.get(slot).copyWithCount(1).save(helper.getLevel().registryAccess()));
        }
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_crafting_blueprint", data);
        blueprint.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return blueprint;
    }

    private static ItemStack item(ResourceLocation id) { return new ItemStack(BuiltInRegistries.ITEM.get(id)); }
    private static long count(ToolCraftingTableBlockEntity table, int from, int to, net.minecraft.world.item.Item item) {
        long total = 0;
        for (int slot = from; slot < to; slot++) if (table.inventory().getStackInSlot(slot).is(item))
            total += table.inventory().getStackInSlot(slot).getCount();
        return total;
    }
    private static long count(net.neoforged.neoforge.items.IItemHandler handler, net.minecraft.world.item.Item item) {
        long total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) if (handler.getStackInSlot(slot).is(item))
            total += handler.getStackInSlot(slot).getCount();
        return total;
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    private record Fixture(BlockPos pos, net.minecraft.server.level.ServerPlayer player,
        ToolCraftingTableBlockEntity table) { }
}
