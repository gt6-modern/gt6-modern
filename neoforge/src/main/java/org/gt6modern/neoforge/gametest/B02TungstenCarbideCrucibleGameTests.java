// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.machine.tool.ToolMoldShape;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TungstenCarbideCrucibleGameTests {
    private static final String VESSEL = "gt6modern:machine/tool_machine/1024";
    private static final String MOLD = "gt6modern:machine/tool_machine/1074";
    private static final MaterialId CARBIDE = MaterialId.gt6Modern("tungsten_carbide");
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final Map<String, Long> REACTANTS = Map.of("gt6modern:tungsten", U, "gt6modern:carbon", U);
    private static final Map<String, Long> ALLOY = Map.of("gt6modern:tungsten_carbide", 2 * U);

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void alloyColdTungstenAndCarbonAtSourceThreshold(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(VESSEL));
        require(block != Blocks.AIR, "missing tungsten vessel");
        var pos = helper.absolutePos(new BlockPos(1, 1, 3));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        require(level.getBlockEntity(pos) instanceof ToolSmelteryBlockEntity, "missing real crucible");
        var vessel = (ToolSmelteryBlockEntity) level.getBlockEntity(pos);
        require(contents(helper, vessel).isEmpty() && vessel.temperatureKelvin() < 3694, "fixture not cold and empty");
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "missing actual heat receiver");

        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getCenter().add(0, 1, 1));
        var moldPos = pos.east();
        var chisel = craftAndPlaceMold(helper, player, moldPos);
        player.setPos(pos.getCenter().add(0, 1, 1));
        require(level.getBlockEntity(moldPos) instanceof ToolMoldBlockEntity, "missing real mold");
        var mold = (ToolMoldBlockEntity) level.getBlockEntity(moldPos);
        long wearBeforeCarving = damage(chisel);
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 3; z++) {
                use(helper, player, moldPos, chisel, .2 + .15 * x, .2 + .15 * z);
            }
        }
        require("ingot".equals(ToolMoldShape.form(mold.shapeMask())) && mold.requiredMaterialUnits() == U
            && damage(chisel) > wearBeforeCarving, "survival chisel did not carve a paid one-unit ingot mold");
        require(mold.thermalSnapshot().content().isEmpty() && mold.thermalSnapshot().output().isEmpty(),
            "ingot mold did not start empty");
        var ingot = MaterialFormStacks.create(CARBIDE, "ingot", 1);
        require(!ingot.isEmpty() && inventoryCount(player, ingot) == 0, "invalid exact ingot control");
        var tungsten = drop(player, pos, "tungsten", "ingot");
        var carbon = drop(player, pos, "carbon", "dust");
        helper.startSequence().thenWaitUntil(() -> require(!tungsten.isAlive() && !carbon.isAlive()
                && contents(helper, vessel).equals(REACTANTS), "waiting for actual cold solid debits"))
            .thenWaitUntil(() -> {
                long kelvin = vessel.temperatureKelvin();
                require(contents(helper, vessel).equals(REACTANTS), "premature alloy or consumed reactant");
                if (kelvin == 3694) return;
                require(kelvin < 3694, "overshot the lower comparison");
                // Supply up to a 100 K step at the measured charge weight, without overshooting.
                inject(heat, Math.min(100, 3694 - kelvin) * heatPerKelvin(vessel));
                require(false, "waiting for 3694 K; current " + kelvin);
            }).thenIdle(2).thenExecute(() -> {
                require(vessel.temperatureKelvin() == 3694 && contents(helper, vessel).equals(REACTANTS),
                    "both ingredients must remain below the source threshold");
                inject(heat, heatPerKelvin(vessel));
            }).thenWaitUntil(() -> {
                require(level.getBlockEntity(pos) == vessel, "crucible was lost while heating");
                require(contents(helper, vessel).equals(ALLOY), "waiting for exactly two alloy units");
                require(vessel.temperatureKelvin() == 3695, "alloy did not form at the pinned threshold");
            }).thenIdle(5).thenExecute(() -> {
                require(level.getBlockEntity(pos) == vessel && contents(helper, vessel).equals(ALLOY),
                    "alloy count changed or crucible was lost after completion");
                use(helper, player, moldPos, ItemStack.EMPTY, .1, .5);
                var wet = mold.thermalSnapshot();
                require(wet.content().filter(unit -> unit.materialId().equals(CARBIDE)
                    && unit.amount().units() == U).isPresent()
                    && wet.output().isEmpty() && wet.temperatureKelvin() >= 3070
                    && contents(helper, vessel).equals(Map.of(CARBIDE.toString(), U)),
                    "first top-edge pour did not transfer exactly one molten unit");
                use(helper, player, moldPos, ItemStack.EMPTY, .1, .5);
                require(mold.thermalSnapshot().equals(wet)
                    && contents(helper, vessel).equals(Map.of(CARBIDE.toString(), U)),
                    "second top-edge pour changed a full mold or debited the source");
            }).thenWaitUntil(() -> {
                require(level.getBlockEntity(moldPos) == mold && level.getBlockEntity(pos) == vessel,
                    "casting destroyed the crucible or mold");
                var cooled = mold.thermalSnapshot();
                require(cooled.output().filter(unit -> unit.materialId().equals(CARBIDE)
                    && unit.amount().units() == U).isPresent(), "waiting for exactly one solid cast");
                // A solid cast retains a zero-unit ledger entry until the output is taken and the mold ticks.
                require(noMoltenUnits(cooled) && cooled.temperatureKelvin() < 3070,
                    "casting did not solidify below the alloy melt point");
            }).thenExecute(() -> {
                var pincers = tool("pincers");
                use(helper, player, moldPos, pincers, .5, .5);
                long paidWear = damage(pincers);
                require(paidWear > 0 && inventoryCount(player, ingot) == 1
                    && noMoltenUnits(mold.thermalSnapshot()) && mold.thermalSnapshot().output().isEmpty(),
                    "survival pincers did not pay work and deliver the exact cast ingot");
                use(helper, player, moldPos, pincers, .5, .5);
                require(damage(pincers) == paidWear && inventoryCount(player, ingot) == 1
                    && noMoltenUnits(mold.thermalSnapshot()) && mold.thermalSnapshot().output().isEmpty()
                    && level.getBlockEntity(moldPos) == mold && level.getBlockEntity(pos) == vessel
                    && contents(helper, vessel).equals(Map.of(CARBIDE.toString(), U)),
                    "second pickup changed wear, material balance, or the live vessels");
            }).thenIdle(1).thenExecute(() ->
                require(mold.thermalSnapshot().content().isEmpty() && mold.thermalSnapshot().output().isEmpty(),
                    "mold did not clear the zero-unit ledger after pickup"))
            .thenSucceed();
    }

    private static ItemStack craftAndPlaceMold(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        var level = helper.getLevel();
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(helper, player, table, ItemStack.EMPTY, .5, .5);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open for the mold");
        var menu = (CraftingMenu) player.containerMenu;
        var hammer = tool("hardhammer");
        var chisel = tool("chisel");
        var plate = MaterialFormStacks.create(MaterialId.gt6Modern("tungsten"), "plate", 1);
        var foreign = MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "plate", 1);
        require(!plate.isEmpty() && !foreign.isEmpty(), "missing real workbench comparison plates");
        var plateSlots = new int[]{4, 6, 7, 8, 9};
        for (int slot : plateSlots) menu.getSlot(slot).set(plate.copy());
        menu.getSlot(3).set(chisel.copy());
        require(menu.getSlot(0).getItem().isEmpty(), "missing hard hammer must not make a mold");
        menu.getSlot(1).set(hammer.copy());
        menu.getSlot(3).set(ItemStack.EMPTY);
        require(menu.getSlot(0).getItem().isEmpty(), "missing chisel must not make a mold");
        menu.getSlot(3).set(chisel.copy());
        menu.getSlot(9).set(foreign);
        require(menu.getSlot(0).getItem().isEmpty(), "foreign plate must not substitute for a W-family plate");
        menu.getSlot(9).set(plate.copy());
        var expected = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(MOLD)));
        require(!expected.isEmpty() && ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "source pattern did not preview the exact 1074 mold");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var paid = menu.getCarried();
        require(ItemStack.matches(expected, paid), "survival workbench did not buy exactly one 1074 mold");
        menu.setCarried(ItemStack.EMPTY);
        for (int slot : plateSlots) require(menu.getSlot(slot).getItem().isEmpty(), "unpaid plate in slot " + slot);
        require(damage(menu.getSlot(1).getItem()) - damage(hammer) == 400
            && damage(menu.getSlot(3).getItem()) - damage(chisel) == 400, "both tools must pay exact workbench wear");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "already spent grid produced a second mold");
        menu.clicked(3, 0, ClickType.PICKUP, player);
        var paidChisel = menu.getCarried();
        require(!paidChisel.isEmpty(), "player could not retrieve the actual worn chisel");
        menu.setCarried(ItemStack.EMPTY);
        player.closeContainer();

        var support = pos.below();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(support.getCenter().add(0, .5, 0), Direction.UP, support, false);
        require(paid.getItem() instanceof BlockItem block && block.place(new BlockPlaceContext(player,
            InteractionHand.MAIN_HAND, paid, hit)).consumesAction() && player.getMainHandItem().isEmpty(),
            "player did not physically place and spend the paid 1074 mold");
        return paidChisel;
    }

    private static boolean noMoltenUnits(MoldState.Snapshot snapshot) {
        return snapshot.content().map(unit -> unit.amount().units() == 0).orElse(true);
    }

    private static ItemStack tool(String action) {
        var item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + action)));
        var steel = MaterialId.gt6Modern("steel");
        ToolItemStateAdapter.write(item, new ToolItemState(1, steel, steel, 1000000, 0, 0, 0, 0, "default"));
        return item;
    }

    private static long damage(ItemStack tool) {
        return ToolItemStateAdapter.read(tool).orElseThrow().damage();
    }

    private static long inventoryCount(ServerPlayer player, ItemStack expected) {
        long count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, expected)) count += stack.getCount();
        }
        return count;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack held, double x, double z) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x, .1875, z), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, hit);
    }

    private static ItemEntity drop(ServerPlayer player, BlockPos pos, String material, String form) {
        var item = MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
        require(!item.isEmpty(), "missing solid fixture " + material);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var dropped = player.drop(player.getMainHandItem().split(1), false);
        require(dropped != null && player.getMainHandItem().isEmpty(), "could not debit the solid fixture " + material);
        var opening = pos.getCenter().add(0, .4, 0);
        dropped.setPos(opening.x, opening.y, opening.z);
        dropped.setDeltaMovement(Vec3.ZERO);
        dropped.setNoGravity(true);
        return dropped;
    }

    private static long heatPerKelvin(ToolSmelteryBlockEntity vessel) {
        // SmelteryState includes seven material units of the vessel itself.
        var profile = ToolThermalCatalog.all().get(NamespacedId.parse(VESSEL));
        double vesselWeight = profile.material().weight(new MaterialAmount(7 * U));
        return 1 + (long) ((vesselWeight + vessel.contentsWeightKg()) / 100);
    }

    private static void inject(Gt6EnergyHandler heat, long units) {
        var result = heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, units, 1), false);
        require(result.acceptedPackets() == 1 && !result.overcharged(), "bottom heat packet rejected");
    }

    private static Map<String, Long> contents(GameTestHelper helper, ToolSmelteryBlockEntity vessel) {
        var list = vessel.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal").getList("contents", Tag.TAG_COMPOUND);
        var out = new LinkedHashMap<String, Long>();
        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompound(i);
            require(out.put(entry.getString("material"), entry.getLong("amount")) == null,
                "duplicate thermal ledger entry");
        }
        return out;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
