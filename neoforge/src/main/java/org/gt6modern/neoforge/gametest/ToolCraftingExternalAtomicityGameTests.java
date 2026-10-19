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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingExternalAtomicityGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation USED_BLUEPRINT = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "standalone_multi_item_random_tools_7011");

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void twoFluidInputsUseOneExternalRefillAndOneOwnedContainerWithoutLoss(GameTestHelper helper) {
        Fixture fixture = place(helper);
        BlockPos tankRelative = new BlockPos(3, 1, 2);
        helper.setBlock(tankRelative, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32102")).get().defaultBlockState());
        fixture.table.inventory().setStackInSlot(30, blueprint(helper, Items.WATER_BUCKET, Items.WATER_BUCKET));
        fixture.table.inventory().setStackInSlot(35, new ItemStack(Items.WATER_BUCKET));
        fixture.table.inventory().setStackInSlot(36, new ItemStack(Items.WATER_BUCKET));
        blockFallbackCapacity(fixture);
        IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
            helper.absolutePos(tankRelative), Direction.SOUTH);
        FluidStack water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
        require(tank != null && tank.fill(water, IFluidHandler.FluidAction.EXECUTE) == 1000,
            "atomic fluid fixture did not accept one water bucket");
        withRecipe(helper, "two_water", Items.WATER_BUCKET, Items.WATER_BUCKET, () -> {
            ToolCraftingTableMenu menu = open(fixture);
            menu.broadcastChanges();
            menu.clickMenuButton(fixture.player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            ItemStack first = fixture.table.inventory().getStackInSlot(35);
            ItemStack second = fixture.table.inventory().getStackInSlot(36);
            require(menu.getCarried().is(Items.CLAY)
                && ((first.is(Items.WATER_BUCKET) && second.is(Items.BUCKET))
                    || (first.is(Items.BUCKET) && second.is(Items.WATER_BUCKET)))
                && tank.getFluidInTank(0).isEmpty(),
                "multi-container craft did not conserve its external refill and owned container fallback");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void twoRemaindersDoNotPartiallyFillOneAvailableExternalSlot(GameTestHelper helper) {
        Fixture fixture = place(helper);
        BlockPos chestRelative = new BlockPos(3, 1, 2);
        helper.setBlock(chestRelative, Blocks.CHEST);
        fixture.table.inventory().setStackInSlot(30, blueprint(helper, Items.HONEY_BOTTLE, Items.HONEY_BOTTLE));
        fixture.table.inventory().setStackInSlot(35, new ItemStack(Items.HONEY_BOTTLE, 3));
        fixture.table.inventory().setStackInSlot(36, new ItemStack(Items.HONEY_BOTTLE, 3));
        blockFallbackCapacity(fixture);
        IItemHandler chest = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
            helper.absolutePos(chestRelative), Direction.SOUTH);
        require(chest != null && chest.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 63), false).isEmpty(),
            "atomic item fixture did not prepare its single remainder space");
        for (int slot = 1; slot < chest.getSlots(); slot++) {
            require(chest.insertItem(slot, new ItemStack(Items.STONE, 64), false).isEmpty(),
                "atomic item fixture did not block external slot " + slot);
        }
        withRecipe(helper, "two_honey", Items.HONEY_BOTTLE, Items.HONEY_BOTTLE, () -> {
            ToolCraftingTableMenu menu = open(fixture);
            menu.broadcastChanges();
            menu.clickMenuButton(fixture.player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            require(menu.getCarried().isEmpty()
                && fixture.table.inventory().getStackInSlot(35).is(Items.HONEY_BOTTLE)
                && fixture.table.inventory().getStackInSlot(35).getCount() == 3
                && fixture.table.inventory().getStackInSlot(36).is(Items.HONEY_BOTTLE)
                && fixture.table.inventory().getStackInSlot(36).getCount() == 3
                && chest.getStackInSlot(0).getCount() == 63,
                "failed multi-remainder preflight changed state: cursor=" + menu.getCarried()
                    + ", source35=" + fixture.table.inventory().getStackInSlot(35)
                    + ", source36=" + fixture.table.inventory().getStackInSlot(36)
                    + ", chest0=" + chest.getStackInSlot(0));
        });
        helper.succeed();
    }

    private static void withRecipe(GameTestHelper helper, String path,
        net.minecraft.world.item.Item first, net.minecraft.world.item.Item second, Runnable action) {
        var recipes = helper.getLevel().getRecipeManager();
        var original = List.copyOf(recipes.getRecipes());
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.add(Ingredient.of(first));
        ingredients.add(Ingredient.of(second));
        var scoped = new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("gt6modern", "e04_atomic_" + path),
            new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(Items.CLAY), ingredients));
        var replaced = new java.util.ArrayList<RecipeHolder<?>>(original);
        replaced.add(scoped);
        recipes.replaceRecipes(replaced);
        try { action.run(); } finally { recipes.replaceRecipes(original); }
    }

    private static Fixture place(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(pos, player, (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos));
    }

    private static ToolCraftingTableMenu open(Fixture fixture) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.player.serverLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(fixture.pos).add(0, .5, 0),
                Direction.UP, fixture.pos, false));
        return (ToolCraftingTableMenu) fixture.player.containerMenu;
    }

    private static void blockFallbackCapacity(Fixture fixture) {
        for (int slot = 0; slot <= 20; slot++) {
            fixture.table.inventory().setStackInSlot(slot, new ItemStack(Items.STONE, 64));
        }
        for (int slot = 37; slot <= 70; slot++) {
            fixture.table.inventory().setStackInSlot(slot, new ItemStack(Items.STONE, 64));
        }
        for (int slot = 0; slot < fixture.player.getInventory().items.size(); slot++) {
            fixture.player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        }
    }

    private static ItemStack blueprint(GameTestHelper helper, net.minecraft.world.item.Item first,
        net.minecraft.world.item.Item second) {
        ItemStack blueprint = new ItemStack(BuiltInRegistries.ITEM.get(USED_BLUEPRINT));
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.put("slot_0", new ItemStack(first).save(helper.getLevel().registryAccess()));
        data.put("slot_1", new ItemStack(second).save(helper.getLevel().registryAccess()));
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_crafting_blueprint", data);
        blueprint.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return blueprint;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(BlockPos pos, net.minecraft.server.level.ServerPlayer player,
        ToolCraftingTableBlockEntity table) { }
}
