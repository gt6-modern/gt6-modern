// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

final class NetherCrystalOreDropsTest {
    @Test void locksLegacyFortuneAndXpBounds() {
        assertEquals(2, NetherCrystalOreDrops.count(0, 0));
        assertEquals(2, NetherCrystalOreDrops.count(1, 0));
        assertEquals(5, NetherCrystalOreDrops.count(1, 3));
        assertEquals(3, NetherCrystalOreDrops.xp(0));
        assertEquals(6, NetherCrystalOreDrops.xp(3));
    }

    @Test void productionDropSeamRejectsWrongToolsAndEmitsExactlyOneComponentBackedRawOre() {
        var block = (NetherCrystalOreBlock) Gt6Blocks.netherCrystalBlocks().values().iterator().next().get();
        assertTrue(NetherCrystalOreBlock.dropsFor(false, block.material(), 0, bound -> 0).isEmpty(),
            "removing the correct-tool gate must make this assertion fail");
        List<ItemStack> drops = NetherCrystalOreBlock.dropsFor(true, block.material(), 0, bound -> 0);
        assertEquals(1, drops.size());
        ItemStack rawOre = drops.getFirst();
        assertEquals(2, rawOre.getCount());
        assertEquals(MaterialId.gt6Modern(block.material()), MaterialFormStacks.material(rawOre));
        assertNotEquals(block.asItem(), rawOre.getItem(), "the crystal block must never self-drop");
    }

    @Test void productionDropSeamUsesTheExactFortuneRangeForEveryScriptedRoll() {
        String material = "arsenopyrite";
        for (int fortune = 1; fortune <= 5; fortune++) {
            int upperExclusive = fortune * 2 + 2;
            for (int roll = 0; roll < upperExclusive; roll++) {
                int scriptedRoll = roll;
                ItemStack drop = NetherCrystalOreBlock.dropsFor(true, material, fortune, bound -> scriptedRoll).getFirst();
                assertEquals(2 + roll, drop.getCount(), "fortune=" + fortune + ", roll=" + roll);
            }
        }
    }
}
