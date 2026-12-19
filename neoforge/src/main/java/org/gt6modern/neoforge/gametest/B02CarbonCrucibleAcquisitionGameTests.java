// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CarbonCrucibleAcquisitionGameTests {
    private static final int BUCKET_MB = 1000;
    private static final int INGOTS = 7; // Seven whole material units yield 1008 mB.
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final long BUCKET_UNITS = (BUCKET_MB * U + 143) / 144;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 420)
    public void craftPlaceAndMeltTinInCarbonCrucible(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var cruciblePos = craftAndPlaceCrucible(helper, player);
        require(level.getBlockEntity(cruciblePos) instanceof ToolSmelteryBlockEntity, "missing actual crucible");
        var crucible = (ToolSmelteryBlockEntity) level.getBlockEntity(cruciblePos);
        require(tinUnits(thermal(helper, crucible)) == 0, "fixture must begin with no tin in the crucible");
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, cruciblePos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "missing crucible source heat face");
        var solid = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("tin"), "ingot", INGOTS).orElseThrow();
        var ingots = new ItemStackRecipeAdapter().toMinecraftOutput(solid, level.registryAccess());
        player.setItemInHand(InteractionHand.MAIN_HAND, ingots);
        player.setPos(cruciblePos.getCenter().add(0, 1, 1));
        var dropped = player.drop(player.getMainHandItem().split(INGOTS), false);
        require(dropped != null && player.getMainHandItem().isEmpty(), "could not drop the actual solid input");
        var opening = cruciblePos.getCenter().add(0, .4, 0);
        dropped.setPos(opening.x, opening.y, opening.z);
        dropped.setDeltaMovement(Vec3.ZERO);

        helper.startSequence().thenWaitUntil(() -> require(!dropped.isAlive()
            && tinUnits(thermal(helper, crucible)) == INGOTS * U, "awaiting conversion of seven dropped solid ingots"))
            .thenExecute(() -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                clickTop(player, cruciblePos);
                require(player.getMainHandItem().is(Items.BUCKET)
                    && tinUnits(thermal(helper, crucible)) == INGOTS * U, "cold solid completed a molten transfer");
            }).thenWaitUntil(() -> {
                long temperature = thermal(helper, crucible).getLong("temperature");
                if (temperature >= 505) return;
                var accepted = heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 250, 1), false);
                require(accepted.acceptedPackets() == 1 && !accepted.overcharged(), "source rejected test heat");
                require(false, "awaiting actual tin melt temperature; current " + temperature);
            }).thenIdle(1).thenExecute(() -> {
                clickTop(player, cruciblePos);
                var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:molten_tin"));
                var held = FluidUtil.getFluidHandler(player.getMainHandItem()).orElseThrow()
                    .drain(BUCKET_MB, IFluidHandler.FluidAction.SIMULATE);
                require(held.getFluid() == fluid && held.getAmount() == BUCKET_MB,
                    "player container did not receive one bucket of actual molten tin");
                require(tinUnits(thermal(helper, crucible)) == INGOTS * U - BUCKET_UNITS,
                    "crucible did not debit the exact bucket volume");

                // Keep the first actual filled container, then try a fresh empty one.
                player.getInventory().setItem(9, player.getMainHandItem());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                clickTop(player, cruciblePos);
                require(player.getMainHandItem().is(Items.BUCKET)
                    && tinUnits(thermal(helper, crucible)) == INGOTS * U - BUCKET_UNITS,
                    "the remainder should not fill a second bucket or debit tin");
            }).thenSucceed();
    }

    private static BlockPos craftAndPlaceCrucible(GameTestHelper helper, ServerPlayer player) {
        var level = helper.getLevel();
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        clickTop(player, table);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        var hammer = tool(helper, "iron_hardhammer");
        var chisel = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_chisel")));
        ToolItemStateAdapter.write(chisel, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        var plate = plate(helper, "graphene");
        var grid = List.of(plate, hammer, plate, plate, chisel, plate, plate, plate, plate);
        for (int i = 0; i < grid.size(); i++) menu.getSlot(i + 1).set(grid.get(i).copy());
        menu.getSlot(1).set(plate(helper, "tungsten"));
        requireRejectedTake(menu, player, "a tungsten plate must not replace a graphene plate");
        menu.getSlot(1).set(plate.copy());
        menu.getSlot(5).set(tool(helper, "iron_wrench"));
        requireRejectedTake(menu, player, "a wrench must not replace the hand chisel");
        menu.getSlot(5).set(ItemStack.EMPTY);
        requireRejectedTake(menu, player, "missing chisel must not preview or pay out");
        menu.getSlot(5).set(chisel.copy());
        var expected = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1019")));
        require(!expected.isEmpty() && ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "source pattern did not preview one 1019");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var paid = menu.getCarried();
        require(ItemStack.matches(expected, paid), "paid take did not produce exactly one 1019");
        menu.setCarried(ItemStack.EMPTY);
        for (int slot : new int[]{1, 3, 4, 6, 7, 8, 9}) {
            require(menu.getSlot(slot).getItem().isEmpty(), "plate was not debited in slot " + slot);
        }
        require(wear(menu.getSlot(2).getItem()) > wear(hammer) && wear(menu.getSlot(5).getItem()) > wear(chisel),
            "tools must pay wear");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "spent grid yielded another crucible");
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(1, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "player must place and spend the crafted crucible");
        return pos;
    }

    private static ItemStack plate(GameTestHelper helper, String material) {
        var source = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), "plate", 1).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(source, helper.getLevel().registryAccess());
    }

    private static ItemStack tool(GameTestHelper helper, String tool) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + tool))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long wear(ItemStack stack) {
        return ToolItemStateAdapter.read(stack).orElseThrow().damage();
    }

    private static void requireRejectedTake(CraftingMenu menu, ServerPlayer player, String message) {
        require(menu.getSlot(0).getItem().isEmpty(), message);
        var original = java.util.stream.IntStream.rangeClosed(1, 9)
            .mapToObj(slot -> menu.getSlot(slot).getItem().copy()).toList();
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), message);
        for (int slot = 1; slot <= 9; slot++) {
            require(ItemStack.matches(original.get(slot - 1), menu.getSlot(slot).getItem()),
                "invalid craft changed input slot " + slot);
        }
    }

    private static CompoundTag thermal(GameTestHelper helper, ToolSmelteryBlockEntity crucible) {
        return crucible.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal");
    }

    private static long tinUnits(CompoundTag thermal) {
        var contents = thermal.getList("contents", Tag.TAG_COMPOUND);
        if (contents.isEmpty()) return 0;
        require(contents.size() == 1 && contents.getCompound(0).getString("material").equals("gt6modern:tin"),
            "unexpected material in the tin-only crucible");
        return contents.getCompound(0).getLong("amount");
    }

    private static void clickTop(net.minecraft.server.level.ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
