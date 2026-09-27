// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
import org.gt6modern.core.multiblock.BedrockDrillRunState;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;

/**
 * Platform-handler contract of the Bedrock Mining Drill runtime: the legacy RU
 * injection window and over-size explosion, the lubricant-only tank, the
 * extraction-only slot and the persisted state (D156).
 */
class BedrockDrillRuntimeTest {
    private static final EnergyTypeId RU = EnergyTypeId.gt6Modern("rotation");
    private static final MaterialId MALACHITE = MaterialId.gt6Modern("malachite");

    private static final class Probe {
        boolean exploded;
        int changed;

        BedrockDrillRuntime runtime() {
            return new BedrockDrillRuntime(
                RU,
                Set.of(BedrockDrillRuntime.LUBRICANT),
                position -> List.of(BedrockDrillDeposit.Sample.largeOre(MALACHITE)),
                (position, stack) -> stack,
                () -> exploded = true,
                () -> changed++
            );
        }
    }

    private static EnergyPacket packet(long size, long count) {
        return new EnergyPacket(RU, size, count);
    }

    @Test
    void packetInsideTheLegacyWindowIsStored() {
        var probe = new Probe();
        var runtime = probe.runtime();

        EnergyReception reception = runtime.energyHandler().receive(packet(4096, 1), false);

        assertTrue(reception.acceptedPackets() > 0);
        assertEquals(4096L, runtime.state().energy());
        assertFalse(probe.exploded);
        assertEquals(1, probe.changed);
    }

    @Test
    void oversizedPacketExplodesWithoutStoring() {
        var probe = new Probe();
        var runtime = probe.runtime();

        runtime.energyHandler().receive(packet(BedrockDrillRuntime.MAX_PACKET_SIZE + 1, 1), false);

        assertTrue(probe.exploded, "legacy explode(6) fires above getEnergySizeInputMax()");
        assertEquals(0L, runtime.state().energy(), "the over-sized packet contributes no units");
    }

    @Test
    void storedEnergyAboveCapacityRefusesFurtherPackets() {
        var probe = new Probe();
        var runtime = probe.runtime();

        // 10 x 4096 = 40960 > capacity 40000: legacy stores it and then refuses more.
        runtime.energyHandler().receive(packet(4096, 10), false);
        assertEquals(40960L, runtime.state().energy());
        EnergyReception refused = runtime.energyHandler().receive(packet(4096, 1), false);

        assertEquals(0L, refused.acceptedPackets(), "mEnergy > 40000 returns 0 packets");
        assertEquals(40960L, runtime.state().energy());
        assertFalse(probe.exploded);
    }

    @Test
    void simulationNeverMutates() {
        var probe = new Probe();
        var runtime = probe.runtime();

        runtime.energyHandler().receive(packet(4096, 1), true);

        assertEquals(0L, runtime.state().energy());
        assertEquals(0, probe.changed);
    }

    @Test
    void tankAcceptsOnlyLubricantAndReportsItsCapacity() {
        var runtime = new Probe().runtime();
        IFluidHandler tank = runtime.fluidHandler();

        assertEquals(BedrockDrillRuntime.TANK_CAPACITY, tank.getTankCapacity(0));
        assertEquals(0, tank.fill(new FluidStack(
            net.minecraft.world.level.material.Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
            "legacy accepts the lubricant family only");
        assertFalse(tank.isFluidValid(0, FluidStack.EMPTY));
        assertTrue(BedrockDrillRuntime.LUBRICANT.getPath().equals("lubricant"),
            "the tank's accepted fluid is the registered gt6modern lubricant");
    }

    @Test
    void slotRefusesInsertionAndAllowsExtraction() {
        var runtime = new Probe().runtime();
        ItemStack ore = MaterialFormStacks.create(MALACHITE, BedrockDrillRuntime.ORE_FORM, 1);
        assertSame(ore, runtime.itemHandler().insertItem(0, ore, false),
            "legacy canInsertItem2 == F keeps the slot output-only");
        assertEquals(ItemStack.EMPTY, runtime.itemHandler().extractItem(0, 1, false));
    }

    @Test
    void stateAndOutputSurvivePersistence() {
        var runtime = new Probe().runtime();
        runtime.energyHandler().receive(packet(4096, 2), false);
        var saved = runtime.save(RegistryAccess.EMPTY);

        var restored = new Probe().runtime();
        restored.load(saved, RegistryAccess.EMPTY);

        assertEquals(runtime.state(), restored.state());
        assertEquals(8192L, restored.state().energy());
    }

    @Test
    void outputFormsMapToModernItems() {
        var runtime = new Probe().runtime();

        assertEquals(Items.COBBLESTONE,
            runtime.stackFor(BedrockDrillRunState.Output.stone(
                BedrockDrillRunState.StoneKind.COBBLESTONE)).getItem());
        assertEquals(Items.NETHERRACK,
            runtime.stackFor(BedrockDrillRunState.Output.stone(
                BedrockDrillRunState.StoneKind.NETHERRACK)).getItem());
        assertNotNull(MaterialFormStacks.material(
            runtime.stackFor(BedrockDrillRunState.Output.ore(MALACHITE))),
            "an ore extraction carries the sampled material");
    }
}
