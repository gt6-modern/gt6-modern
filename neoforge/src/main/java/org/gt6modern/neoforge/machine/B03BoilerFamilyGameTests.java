// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Paid crafting from supplied upstream plates/tools does not prove their survival acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03BoilerFamilyGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] IDS = {1200, 1201, 1202, 1210, 1211, 1203, 1204, 1205, 1206, 1209, 1207, 1208, 1212};
    private static final String[] MATERIALS = {"lead", "bismuth", "bronze", "arsenic_copper", "arsenic_bronze",
        "invar", "steel", "chromium", "titanium", "netherite", "tungsten", "tungstensteel", "ultimet"};

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void all26BoilersPayFivePlatesAndBothToolsThroughTake(GameTestHelper helper) {
        var player = player(helper);
        var menu = bench(helper, player);
        for (int strong = 0; strong < 2; strong++) {
            for (int i = 0; i < IDS.length; i++) take(menu, player, IDS[i] + strong * 50, MATERIALS[i]);
        }
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 26000)
    public static void craftedOrdinaryLeadNaturallyPowersTurbineAndReloads(GameTestHelper helper) {
        naturalChain(helper, 1200);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 26000)
    public static void craftedStrongLeadNaturallyPowersTurbineAndReloads(GameTestHelper helper) {
        naturalChain(helper, 1250);
    }

    private static void naturalChain(GameTestHelper helper, int id) {
        var level = helper.getLevel();
        var player = player(helper);
        var pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var boiler = placePaid(helper, player, pos, take(bench(helper, player), player, id, "lead"));
        boiler.attachments().install(AttachmentSide.EAST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        var boxPos = pos.below();
        level.setBlockAndUpdate(boxPos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/burning_box_generator/1102")).get().defaultBlockState());
        var box = (MachineBlockEntity) level.getBlockEntity(boxPos);
        var front = box.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        level.setBlockAndUpdate(boxPos.relative(front), Blocks.AIR.defaultBlockState());
        var worker = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(boxPos.getCenter(), front, boxPos, false);
        var block = (MachineBlock) box.getBlockState().getBlock();
        worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 32));
        block.useItemOn(worker.getMainHandItem(), box.getBlockState(), level, boxPos, worker, InteractionHand.MAIN_HAND, hit);
        require(worker.getMainHandItem().isEmpty() && box.survivalSteam().box.snapshot().fuelCount() == 32, "coal insertion unpaid");
        worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        block.useItemOn(worker.getMainHandItem(), box.getBlockState(), level, boxPos, worker, InteractionHand.MAIN_HAND, hit);
        require(box.survivalSteam().box.snapshot().burning(), "coal ignition failed");
        level.setBlockAndUpdate(pos.above(), Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/energy_converter/1512")).get().defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.UP));
        var turbine = (SteamTurbineBlockEntity) level.getBlockEntity(pos.above());
        fill(helper, pos, 4000);
        var sequence = helper.startSequence();
        if (id >= 1250) {
            sequence.thenWaitUntil(() -> require(boiler.survivalSteam().boiler.snapshot().water() <= 2000, "waiting for paid water consumption"))
                .thenExecute(() -> fill(helper, pos, 2000));
        }
        final long[] consumedBeforeReload = {0};
        final int[] waterBeforeReload = {0};
        sequence.thenWaitUntil(() -> require(turbine.consumedSteam() > 0, "waiting for natural coal/heat/water/steam chain"))
            .thenExecute(() -> {
                require(box.survivalSteam().box.snapshot().fuelCount() < 32, "coal was not burned");
                require(boiler.survivalSteam().boiler.snapshot().water() < 4000, "water was not consumed");
                require(boiler.survivalSteam().boiler.legacyId() == id, "placed identity changed");
                consumedBeforeReload[0] = turbine.consumedSteam();
                var expected = boiler.survivalSteam().boiler.snapshot();
                waterBeforeReload[0] = expected.water();
                var cover = boiler.attachments().attachment(AttachmentSide.EAST);
                var saved = boiler.saveWithoutMetadata(level.registryAccess());
                // NBT reconstruction in the same running server, not a chunk eviction or process restart.
                level.removeBlockEntity(pos);
                var restored = new MachineBlockEntity(pos, boiler.getBlockState());
                restored.loadAdditional(saved, level.registryAccess());
                level.setBlockEntity(restored);
                require(!restored.hasUnreadableSurvivalSteamState(), "own saved boiler rejected");
                require(expected.equals(restored.survivalSteam().boiler.snapshot()), "boiler state changed on NBT reconstruction");
                require(cover.isPresent() && cover.equals(restored.attachments().attachment(AttachmentSide.EAST)), "cover lost on NBT reconstruction");
            })
            .thenWaitUntil(() -> {
                var current = (MachineBlockEntity) level.getBlockEntity(pos);
                require(current != null && current != boiler
                    && current.survivalSteam().boiler.snapshot().water() < waterBeforeReload[0]
                    && turbine.consumedSteam() > consumedBeforeReload[0] + 1000,
                    "waiting for continued natural conversion and consumption after reconstruction");
            })
            .thenSucceed();
        // No manual serverTick calls or seeded heat/steam: all conversion and transfer above use world ticks.
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "boiler_family_hazard")
    public static void restoredOrdinaryFullPressureRemovesHost(GameTestHelper helper) { restoredHazard(helper, 1200); }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "boiler_family_hazard")
    public static void restoredStrongFullPressureRemovesHost(GameTestHelper helper) { restoredHazard(helper, 1250); }

    private static void restoredHazard(GameTestHelper helper, int id) {
        var player = player(helper);
        var pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var host = placePaid(helper, player, pos, take(bench(helper, player), player, id, "lead"));
        var level = helper.getLevel();
        var saved = host.saveWithoutMetadata(level.registryAccess());
        // Deliberately restored hazard fixture; unlike naturalChain this is not earned pressure.
        saved.getCompound("gt6modern_machine").getCompound("survival_steam")
            .putLong("steam", host.survivalSteam().boiler.capacity());
        level.removeBlockEntity(pos);
        var restored = new MachineBlockEntity(pos, host.getBlockState());
        restored.loadAdditional(saved, level.registryAccess());
        level.setBlockEntity(restored);
        require(!restored.hasUnreadableSurvivalSteamState() && restored.survivalSteam().boiler.explosive(), "full-pressure restore rejected");
        helper.startSequence().thenWaitUntil(() -> require(level.getBlockEntity(pos) == null && level.isEmptyBlock(pos),
            "restored full-pressure boiler survived natural tick")).thenSucceed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        return player;
    }

    private static CraftingMenu bench(GameTestHelper helper, ServerPlayer player) {
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.CRAFTING_TABLE);
        player.setPos(pos.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof CraftingMenu, "real survival workbench did not open");
        return (CraftingMenu) player.containerMenu;
    }

    private static ItemStack take(CraftingMenu menu, ServerPlayer player, int id, String material) {
        var plate = MaterialFormStacks.create(MaterialId.gt6Modern(material), id < 1250 ? "plate_double" : "plate_dense", 1);
        var grid = List.of(ItemStack.EMPTY, plate.copy(), ItemStack.EMPTY, plate.copy(), tool(player, "iron_wrench"),
            plate.copy(), plate.copy(), tool(player, "iron_hardhammer"), plate.copy());
        var before = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 9; slot++) {
            before.add(grid.get(slot).copy());
            menu.getSlot(slot + 1).set(grid.get(slot));
        }
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/boiler_tank/" + id));
        require(menu.getSlot(0).getItem().is(item), "boiler preview missing: " + id);
        for (int slot = 0; slot < 9; slot++) require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "preview spent input");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var output = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        require(output.is(item) && output.getCount() == 1, "wrong paid boiler output");
        for (int slot = 0; slot < 9; slot++) {
            var remaining = menu.getSlot(slot + 1).getItem();
            if (slot == 4 || slot == 7) {
                var state = ToolItemStateAdapter.read(remaining).orElseThrow();
                require(remaining.is(before.get(slot).getItem()) && remaining.getCount() == 1
                    && state.damage() == (slot == 4 ? 800 : 400), "wrong wrench/hammer wear");
            } else require(remaining.isEmpty(), "plate not consumed");
        }
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "free repeated TAKE");
        for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ItemStack.EMPTY);
        System.out.println("B03_BOILER_WORKBENCH id=" + id + " material=" + material + " result=PASS");
        return output;
    }

    private static ItemStack tool(ServerPlayer player, String name) {
        var level = player.serverLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static MachineBlockEntity placePaid(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack paid) {
        player.closeContainer();
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.east().getCenter(), Direction.WEST, pos.east(), false);
        require(((BlockItem) paid.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit))
            .consumesAction() && paid.isEmpty(), "crafted boiler placement unpaid");
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "placed boiler host missing");
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static void fill(GameTestHelper helper, BlockPos pos, int amount) {
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
        require(handler != null && handler.fill(new FluidStack(Fluids.WATER, amount), FluidAction.EXECUTE) == amount, "water transfer incomplete");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
