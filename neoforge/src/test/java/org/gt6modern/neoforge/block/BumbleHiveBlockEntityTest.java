// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.junit.jupiter.api.Test;

/** NeoForge behavior lock for the legacy bumblehive block entity (MTE 32755-32764 lane). */
class BumbleHiveBlockEntityTest {

    private BumbleHiveBlockEntity fresh() {
        return new BumbleHiveBlockEntity(BlockPos.ZERO, Gt6Blocks.BUMBLE_HIVE.get().defaultBlockState());
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static ItemStack bee(int speciesId, boolean scanned) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SPECIES.get(), speciesId);
        stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        return stack;
    }

    @Test
    void hiveIdentityOwnsNineSlotsAndItsBlockEntity() {
        BumbleHiveBlock hive = Gt6Blocks.BUMBLE_HIVE.get();

        assertEquals("gt6modern:bumble_hive", BuiltInRegistries.BLOCK.getKey(hive).toString());
        assertEquals(Set.of(hive), Gt6BlockEntities.BUMBLE_HIVE.get().getValidBlocks());
        assertEquals(9, fresh().inventory().getSlots());
        assertTrue(BuiltInRegistries.ITEM.containsKey(Gt6Blocks.BUMBLE_HIVE_ID));
    }

    @Test
    void legacyMaterialAnchorsPumpkinHardnessAndWoodTierFlammability() {
        BumbleHiveBlock hive = Gt6Blocks.BUMBLE_HIVE.get();

        assertEquals(Blocks.CARVED_PUMPKIN.defaultDestroyTime(), hive.defaultDestroyTime());
        assertEquals(Blocks.CARVED_PUMPKIN.getExplosionResistance(), hive.getExplosionResistance(), 1e-6);
        BlockState state = hive.defaultBlockState();
        assertTrue(hive.isFlammable(state, null, BlockPos.ZERO, net.minecraft.core.Direction.UP));
        assertEquals(300, hive.getFlammability(state, null, BlockPos.ZERO, net.minecraft.core.Direction.UP));
        assertEquals(300, hive.getFireSpreadSpeed(state, null, BlockPos.ZERO, net.minecraft.core.Direction.UP));
    }

    @Test
    void playerHarvestDropsContentsExactlyOnceAndEmptiesTheHive() {
        BumbleHiveBlockEntity hive = fresh();
        hive.inventory().setStackInSlot(0, bee(0, false));
        hive.inventory().setStackInSlot(8, bee(610, true));

        List<ItemStack> dropped = hive.harvestContents();
        assertEquals(2, dropped.size());
        assertEquals(0, hive.harvestContents().size(), "second harvest must not duplicate");
        for (int slot = 0; slot < hive.inventory().getSlots(); slot++) {
            assertTrue(hive.inventory().getStackInSlot(slot).isEmpty());
        }
    }

    @Test
    void hiveIsDragonImmuneLikeTheLegacyCanEntityDestroy() throws Exception {
        try (java.io.InputStream in = getClass()
                .getResourceAsStream("/data/minecraft/tags/block/dragon_immune.json")) {
            assertTrue(in != null, "dragon_immune block tag resource must exist");
            String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            // Legacy MultiTileEntityBumbleHive.java:91 canEntityDestroy refuses the dragon;
            // the vanilla dragon-immune tag is the modern carrier for that rule.
            assertTrue(text.contains("\"gt6modern:bumble_hive\""),
                "the bumble hive must be listed as dragon immune");
        }
    }

    @Test
    void persistenceRoundTripSurvivesAndMalformedSchemaStaysEmpty() {
        RegistryAccess registries = registries();
        BumbleHiveBlockEntity source = fresh();
        source.inventory().setStackInSlot(3, bee(300, true));

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, registries);
        BumbleHiveBlockEntity restored = fresh();
        restored.loadAdditional(saved, registries);
        assertEquals(bee(300, true).getItem(), restored.inventory().getStackInSlot(3).getItem());
        assertEquals(bee(300, true).getComponents(), restored.inventory().getStackInSlot(3).getComponents());

        CompoundTag malformed = new CompoundTag();
        CompoundTag data = new CompoundTag();
        data.putInt("schema", 99);
        data.put("inventory", new CompoundTag());
        malformed.put("gt6modern_bumble_hive", data);
        BumbleHiveBlockEntity rejected = fresh();
        rejected.loadAdditional(malformed, registries);
        assertTrue(rejected.inventory().getStackInSlot(0).isEmpty());

        BumbleHiveBlockEntity missing = fresh();
        missing.loadAdditional(new CompoundTag(), registries);
        assertTrue(missing.inventory().getStackInSlot(0).isEmpty());
    }
}
