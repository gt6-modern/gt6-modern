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
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MvExtruderOperationGameTests {
    private static final MaterialId TUNGSTENSTEEL = MaterialId.gt6Modern("tungstensteel");
    private static final int OUTPUT = 12;
    private static final long RATE = 96;
    private static final long LOW_RATE = 64;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 1800)
    public void extrudeFullTungstensteelGearAtNamedInvarTier(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var ingots = MaterialFormStacks.create(TUNGSTENSTEEL, "ingot", 4);
        var die = item("standalone_multi_item_technological_10023");
        var gear = MaterialFormStacks.create(TUNGSTENSTEEL, "gear_gt", 1);
        require(!ingots.isEmpty() && !die.isEmpty() && !gear.isEmpty() && count(player, gear) == 0,
            "material, actual 10023 die or exact gear prerequisite missing");

        var adapter = new ItemStackRecipeAdapter();
        var registries = level.registryAccess();
        var inputs = List.of(ingots, die).stream()
            .map(stack -> adapter.toRecipeInput(stack, registries).orElseThrow()).toList();
        var recipe = UniversalProcessingRecipeManager.instance().index(registries)
            .findMachineDriven(RecipeMapId.gt6Modern("extruder"), 0, inputs, List.of(), RATE)
            .orElseThrow(() -> new GameTestAssertException("missing real gear extrusion recipe")).recipe();
        require(recipe.energy().unitsPerTick() == RATE && recipe.itemOutputs().size() == 1
            && ItemStack.matches(gear, adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(), registries)),
            "published recipe must be the exact 96 HU/t tungstensteel gear");
        int duration = Math.toIntExact(recipe.durationTicks());
        require(duration > 0 && duration < 800, "unexpected named recipe duration: " + duration);

        var lowPos = helper.absolutePos(new BlockPos(1, 1, 3));
        var invarPos = helper.absolutePos(new BlockPos(3, 1, 3));
        var low = place(helper, player, lowPos, 20201);
        var invar = place(helper, player, invarPos, 20202);
        var lowHeat = bottomHeat(helper, lowPos);
        var invarHeat = bottomHeat(helper, invarPos);
        require(low.basicProcessing().config().maximumInputUnits() == LOW_RATE
            && invar.basicProcessing().config().maximumInputUnits() >= RATE,
            "named machine tier limits differ from source comparison");

        long[] lowAccepted = {0};
        long[] invarAccepted = {0};
        BasicProcessingMenu[] menu = new BasicProcessingMenu[1];
        int window = duration + 2;
        helper.startSequence().thenIdle(2).thenExecute(() ->
            menu[0] = load(player, lowPos, ingots, die)
        ).thenExecuteFor(window, () -> {
            lowAccepted[0] += receive(lowHeat, LOW_RATE);
            require(level.getBlockEntity(lowPos) == low && menu[0].getSlot(OUTPUT).getItem().isEmpty()
                && ItemStack.matches(ingots, menu[0].getSlot(0).getItem())
                && ItemStack.matches(die, menu[0].getSlot(1).getItem()),
                "20201 at its own safe limit produced or debited material");
        }).thenExecute(() -> {
            require(lowAccepted[0] > 0 && count(player, gear) == 0, "low-tier comparison was not powered");
            player.closeContainer();
            menu[0] = load(player, invarPos, ingots, die);
        }).thenExecuteFor(duration + 1, () -> {
            long remaining = RATE * duration - invarAccepted[0];
            if (remaining > 0) invarAccepted[0] += receive(invarHeat, Math.min(RATE, remaining));
        }).thenWaitUntil(() ->
            require(ItemStack.matches(gear, menu[0].getSlot(OUTPUT).getItem()), "waiting for exactly one tungstensteel gear")
        ).thenExecute(() -> {
            require(level.getBlockEntity(invarPos) == invar && invarAccepted[0] == RATE * duration
                && invar.basicProcessing().energyBuffer().storedUnits() == 0
                && menu[0].getSlot(0).getItem().isEmpty() && ItemStack.matches(die, menu[0].getSlot(1).getItem()),
                "20202 heat or exact input/catalyst conservation failed");
            require(!menu[0].quickMoveStack(player, OUTPUT).isEmpty()
                && menu[0].quickMoveStack(player, OUTPUT).isEmpty() && count(player, gear) == 1,
                "survival output pickup must yield exactly one gear, no duplicate");
            player.closeContainer();
        }).thenSucceed();
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer player, BlockPos pos, int id) {
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        var item = item("machine/basic_processing/" + id);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var support = pos.below();
        var hit = new BlockHitResult(support.getCenter().add(0, .5, 0), Direction.UP, support, false);
        require(item.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, item, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "survival placement failed for " + id);
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static Gt6EnergyHandler bottomHeat(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "bottom HU receiver missing");
        return heat;
    }

    private static BasicProcessingMenu load(ServerPlayer player, BlockPos pos, ItemStack ingots, ItemStack die) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof BasicProcessingMenu, "source extruder menu did not open");
        var menu = (BasicProcessingMenu) player.containerMenu;
        var parts = List.of(ingots, die);
        for (int i = 0; i < parts.size(); i++) {
            menu.setCarried(parts.get(i).copy());
            menu.clicked(i, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(parts.get(i), menu.getSlot(i).getItem()),
                "source extruder rejected survival input slot " + i);
        }
        return menu;
    }

    private static long receive(Gt6EnergyHandler heat, long units) {
        var result = heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, units), false);
        require(!result.overcharged() && result.acceptedPackets() <= units, "inadmissible bottom HU transfer");
        return result.acceptedPackets();
    }

    private static int count(ServerPlayer player, ItemStack expected) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var stack = player.getInventory().getItem(slot);
            if (ItemStack.isSameItemSameComponents(stack, expected)) count += stack.getCount();
        }
        return count;
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
