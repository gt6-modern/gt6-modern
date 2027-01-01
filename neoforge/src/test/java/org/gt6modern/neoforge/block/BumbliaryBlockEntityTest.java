// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

/** NeoForge behavior lock for the Bumbliary machines (legacy MTE 32741 / 32007 lane). */
class BumbliaryBlockEntityTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    private BumbliaryBlockEntity basic() {
        return new BumbliaryBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BUMBLIARY.get().defaultBlockState());
    }

    private BumbliaryBlockEntity advanced() {
        return new BumbliaryBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BUMBLIARY_ADVANCED.get().defaultBlockState());
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static ItemStack beeStack(org.gt6modern.core.bee.BumbleBee bee) {
        return new BumbliaryInventoryAdapter(
            new net.neoforged.neoforge.items.ItemStackHandler(36), new java.util.Random())
            .stack(bee, 1);
    }

    @Test
    void clientMirrorDataDrivesBumbliaryMenuAndHumidityClamps() {
        assertEquals(0, BumbliaryBlockEntity.humidityPercent(-0.2F));
        assertEquals(76, BumbliaryBlockEntity.humidityPercent(0.755F));
        assertEquals(100, BumbliaryBlockEntity.humidityPercent(1.4F));

        SimpleContainerData mirror = new SimpleContainerData(BumbliaryMenu.DATA_COUNT);
        mirror.set(0, 1234);
        mirror.set(1, 600);
        mirror.set(2, 293);
        mirror.set(3, 88);
        mirror.set(4, 1);
        mirror.set(5, 1);
        mirror.set(6, 0);
        mirror.set(7, 2);
        mirror.set(8, 1);
        BumbliaryMenu menu = new BumbliaryMenu(0, new Inventory(null),
            new ItemStackHandler(36), false, mirror, ContainerLevelAccess.NULL);
        assertEquals(1234, menu.lifeTicks());
        assertEquals(600, menu.breedingCountDown());
        assertEquals(293, menu.temperatureKelvin());
        assertEquals(88, menu.humidityPercent());
        assertTrue(menu.skyExposed());
        assertTrue(menu.queenActive());
        assertFalse(menu.passiveRunning());
        assertEquals(2, menu.offspringCount());
        assertTrue(menu.advanced(), "advanced data slot selects the advanced GUI background");
        mirror.set(4, 0);
        mirror.set(5, 0);
        mirror.set(6, 1);
        assertFalse(menu.skyExposed());
        assertFalse(menu.queenActive());
        assertTrue(menu.passiveRunning());
        mirror.set(8, 0);
        assertFalse(menu.advanced(), "basic data slot selects the basic GUI background");

        BumbliaryBlockEntity be = basic();
        be.menuData().set(0, 9999);
        assertEquals(0, be.menuData().get(0), "server data slots are read-only");
    }

    @Test
    void menuDataMirrorsLifeBreedingClimateAndState() {
        BumbliaryBlockEntity be = basic();
        be.machineState().setLife(1234);
        be.machineState().setBreedingCountDown(600);
        be.machineState().offSpring().add(new org.gt6modern.core.bee.BumbleBee(
            0, BumbleMeta.PRINCESS, true, GENES));

        BumbliaryMenu menu = new BumbliaryMenu(0, new Inventory(null), be, false);
        assertEquals(1234, menu.lifeTicks());
        assertEquals(600, menu.breedingCountDown());
        assertEquals((int) org.gt6modern.core.bee.BumbliaryEnvironment.DEFAULT_TEMPERATURE,
            menu.temperatureKelvin());
        assertEquals(100, menu.humidityPercent());
        assertFalse(menu.skyExposed());
        assertTrue(menu.queenActive());
        assertTrue(menu.passiveRunning());
        assertEquals(1, menu.offspringCount());
        assertFalse(menu.advanced());
        BumbliaryMenu advancedMenu = new BumbliaryMenu(0, new Inventory(null), advanced(), false);
        assertTrue(advancedMenu.advanced());

        be.machineState().setLife(0);
        be.machineState().setBreedingCountDown(1000);
        assertFalse(menu.queenActive());
        assertTrue(menu.passiveRunning(), "breedingCountDown < 1200 counts as passively running");
        be.machineState().setBreedingCountDown(1200);
        assertFalse(menu.passiveRunning());
        assertEquals(0, menu.lifeTicks());
    }

    @Test
    void machineIdentityOwnsBothVariantsAndOneBlockEntityType() {
        assertEquals("gt6modern:bumbliary",
            BuiltInRegistries.BLOCK.getKey(Gt6Blocks.BUMBLIARY.get()).toString());
        assertEquals("gt6modern:bumbliary_advanced",
            BuiltInRegistries.BLOCK.getKey(Gt6Blocks.BUMBLIARY_ADVANCED.get()).toString());
        assertTrue(Gt6BlockEntities.BUMBLIARY.get().getValidBlocks()
            .contains(Gt6Blocks.BUMBLIARY.get()));
        assertTrue(Gt6BlockEntities.BUMBLIARY.get().getValidBlocks()
            .contains(Gt6Blocks.BUMBLIARY_ADVANCED.get()));
        assertTrue(BuiltInRegistries.MENU.containsKey(BuiltInRegistries.MENU.getKey(
            Gt6Menus.BUMBLIARY.get())));
        assertFalse(basic().advanced());
        assertTrue(advanced().advanced());
        assertEquals(36, basic().inventory().getSlots());
    }

    @Test
    void adapterRoundTripsBeeAndCombSlots() {
        BumbliaryBlockEntity be = basic();
        BumbliaryInventoryAdapter adapter = new BumbliaryInventoryAdapter(
            be.inventory(), new java.util.Random());

        BumbliaryInventory source = new BumbliaryInventory();
        var queen = new org.gt6modern.core.bee.BumbleBee(
            0, BumbleMeta.QUEEN, true, GENES);
        var drone = new org.gt6modern.core.bee.BumbleBee(
            10, BumbleMeta.DRONE, false, GENES);
        var dead = new org.gt6modern.core.bee.BumbleBee(
            20, BumbleMeta.DEAD, false, GENES);
        source.setRoyal(queen);
        source.insertDrone(drone, 5);
        source.insertDead(dead, 1);
        source.insertComb(org.gt6modern.core.bee.BumbleComb.HONEY, 3);

        adapter.write(source);
        assertEquals(queen, adapter.read().royal());
        ItemStack royalStack = be.inventory().getStackInSlot(BumbliaryInventory.SLOT_ROYAL);
        assertTrue(royalStack.getItem() instanceof org.gt6modern.neoforge.item.bumble.BumbleBeeItem);
        assertEquals(0, (int) royalStack.get(Gt6DataComponents.BUMBLE_SPECIES.get()));

        BumbliaryInventory restored = adapter.read();
        var droneStack = restored.dedicatedDrone().get(0);
        assertEquals(drone, droneStack.bee());
        assertEquals(5, droneStack.count());
        assertEquals(dead, restored.deadSlots().get(0).bee());
        assertEquals(org.gt6modern.core.bee.BumbleComb.HONEY,
            restored.combSlots().get(0).comb());
        assertEquals(3, restored.combSlots().get(0).count());
    }

    @Test
    void adapterFallsBackToOutsiderPlainsGenesForUnlabeledBees() {
        BumbliaryBlockEntity be = basic();
        ItemStack drone = new ItemStack(Gt6BumbleItems.DRONE.get());
        drone.set(Gt6DataComponents.BUMBLE_SPECIES.get(), 0);
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_DRONE, drone);
        BumbliaryInventory inv = new BumbliaryInventoryAdapter(
            be.inventory(), new java.util.Random()).read();
        org.junit.jupiter.api.Assertions.assertNotNull(inv.dedicatedDrone().get(0));
        org.junit.jupiter.api.Assertions.assertNotNull(
            inv.dedicatedDrone().get(0).bee().genes());
    }

    @Test
    void persistenceRoundTripKeepsCountersAndInventory() {
        RegistryAccess access = registries();
        BumbliaryBlockEntity source = basic();
        source.machineState().setLife(2400);
        source.machineState().setBreedingCountDown(600);
        source.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL,
            beeStack(new org.gt6modern.core.bee.BumbleBee(0, BumbleMeta.QUEEN, false, GENES)));

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, access);
        BumbliaryBlockEntity restored = basic();
        restored.loadAdditional(saved, access);
        assertEquals(2400, restored.machineState().life());
        assertEquals(600, restored.machineState().breedingCountDown());
        assertTrue(restored.inventory()
            .getStackInSlot(BumbliaryInventory.SLOT_ROYAL)
            .is(Gt6BumbleItems.QUEEN.get()));

        CompoundTag malformed = new CompoundTag();
        CompoundTag data = new CompoundTag();
        data.putInt("schema", 99);
        malformed.put("gt6modern_bumbliary", data);
        BumbliaryBlockEntity rejected = basic();
        rejected.loadAdditional(malformed, access);
        assertTrue(rejected.inventory().getStackInSlot(0).isEmpty());
        assertEquals(0, rejected.machineState().life());
    }

    @Test
    void pendingOffspringSurviveSaveAndReload() {
        BumbliaryBlockEntity be = basic();
        be.machineState().setLife(1200);
        be.machineState().setBreedingCountDown(600);
        be.machineState().offSpring().add(
            new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.PRINCESS, false, GENES));
        be.machineState().offSpring().add(
            new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.DRONE, false, GENES));

        CompoundTag saved = new CompoundTag();
        be.saveAdditional(saved, registries());
        assertTrue(saved.getCompound("gt6modern_bumbliary").getCompound("state")
            .contains("offspring"), "schema v2 persists the offspring buffer");

        BumbliaryBlockEntity restored = basic();
        restored.loadAdditional(saved, registries());
        assertEquals(1200, restored.machineState().life());
        assertEquals(2, restored.machineState().offSpring().size());
        assertEquals(BumbleMeta.PRINCESS,
            restored.machineState().offSpring().get(0).caste());
        assertEquals(10, restored.machineState().offSpring().get(1).speciesId());
    }

    @Test
    void royalSlotHoldsAtMostOneBee() {
        BumbliaryBlockEntity be = basic();
        assertEquals(1, be.inventory().getSlotLimit(BumbliaryInventory.SLOT_ROYAL),
            "legacy getInventoryStackLimitGUI: the royal slot caps at 1");
        assertTrue(be.inventory().getSlotLimit(BumbliaryInventory.SLOT_DRONE) > 1,
            "only the royal slot is capped");
        // Fill the royal slot first: an empty slot accepts exactly one bee,
        // the SECOND bee must be handed back instead of silently merged.
        ItemStack first = be.inventory().insertItem(
            BumbliaryInventory.SLOT_ROYAL, beeStack(
                new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.QUEEN, false, GENES)),
            false);
        assertTrue(first.isEmpty(), "an empty royal slot accepts exactly one bee");
        ItemStack second = be.inventory().insertItem(
            BumbliaryInventory.SLOT_ROYAL, beeStack(
                new org.gt6modern.core.bee.BumbleBee(20, BumbleMeta.QUEEN, false, GENES)),
            false);
        assertTrue(!second.isEmpty(),
            "an excess queen stays in the handed-back stack instead of vanishing");
    }

    @Test
    void angerUsesLegacyCooldownsPerVariant() {
        BumbliaryBlockEntity basic = basic();
        basic.angerByPlayer();
        assertEquals(6000, basic.machineState().breedingCountDown());
        BumbliaryBlockEntity adv = advanced();
        adv.angerByPlayer();
        assertEquals(1200, adv.machineState().breedingCountDown());
    }

    @Test
    void breakContentsKillEveryCagedBeeWhileAQueenIsRunning() {
        BumbliaryBlockEntity be = basic();
        be.machineState().setLife(1200);
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL,
            beeStack(new org.gt6modern.core.bee.BumbleBee(0, BumbleMeta.QUEEN, false, GENES)));
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_DRONE,
            beeStack(new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.DRONE, false, GENES)));
        be.inventory().setStackInSlot(BumbliaryInventory.DRONE_SLOTS[0],
            beeStack(new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.PRINCESS, false, GENES)));
        var dropped = be.breakContents();
        assertEquals(3, dropped.size());
        for (ItemStack stack : dropped) {
            assertTrue(stack.is(Gt6BumbleItems.DEAD.get()),
                "legacy breakDrop kills while mLife > 0, including the dedicated drone slot");
        }
    }

    @Test
    void breakContentsWithoutARunningQueenKeepsBeesAlive() {
        BumbliaryBlockEntity be = basic();
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL,
            beeStack(new org.gt6modern.core.bee.BumbleBee(0, BumbleMeta.PRINCESS, false, GENES)));
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_DRONE,
            beeStack(new org.gt6modern.core.bee.BumbleBee(10, BumbleMeta.DRONE, false, GENES)));
        assertEquals(0, be.machineState().life(), "no queen is running");
        var dropped = be.breakContents();
        assertEquals(2, dropped.size());
        assertFalse(dropped.stream().anyMatch(stack -> stack.is(Gt6BumbleItems.DEAD.get())),
            "legacy breakDrop leaves bees alive when mLife == 0");
    }

    @Test
    void insectHazmatSuitIdsCoverTheInsectAndUniversalFamilies() {
        for (String family : new String[] {"insect", "universal"}) {
            for (String part : new String[] {"head", "chest", "legs", "boots"}) {
                assertTrue(BumbliaryBlockEntity.isInsectHazmat(
                    "gt6modern:standalone_armor_hazmat_" + family + "_" + part));
            }
        }
        assertFalse(BumbliaryBlockEntity.isInsectHazmat(
            "gt6modern:standalone_armor_hazmat_heat_head"));
        assertFalse(BumbliaryBlockEntity.isInsectHazmat(
            "gt6modern:standalone_armor_hazmat_biochemgas_chest"));
        assertFalse(BumbliaryBlockEntity.isInsectHazmat("minecraft:leather_helmet"));
    }

    @Test
    void combItemsFollowTheLegacyFamilyTable() {
        assertEquals(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.HONEY),
            Gt6BumbleCombs.itemForMeta(0 + BumbleMeta.QUEEN));
        assertEquals(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.WATER),
            Gt6BumbleCombs.itemForMeta(100 + BumbleMeta.QUEEN));
        assertEquals(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.MILITARY),
            Gt6BumbleCombs.itemForMeta(10500 + BumbleMeta.QUEEN));
        assertEquals(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.CRYO),
            Gt6BumbleCombs.itemForMeta(20100 + BumbleMeta.QUEEN));
    }

    @Test
    void automationExtractsDeadSlotsOnlyOnTheBasicMachine() {
        BumbliaryBlockEntity be = basic();
        be.inventory().setStackInSlot(BumbliaryInventory.COMB_SLOTS[0],
            new ItemStack(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.HONEY), 2));
        be.inventory().setStackInSlot(BumbliaryInventory.DEAD_SLOTS[0],
            beeStack(new org.gt6modern.core.bee.BumbleBee(20, BumbleMeta.DEAD, false, GENES)));
        BumbliaryAutomationHandler handler = be.automationHandler();

        assertEquals(BumbliaryInventory.DEAD_SLOTS.length, handler.getSlots());
        assertEquals(BumbliaryInventory.DEAD_SLOTS[0], handler.inventorySlot(0));
        assertTrue(handler.getStackInSlot(0).is(Gt6BumbleItems.DEAD.get()));

        ItemStack offered = new ItemStack(Gt6BumbleItems.DRONE.get());
        assertFalse(handler.isItemValid(0, offered));
        assertEquals(offered, handler.insertItem(0, offered, false),
            "legacy canInsertItem2 is false");

        assertEquals(1, handler.extractItem(0, 1, true).getCount());
        assertEquals(1, handler.extractItem(0, 1, false).getCount());
        assertTrue(be.inventory().getStackInSlot(BumbliaryInventory.DEAD_SLOTS[0]).isEmpty());
        // The comb slot stays untouchable on the basic machine (legacy SLOTS_DEAD only).
        assertTrue(be.inventory().getStackInSlot(BumbliaryInventory.COMB_SLOTS[0])
            .is(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.HONEY)));
    }

    @Test
    void automationAlsoExtractsCombSlotsOnTheAdvancedMachine() {
        BumbliaryBlockEntity adv = advanced();
        adv.inventory().setStackInSlot(BumbliaryInventory.COMB_SLOTS[0],
            new ItemStack(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.HONEY), 2));
        BumbliaryAutomationHandler handler = adv.automationHandler();

        assertEquals(BumbliaryInventory.COMB_SLOTS.length + BumbliaryInventory.DEAD_SLOTS.length,
            handler.getSlots());
        assertTrue(handler.getStackInSlot(0)
            .is(Gt6BumbleCombs.item(org.gt6modern.core.bee.BumbleComb.HONEY)));
        assertEquals(2, handler.extractItem(0, 2, false).getCount());
        assertTrue(adv.inventory().getStackInSlot(BumbliaryInventory.COMB_SLOTS[0]).isEmpty());
    }
}
