// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialChestOpenersTest {
    private static MachineBlockEntity host() { return host("0177"); }
    private static MachineBlockEntity host(String tail) {
        MachineBlock block = (MachineBlock) Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/storage_item/" + tail)).get();
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    @Test void lidMovesByTenthsInterpolatesAndSoundsOnlyAtSourceThresholds() {
        for (String tail : java.util.List.of("0177", "500178", "526", "550", "32745")) {
        var lid = new MaterialChestOpeners(host(tail));
        lid.receive(2);
        assertNull(lid.advanceLid());
        assertEquals(0.1F, lid.openness(1), 0.00001F);
        assertEquals(0.05F, lid.openness(0.5F), 0.00001F);
        assertSame(SoundEvents.CHEST_OPEN, lid.advanceLid());
        var sounds = new ArrayList<SoundEvent>();
        for (int i = 0; i < 15; i++) { var sound = lid.advanceLid(); if (sound != null) sounds.add(sound); }
        assertTrue(sounds.isEmpty()); assertEquals(1, lid.openness(1));
        lid.receive(1);
        assertNull(lid.advanceLid()); assertEquals(1, lid.openness(1));
        lid.receive(0);
        for (int i = 0; i < 15; i++) { var sound = lid.advanceLid(); if (sound != null) sounds.add(sound); }
        assertEquals(java.util.List.of(SoundEvents.CHEST_CLOSE), sounds);
        assertEquals(0, lid.openness(1));
        }
    }
    @Test void reopenDuringCloseKeepsContinuousPositionAndNoDuplicateThresholdSound() {
        var lid = new MaterialChestOpeners(host()); lid.receive(1);
        for (int i = 0; i < 10; i++) lid.advanceLid();
        lid.receive(0); lid.advanceLid(); lid.advanceLid();
        float before = lid.openness(1); lid.receive(1);
        assertNull(lid.advanceLid()); assertEquals(before + 0.1F, lid.openness(1), 0.00001F);
    }
    @Test void compactUpdateHasNoChestContentsAndWorldSaveHasNoTransientOpenerState() {
        for (String tail : java.util.List.of("0177", "32745")) {
            var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
            var host = host(tail); host.chest().setItem(0, new ItemStack(Items.DIAMOND, 63));
            var update = host.getUpdateTag(registries);
            assertTrue(update.contains("gt6modern_chest_openers"));
            assertFalse(update.contains("catalog_chest"));
            CompoundTag world = host.saveWithoutMetadata(registries);
            assertFalse(world.getCompound("gt6modern_machine").contains("gt6modern_chest_openers"));
            var restored = host(tail); restored.loadAdditional(world, registries);
            assertEquals(0, restored.materialChestOpenerCount());
            assertEquals(63, restored.chest().getItem(0).getCount());
        }
    }
}
