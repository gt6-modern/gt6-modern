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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TungstenCarbideCrucibleGameTests {
    private static final String VESSEL = "gt6modern:machine/tool_machine/1024";
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final Map<String, Long> REACTANTS = Map.of("gt6modern:tungsten", U, "gt6modern:carbon", U);
    private static final Map<String, Long> ALLOY = Map.of("gt6modern:tungsten_carbide", 2 * U);

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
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
            }).thenIdle(5).thenExecute(() ->
                require(level.getBlockEntity(pos) == vessel && contents(helper, vessel).equals(ALLOY),
                    "alloy count changed or crucible was lost after completion"))
            .thenSucceed();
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
