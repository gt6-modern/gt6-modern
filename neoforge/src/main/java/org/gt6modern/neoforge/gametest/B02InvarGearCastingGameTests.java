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
import net.minecraft.world.item.ItemStack;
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
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02InvarGearCastingGameTests {
    private static final String VESSEL = "gt6modern:machine/tool_machine/1005";
    private static final String MOLD = "gt6modern:machine/tool_machine/1055";
    private static final MaterialId INVAR = MaterialId.gt6Modern("invar");
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final MaterialId WROUGHT = MaterialId.gt6Modern("wrought_iron");
    private static final MaterialId NICKEL = MaterialId.gt6Modern("nickel");
    private static final long ALLOY_KELVIN = 1916;
    private static final Map<String, Long> COLD_CHARGE = Map.of(WROUGHT.toString(), 4 * U, NICKEL.toString(), 2 * U);
    private static final int[] SHAPE = {0, 2, 4, 6, 7, 8, 10, 11, 13, 14, 16, 17, 18, 20, 22, 24};

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 850)
    public void castFullInvarGearFromFourPaidIngots(GameTestHelper helper) {
        castGear(helper, false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 850)
    public void castFullInvarGearFromColdAlloyCharge(GameTestHelper helper) {
        castGear(helper, true);
    }

    private static void castGear(GameTestHelper helper, boolean alloy) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 3));
        var moldPos = pos.east();
        var vesselBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(VESSEL));
        var moldBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(MOLD));
        require(vesselBlock != Blocks.AIR && moldBlock != Blocks.AIR, "missing ceramic equipment");
        level.setBlockAndUpdate(pos, vesselBlock.defaultBlockState());
        level.setBlockAndUpdate(moldPos, moldBlock.defaultBlockState());
        require(level.getBlockEntity(pos) instanceof ToolSmelteryBlockEntity
            && level.getBlockEntity(moldPos) instanceof ToolMoldBlockEntity, "missing physical crucible or mold");
        var vessel = (ToolSmelteryBlockEntity) level.getBlockEntity(pos);
        var mold = (ToolMoldBlockEntity) level.getBlockEntity(moldPos);
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "missing bottom HU receiver");
        long melt = RuleMaterialProfiles.require(INVAR).meltingPointKelvin();
        require(contents(helper, vessel).isEmpty() && vessel.temperatureKelvin() < melt, "not cold and empty");
        require(ToolThermalCatalog.all().get(NamespacedId.parse(VESSEL)).maximumTemperatureKelvin() > melt
            && ToolThermalCatalog.all().get(NamespacedId.parse(MOLD)).maximumTemperatureKelvin() > melt,
            "the ceramic route cannot reach the Invar melting boundary");

        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getCenter().add(0, 1, 1));
        var chisel = tool("chisel");
        for (int bit : SHAPE) use(helper, player, moldPos, chisel, .2 + .15 * (bit / 5), .2 + .15 * (bit % 5));
        require("gear_gt".equals(ToolMoldShape.form(mold.shapeMask())) && mold.requiredMaterialUnits() == 4 * U
            && damage(chisel) > 0, "did not pay wear to carve a four-unit full-gear shape");
        var gear = MaterialFormStacks.create(INVAR, "gear_gt", 1);
        require(!gear.isEmpty() && inventoryCount(player, gear) == 0, "invalid starting gear inventory");
        var sequence = helper.startSequence();
        if (alloy) {
            require(melt == ALLOY_KELVIN, "pinned Invar melt point changed");
            var wrought = drop(player, pos, WROUGHT, 4);
            var nickel = drop(player, pos, NICKEL, 2);
            sequence.thenWaitUntil(() -> require(!wrought.isAlive() && !nickel.isAlive()
                && contents(helper, vessel).equals(COLD_CHARGE), "waiting for the complete cold player charge"))
                .thenWaitUntil(() -> heatTo(vessel, heat, ALLOY_KELVIN - 1))
                .thenIdle(2).thenExecute(() -> {
                    require(vessel.temperatureKelvin() == ALLOY_KELVIN - 1
                        && contents(helper, vessel).equals(COLD_CHARGE)
                        && mold.thermalSnapshot().content().isEmpty() && mold.thermalSnapshot().output().isEmpty(),
                        "alloy formed before its source boundary");
                    inject(heat, heatPerKelvin(vessel));
                }).thenWaitUntil(() -> require(vessel.temperatureKelvin() == ALLOY_KELVIN
                    && stock(helper, vessel, 6), "waiting for exactly six molten Invar units at 1916 K"));
        } else {
            var initialStock = drop(player, pos, INVAR, 3);
            var last = new ItemEntity[1];
            sequence.thenWaitUntil(() -> {
                require(!initialStock.isAlive() && stock(helper, vessel, 3), "waiting for three cold ingots to debit");
            }).thenWaitUntil(() -> heatTo(vessel, heat, melt))
                .thenExecute(() -> {
                    use(helper, player, moldPos, ItemStack.EMPTY, .1, .5);
                    require(stock(helper, vessel, 3) && mold.thermalSnapshot().content().isEmpty()
                        && mold.thermalSnapshot().output().isEmpty() && inventoryCount(player, gear) == 0,
                        "three units must not debit or cast a full gear");
                    last[0] = drop(player, pos, INVAR, 1);
                }).thenWaitUntil(() -> {
                    require(!last[0].isAlive() && stock(helper, vessel, 4), "waiting for the fourth ingot debit");
                }).thenWaitUntil(() -> heatTo(vessel, heat, melt));
        }
        sequence
            .thenExecute(() -> {
                use(helper, player, moldPos, ItemStack.EMPTY, .1, .5);
                var wet = mold.thermalSnapshot();
                require(wet.content().filter(unit -> INVAR.equals(unit.materialId()) && unit.amount().units() == 4 * U)
                    .isPresent() && wet.output().isEmpty() && wet.temperatureKelvin() >= melt
                    && remainingCharge(helper, vessel, alloy), "adjacent pour did not transfer exactly four molten units");
            }).thenWaitUntil(() -> {
                require(level.getBlockEntity(moldPos) == mold && level.getBlockEntity(pos) == vessel,
                    "thermal path destroyed the ceramic equipment");
                var set = mold.thermalSnapshot();
                require(set.output().filter(unit -> INVAR.equals(unit.materialId()) && unit.amount().units() == 4 * U)
                    .isPresent() && noMoltenUnits(set) && set.temperatureKelvin() < melt, "waiting for the solid gear");
            }).thenExecute(() -> {
                var pincers = tool("pincers");
                use(helper, player, moldPos, pincers, .5, .5);
                long wear = damage(pincers);
                require(wear > 0 && inventoryCount(player, gear) == 1, "did not receive exactly one paid Invar gear");
                use(helper, player, moldPos, pincers, .5, .5);
                require(wear == damage(pincers) && inventoryCount(player, gear) == 1
                    && noMoltenUnits(mold.thermalSnapshot()) && mold.thermalSnapshot().output().isEmpty()
                    && remainingCharge(helper, vessel, alloy), "second pickup changed wear, stock, or paid gear count");
            }).thenSucceed();
    }

    private static boolean remainingCharge(GameTestHelper helper, ToolSmelteryBlockEntity vessel, boolean alloy) {
        if (alloy) return stock(helper, vessel, 2);
        // A paid pour can leave a zero-unit source entry until the vessel ticks.
        var balance = contents(helper, vessel);
        return balance.isEmpty() || balance.equals(Map.of(INVAR.toString(), 0L));
    }

    private static boolean stock(GameTestHelper helper, ToolSmelteryBlockEntity vessel, int count) {
        return contents(helper, vessel).equals(Map.of(INVAR.toString(), count * U));
    }

    private static void heatTo(ToolSmelteryBlockEntity vessel, Gt6EnergyHandler heat, long kelvin) {
        long remaining = kelvin - vessel.temperatureKelvin();
        if (remaining > 0) {
            inject(heat, Math.min(remaining, 100) * heatPerKelvin(vessel));
            require(false, "waiting for Invar to reach " + kelvin + " K");
        }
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

    private static ItemEntity drop(ServerPlayer player, BlockPos pos, MaterialId material, int count) {
        var item = MaterialFormStacks.create(material, "ingot", count);
        require(!item.isEmpty(), "missing exact ingot fixture");
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var dropped = player.drop(player.getMainHandItem().split(count), false);
        require(dropped != null && player.getMainHandItem().isEmpty(), "could not debit the physical ingots");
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
