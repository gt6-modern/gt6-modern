// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolChargingCraftingTableGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 25)
    public void actualPacketChargesAtMostOneUnitIntoEachOfTheFiveSourceToolSlots(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5500182")));
        BlockPos pos = helper.absolutePos(relative);
        var table = (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos);
        for (int slot : new int[] {16, 17}) {
            ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:standalone_tool_screwdriver_lv")));
            ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern("steel"),
                MaterialId.gt6Modern("spruce"), 100000, 0, 0, 1000, 32, "default"));
            table.inventory().setStackInSlot(slot, tool);
        }
        for (Direction side : Direction.values()) {
            require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) != null,
                "charging crafting table omitted source all-side energy input on " + side);
        }
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
        var packet = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 4);
        require(handler.receive(packet, true).acceptedPackets() == 2,
            "charging table simulation did not limit the offer to one packet per available tool slot");
        require(ToolItemStateAdapter.read(table.inventory().getStackInSlot(16)).orElseThrow().storedEnergy() == 0,
            "charging table simulation mutated a real tool");
        require(handler.receive(packet, false).acceptedPackets() == 2,
            "charging table execution did not distribute one packet to each available source tool slot");
        for (int slot : new int[] {16, 17}) {
            require(ToolItemStateAdapter.read(table.inventory().getStackInSlot(slot)).orElseThrow().storedEnergy() == 32,
                "charging table did not charge source slot " + slot + " by its single 32-unit packet");
        }
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
