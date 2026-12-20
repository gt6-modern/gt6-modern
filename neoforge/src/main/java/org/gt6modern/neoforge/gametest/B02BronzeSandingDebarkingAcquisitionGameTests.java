// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import java.util.Set;
import java.util.stream.IntStream;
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
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeSandingDebarkingAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void craftPlaceAndSharpenCopperWithBronzeSander(GameTestHelper helper) {
        var small = bronze("gear_gt_small");
        var grid = List.of(small, bronze("gear_gt"), small, new ItemStack(Items.SANDSTONE),
            new ItemStack(Items.RED_SANDSTONE), new ItemStack(Items.CHISELED_SANDSTONE),
            tool(helper, "iron_wrench"), bronze("casing_machine_double"), tool(helper, "iron_hardhammer"));
        craftPlaceAndProcess(helper, 20511, grid, Set.of(7, 9), Set.of(), 4, new ItemStack(Items.SAND),
            material("copper", "ingot", 1), List.of(material("copper", "stick", 1),
                material("copper", "dust_small", 2)), "sharpening", false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void craftPlaceAndDebarkCherryWithBronzePressureWasher(GameTestHelper helper) {
        var reg = helper.getLevel().registryAccess();
        var pipe = new ItemStackRecipeAdapter().toMinecraftOutput(CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("stainless_steel"), "pipe_small", 1).orElseThrow(), reg);
        var small = bronze("gear_gt_small");
        var grid = List.of(material("stainless_steel", "rotor", 1), pipe, small,
            tool(helper, "iron_wrench"), bronze("casing_machine"), small,
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        var beam = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:beam_2")));
        beam.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("variant", "3")));
        craftPlaceAndProcess(helper, 20551, grid, Set.of(4), Set.of(7, 8, 9), 2,
            new ItemStack(Items.IRON_INGOT), new ItemStack(Items.CHERRY_LOG),
            List.of(beam, material("bark", "dust", 1)), "pressure_washer", true);
    }

    private static void craftPlaceAndProcess(GameTestHelper helper, int machine, List<ItemStack> grid,
            Set<Integer> toolSlots, Set<Integer> emptySlots, int negativeSlot, ItemStack replacement,
            ItemStack input, List<ItemStack> outputs, String map, boolean wet) {
        var energy = StarterEnergyTypes.KINETIC_ROTATION;
        var level = helper.getLevel();
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var fluids = wet ? List.of(new FluidVolume(StarterFluids.WATER, 200)) : List.<FluidVolume>of();
        var recipe = UniversalProcessingRecipeManager.instance().index(reg)
            .findMachineDriven(RecipeMapId.gt6Modern(map), 0,
                List.of(adapter.toRecipeInput(input, reg).orElseThrow()), fluids, 32)
            .orElseThrow(() -> new GameTestAssertException("missing " + map + " route")).recipe();
        require(recipe.outputChances().equals(wet ? List.of(10000, 10000) : List.of(10000, 7500)),
            "source primary/byproduct chance contract changed");
        int ticks = Math.toIntExact(recipe.durationTicks());
        long rate = recipe.energy().unitsPerTick();
        require(rate > 0 && rate <= 32 && ticks > 0 && ticks < 450, "unexpected source energy or duration");
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var crafting = (CraftingMenu) player.containerMenu;
        require(!replacement.isEmpty() && !input.isEmpty() && outputs.stream().noneMatch(ItemStack::isEmpty), "missing bound fixture");
        for (int i = 0; i < grid.size(); i++) {
            require(grid.get(i).isEmpty() == emptySlots.contains(i + 1), "wrong source layout at slot " + (i + 1));
            crafting.getSlot(i + 1).set(grid.get(i).copy());
        }
        crafting.getSlot(negativeSlot).set(replacement.copy());
        var invalid = IntStream.rangeClosed(1, grid.size()).mapToObj(i -> crafting.getSlot(i).getItem().copy()).toList();
        require(crafting.getSlot(0).getItem().isEmpty(), "wrong material previewed a machine");
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "wrong material paid out");
        for (int i = 1; i <= grid.size(); i++)
            require(ItemStack.matches(invalid.get(i - 1), crafting.getSlot(i).getItem()), "invalid take debited slot " + i);
        crafting.getSlot(negativeSlot).set(grid.get(negativeSlot - 1).copy());
        var machineItem = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:machine/basic_processing/" + machine)));
        require(!machineItem.isEmpty() && ItemStack.matches(machineItem, crafting.getSlot(0).getItem()),
            "expected source assembly output for " + machine);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(machineItem, paid), "source payment did not yield the machine");
        for (int i = 1; i <= grid.size(); i++) {
            var rem = crafting.getSlot(i).getItem();
            if (toolSlots.contains(i)) require(wear(rem) > wear(grid.get(i - 1)), "tool did not pay wear");
            else require(rem.isEmpty(), "unexpected remainder at slot " + i);
        }
        crafting.setCarried(ItemStack.EMPTY);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "spent grid produced a second machine");
        player.closeContainer();

        var rel = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not spend the exact acquired machine");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "actual machine menu did not open");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var host = MachineBlockEntities.machine(helper, rel);
            menu.setCarried(input.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()),
                "machine did not admit the real source recipe input");
            var side = wet ? host.facing().getOpposite() : Direction.UP;
            if (wet) {
                var water = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
                require(water != null && water.fill(new FluidStack(Fluids.WATER, 201), FluidAction.EXECUTE) == 201,
                    "washer did not admit water through the source top side");
            }
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
            require(port != null && port.energyType().equals(energy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite()) == null,
                "wrong machine energy side or type");
            int[] accepted = {0};
            helper.startSequence().thenWaitUntil(() -> {
                if (accepted[0] == ticks) return;
                var received = port.receive(new EnergyPacket(energy, rate, 1), false);
                require(!received.overcharged() && received.acceptedPackets() == 1, "source packet rejected");
                accepted[0]++;
                require(accepted[0] == ticks, "waiting to supply every paid processing tick");
            }).thenWaitUntil(() -> {
                require(ItemStack.matches(outputs.getFirst(), menu.getSlot(12).getItem()),
                    "awaiting the guaranteed primary output");
                if (wet) require(ItemStack.matches(outputs.get(1), menu.getSlot(13).getItem()),
                    "awaiting the guaranteed bark output");
            }).thenExecute(() -> {
                require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                    "machine did not conserve input and energy");
                if (wet) {
                    var tanks = host.basicProcessing().fluids().inputView();
                    int remaining = 0;
                    for (int i = 0; i < tanks.getTanks(); i++) remaining += tanks.getFluidInTank(i).getAmount();
                    require(remaining == 1, "expected exactly 200 mB of water consumed");
                }
                var secondary = menu.getSlot(13).getItem().copy();
                if (!wet && !secondary.isEmpty()) {
                    require(ItemStack.isSameItemSameComponents(outputs.get(1), secondary)
                        && secondary.getCount() <= outputs.get(1).getCount(),
                        "probabilistic sharpening output is not 0–2 small copper dusts");
                }
                var actualOutputs = List.of(outputs.getFirst(), secondary);
                for (int i = 0; i < actualOutputs.size(); i++) {
                    int slot = 12 + i;
                    menu.clicked(slot, 0, ClickType.PICKUP, player);
                    require(ItemStack.matches(actualOutputs.get(i), menu.getCarried()) && menu.getSlot(slot).getItem().isEmpty(),
                        "could not collect the exact observed output from slot " + slot);
                    if (!menu.getCarried().isEmpty()) {
                        require(player.getInventory().add(menu.getCarried().copy()), "fixture inventory could not hold output");
                    }
                    menu.setCarried(ItemStack.EMPTY);
                    menu.clicked(slot, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "spent input yielded another payout");
                }
                com.mojang.logging.LogUtils.getLogger().info("B02_BRONZE_SANDER_WASHER machine={} ticks={} rate={} fluidUsed={} outputs={}",
                    machine, ticks, rate, wet ? 200 : 0, actualOutputs);
                player.closeContainer();
            }).thenSucceed();
        });
    }

    private static ItemStack bronze(String form) {
        return material("bronze", form, 1);
    }

    private static ItemStack material(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long wear(ItemStack item) {
        return ToolItemStateAdapter.read(item).orElseThrow().damage();
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
