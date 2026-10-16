// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;

import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.item.MaterialFormStacks;

import java.util.Optional;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04FluidPipelineAcquisitionGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private record PipeCase(String name, String pipeId, String resultId, int meta) {}

    private static MaterialId mat(String path) {
        return MaterialId.gt6Modern(path);
    }

    private static ItemStack item(String id) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (it == null || it == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("missing item " + id);
        }
        return new ItemStack(it);
    }

    private static ItemStack wrench() {
        ItemStack wrench = item("gt6modern:standalone_tool_wrench");
        ToolItemStateAdapter.write(wrench, new ToolItemState(
                1, mat("steel"), mat("spruce"),
                100_000, 5_000, 0, 0, 0, "default"));
        wrench.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("pipeline wrench"));
        return wrench;
    }

    private static void setGridSlot(CraftingMenu menu, int gridIndex, ItemStack stack) {
        menu.getSlot(gridIndex + 1).set(stack);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_fluid_pipeline_acquisition")
    public void longDistanceSegmentsFromRealCrafting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos tableAbs = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos anchorAbs = helper.absolutePos(new BlockPos(3, 1, 4));
        level.setBlockAndUpdate(anchorAbs, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());

        PipeCase[] cases = new PipeCase[]{
                new PipeCase("stainless_steel", "gt6modern:transport/fluid_pipe/26162",
                        "gt6modern:long_distance_fluid_pipeline/stainless_steel", 26162),
                new PipeCase("tungsten", "gt6modern:transport/fluid_pipe/26202",
                        "gt6modern:long_distance_fluid_pipeline/tungsten", 26202),
                new PipeCase("adamantium", "gt6modern:transport/fluid_pipe/26302",
                        "gt6modern:long_distance_fluid_pipeline/adamantium", 26302),
                new PipeCase("draconium", "gt6modern:transport/fluid_pipe/26382",
                        "gt6modern:long_distance_fluid_pipeline/draconium", 26382),
        };

        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        level.setBlockAndUpdate(tableAbs, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(Vec3.atCenterOf(tableAbs).add(0, 0.5, 0));
        CraftingMenu menu = new CraftingMenu(0, player.getInventory(),
                ContainerLevelAccess.create(level, tableAbs));
        player.containerMenu = menu;

        try {
            for (PipeCase c : cases) {
                Optional<RecipeHolder<?>> holderOpt = level.getRecipeManager().byKey(
                        ResourceLocation.parse("gt6modern:fluid_pipeline/" + c.name()));
                if (holderOpt.isEmpty()) {
                    throw new IllegalStateException("missing recipe for " + c.name());
                }

                String resultId = c.resultId();
                ItemStack pipe = item(c.pipeId());
                ItemStack expected = item(resultId);
                expected.setCount(1);

                // fill grid: four plastic plates at 0/2/6/8, four pipes at 1/3/5/7, wrench at 4
                setGridSlot(menu, 0, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 1, pipe.copy());
                setGridSlot(menu, 2, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 3, pipe.copy());
                setGridSlot(menu, 4, wrench());
                setGridSlot(menu, 5, pipe.copy());
                setGridSlot(menu, 6, MaterialFormStacks.create(mat("plastic"), "plate", 1));
                setGridSlot(menu, 7, pipe.copy());
                setGridSlot(menu, 8, MaterialFormStacks.create(mat("plastic"), "plate", 1));

                // negative: last corner copper plate => result empty
                setGridSlot(menu, 8, MaterialFormStacks.create(mat("copper"), "plate", 1));
                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack negResult = menu.getSlot(0).getItem();
                if (!negResult.isEmpty()) {
                    throw new IllegalStateException("expected empty result for copper corner in " + c.name());
                }
                // restore plastic at corner
                setGridSlot(menu, 8, MaterialFormStacks.create(mat("plastic"), "plate", 1));

                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack carried = menu.getCarried();
                if (carried.isEmpty() || carried.getCount() != 1) {
                    throw new IllegalStateException("expected result x1 in " + c.name());
                }
                if (!ItemStack.isSameItemSameComponents(carried, expected)) {
                    throw new IllegalStateException("unexpected result item in " + c.name());
                }


                // verify consumption: slots 1..9 minus center
                for (int gridIndex = 0; gridIndex < 9; gridIndex++) {
                    if (gridIndex == 4) {
                        continue;
                    }
                    if (!menu.getSlot(gridIndex + 1).getItem().isEmpty()) {
                        throw new IllegalStateException(
                                "expected empty consumption slot " + gridIndex + " in " + c.name());
                    }
                }

                ItemStack center = menu.getSlot(5).getItem();
                if (center.isEmpty() || !center.is(wrench().getItem())) {
                    throw new IllegalStateException("wrench missing after craft in " + c.name());
                }
                String wrenchName = center.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME).getString();
                if (!wrenchName.equals("pipeline wrench")) {
                    throw new IllegalStateException("custom name not preserved in " + c.name());
                }
                long dmg = ToolItemStateAdapter.read(center).orElseThrow().damage();
                if (dmg != 5800) {
                    throw new IllegalStateException("unexpected wrench damage " + dmg + " in " + c.name());
                }

                // move carried out of menu, ensure no duplication
                ItemStack crafted = carried;
                menu.setCarried(ItemStack.EMPTY);
                if (!menu.getCarried().isEmpty()) {
                    throw new IllegalStateException("carried not cleared in " + c.name());
                }

                // place using real UseOnContext
                player.setItemInHand(InteractionHand.MAIN_HAND, crafted);
                BlockHitResult hit = new BlockHitResult(
                        Vec3.atCenterOf(anchorAbs).add(0, 0.5, 0),
                        Direction.UP, anchorAbs, false);
                boolean consumed = crafted.useOn(new UseOnContext(
                        player, InteractionHand.MAIN_HAND, hit)).consumesAction();
                if (!consumed) {
                    throw new IllegalStateException("placement not consumed in " + c.name());
                }
                if (!player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
                    throw new IllegalStateException("hand not empty after placement in " + c.name());
                }

                BlockPos placedAbs = anchorAbs.above();
                Block placedBlock = level.getBlockState(placedAbs).getBlock();
                ResourceLocation placedId = BuiltInRegistries.BLOCK.getKey(placedBlock);
                if (!placedId.toString().equals(resultId)) {
                    throw new IllegalStateException(
                            "placed block id " + placedId + " != " + resultId + " in " + c.name());
                }

                // real loot drop
                level.destroyBlock(placedAbs, true, player);
                Item expectedDrop = expected.getItem();
                AABB box = new AABB(placedAbs).inflate(1);
                long matched = level.getEntitiesOfClass(ItemEntity.class, box,
                        e -> e.getItem().is(expectedDrop)).stream().mapToInt(e -> e.getItem().getCount()).sum();
                if (matched != 1) {
                    throw new IllegalStateException("expected 1 drop, got " + matched + " in " + c.name());
                }
                level.destroyBlock(placedAbs, true, player); // now AIR, must not re-drop
                long matchedAfter = level.getEntitiesOfClass(ItemEntity.class, box,
                        e -> e.getItem().is(expectedDrop)).stream().mapToInt(e -> e.getItem().getCount()).sum();
                if (matchedAfter != 1) {
                    throw new IllegalStateException("drop count changed on AIR destroy in " + c.name());
                }
                for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box,
                        e -> e.getItem().is(expectedDrop))) {
                    e.discard();
                }

                // clear remaining grid for next case
                for (int gridIndex = 0; gridIndex < 9; gridIndex++) {
                    menu.getSlot(gridIndex + 1).set(ItemStack.EMPTY);
                }
            }
        } finally {
            player.closeContainer();
            player.containerMenu = player.inventoryMenu;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_fluid_pipeline_acquisition")
    public void fluidTankCraftWithoutTool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos tableAbs = helper.absolutePos(new BlockPos(2, 1, 2));

        String recipeKey = "gt6modern:fluid_pipeline/endpoint_10061";
        Optional<RecipeHolder<?>> holderOpt =
                level.getRecipeManager().byKey(ResourceLocation.parse(recipeKey));
        if (holderOpt.isEmpty()) {
            throw new IllegalStateException("missing recipe " + recipeKey);
        }

        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        level.setBlockAndUpdate(tableAbs, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(Vec3.atCenterOf(tableAbs).add(0, 0.5, 0));
        CraftingMenu menu = new CraftingMenu(0, player.getInventory(),
                ContainerLevelAccess.create(level, tableAbs));
        player.containerMenu = menu;

        try {
            ItemStack pipe = item("gt6modern:transport/fluid_pipe/26202");
            ItemStack casing = MaterialFormStacks.create(mat("tungsten"), "casing_machine", 1);

            // 9x9 style grid: use layout matching acquisition recipe packing
            setGridSlot(menu, 0, MaterialFormStacks.create(mat("plastic"), "plate", 1));
            setGridSlot(menu, 1, pipe.copy());
            setGridSlot(menu, 2, MaterialFormStacks.create(mat("plastic"), "plate", 1));
            setGridSlot(menu, 3, pipe.copy());
            setGridSlot(menu, 4, casing.copy());
            setGridSlot(menu, 5, pipe.copy());
            setGridSlot(menu, 6, MaterialFormStacks.create(mat("plastic"), "plate", 1));
            setGridSlot(menu, 7, pipe.copy());
            setGridSlot(menu, 8, MaterialFormStacks.create(mat("plastic"), "plate", 1));

            menu.clicked(0, 0, ClickType.PICKUP, player);
            ItemStack carried = menu.getCarried();
            if (carried.isEmpty() || carried.getCount() != 1) {
                throw new IllegalStateException("expected fluid_tank result x1");
            }
            ItemStack expected = item("gt6modern:machine/fluid_tank/10061");
            expected.setCount(1);
            if (!ItemStack.isSameItemSameComponents(carried, expected)) {
                throw new IllegalStateException("unexpected fluid_tank result");
            }

            for (int gridIndex = 0; gridIndex < 9; gridIndex++) {
                if (!menu.getSlot(gridIndex + 1).getItem().isEmpty()) {
                    throw new IllegalStateException(
                            "expected all slots consumed, slot " + gridIndex + " not empty");
                }
            }

            menu.setCarried(ItemStack.EMPTY);
            if (!menu.getCarried().isEmpty()) {
                throw new IllegalStateException("carried not cleared");
            }
        } finally {
            player.closeContainer();
            player.containerMenu = player.inventoryMenu;
        }
        helper.succeed();
    }
}
