// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 S5: real-world endpoint regression for the legacy single-block passive
 * batteries — push-driven front discharge, the TileEntityBase08Battery admission
 * window and capacity truncation, LU family isolation, and the Base09 Power Cell
 * refuse-injection plus empty-variant collapse.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PassiveBatteryGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void euBatteryDischargesToFrontBatteryBoxAndNowhereElse(GameTestHelper helper) {
        PassiveBatteryBlockEntity source = place(helper, 14000);
        helper.setBlock(RELATIVE.north(), Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/battery_box/10080939")).get().defaultBlockState());
        BatteryBoxBlockEntity sink = (BatteryBoxBlockEntity) helper.getBlockEntity(RELATIVE.north());
        // One empty battery opens the box's doInject budget.
        sink.itemHandler(null).insertItem(0, batteryItem(0, 32_000), false);
        // Legacy pull equivalence: charge the cell through its own admission gate first.
        if (source.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("EU cell refused a legal 8 EU packet");
        }
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            if (sink.energyStored() != 8) {
                throw new GameTestAssertException("front box did not receive the 8 EU packet: " + sink.energyStored());
            }
            if (source.energyStored() != 0) {
                throw new GameTestAssertException("cell did not spend its packet: " + source.energyStored());
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void luCellRejectsElectricityAndHandsLightPacketsAcrossTheFamily(GameTestHelper helper) {
        PassiveBatteryBlockEntity source = place(helper, 14500);
        PassiveBatteryBlockEntity drain = place(helper, 14500, RELATIVE.north());
        if (source.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("LU cell accepted an EU packet");
        }
        if (source.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, 8, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("LU cell refused a legal LU packet");
        }
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            if (drain.energyStored() != 8) {
                throw new GameTestAssertException("second LU cell did not take the packet: " + drain.energyStored());
            }
            if (source.energyStored() != 0) {
                throw new GameTestAssertException("LU source kept its charge");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void powerCellRefusesInjectionAndCollapsesToItsEmptyVariant(GameTestHelper helper) {
        PassiveBatteryBlockEntity cell = place(helper, 14701);
        if (cell.energyStored() != 3_200_000L) {
            throw new GameTestAssertException("filled power cell did not place fully charged");
        }
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 512, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("power cell accepted an injection");
        }
        // Drop below one packet: the next front dispatch (512 EU to a tier-3 cell)
        // must leave the cell under its packet maximum and collapse it to 14700.
        place(helper, 14003, RELATIVE.north());
        rewriteStored(helper, cell, 700);
        helper.startSequence().thenIdle(4).thenExecute(() -> {
            var now = helper.getLevel().getBlockState(helper.absolutePos(RELATIVE)).getBlock();
            var empty = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/battery_box/14700"));
            if (!now.equals(empty)) {
                throw new GameTestAssertException("emptied power cell did not collapse to its empty variant");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void admissionWindowAndCapacityTruncationFollowLegacyBase08(GameTestHelper helper) {
        PassiveBatteryBlockEntity cell = place(helper, 14000);
        // Window [1, 16] for the tier-0 cell (sizeRec 8, sizeMin lifted to 1).
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 17, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("cell accepted an oversized packet");
        }
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 1), true).acceptedPackets() != 1) {
            throw new GameTestAssertException("cell rejected the maximal legal packet");
        }
        // Fill to exactly one whole-packet burst below capacity, then demand the buffer.
        rewriteStored(helper, cell, 15_936);
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 8), false).acceptedPackets() != 8) {
            throw new GameTestAssertException("capacity truncation lost whole packets");
        }
        if (cell.energyStored() != 16_000L) {
            throw new GameTestAssertException("truncated fill did not land on the capacity: " + cell.energyStored());
        }
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false).acceptedPackets() != 0) {
            throw new GameTestAssertException("full cell accepted another packet");
        }
        helper.succeed();
    }

    private static PassiveBatteryBlockEntity place(GameTestHelper helper, int legacyId) {
        return place(helper, legacyId, RELATIVE);
    }

    private static PassiveBatteryBlockEntity place(GameTestHelper helper, int legacyId, BlockPos relative) {
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/battery_box/" + legacyId)).get().defaultBlockState());
        // GameTestHelper.getBlockEntity expects the structure-relative position.
        return (PassiveBatteryBlockEntity) helper.getBlockEntity(relative);
    }

    private static void rewriteStored(GameTestHelper helper, PassiveBatteryBlockEntity cell, long energy) {
        var saved = cell.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = saved.getCompound("gt6modern_passive_battery");
        data.putLong("energy", energy);
        saved.put("gt6modern_passive_battery", data);
        cell.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    private static net.minecraft.world.item.ItemStack batteryItem(long stored, long capacity) {
        var stack = new net.minecraft.world.item.ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
            new org.gt6modern.neoforge.machine.BatteryItemEnergy(stored, capacity));
        return stack;
    }
}
