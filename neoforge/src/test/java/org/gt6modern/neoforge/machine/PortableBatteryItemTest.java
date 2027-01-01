// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * Contract coverage for {@link PortableBatteryItem} against real registered
 * catalog block items, the live battery-box inventory handler, and the
 * versioned persistence boundary.
 */
class PortableBatteryItemTest {

    private static final int EU8 = 14000;            // EU, capacity 16000, window 1..16
    private static final int EU32 = 14001;           // EU, capacity 64000, window 16..64
    private static final int LU8 = 14500;            // LU family
    private static final int EMPTY_POWER = 14700;    // one-way empty variant
    private static final int FILLED_POWER = 14701;   // one-way filled variant

    private static final int EU_HOST = 10080;        // EU box tier 0, 4 slots
    private static final int LU_HOST = 10130;        // light charger tier 0, 4 slots

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static MachineCatalogEntry entryFor(int legacyId) {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        assertFalse(matches.isEmpty(), "catalog entry for legacy id " + legacyId);
        return matches.get(0);
    }

    private static BlockItem blockItemFor(int legacyId) {
        MachineCatalogEntry entry = entryFor(legacyId);
        ResourceLocation id = ResourceLocation.parse(entry.id().toString());
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertNotNull(block, "registered block for " + legacyId);
        return (BlockItem) block.asItem();
    }

    private static ItemStack cell(int legacyId) {
        return new ItemStack(blockItemFor(legacyId));
    }

    private static BatteryBoxBlockEntity box(int legacyId) {
        MachineCatalogEntry entry = entryFor(legacyId);
        ResourceLocation id = ResourceLocation.parse(entry.id().toString());
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertNotNull(block, "registered box block for " + legacyId);
        BlockState state = block.defaultBlockState();
        return new BatteryBoxBlockEntity(BlockPos.ZERO, state);
    }

    private static BatteryItemEnergy energyOf(ItemStack stack) {
        return stack.get(Gt6DataComponents.BATTERY_ENERGY.get());
    }

    // ------------------------------------------------------------------
    // 1. Factory identity: only shipped battery block items grant capability.
    // ------------------------------------------------------------------
    @Test
    void factoryRejectsOrdinaryAndEmptyStacks() {
        assertNull(PortableBatteryItem.of(null), "null stack has no capability");
        assertNull(PortableBatteryItem.of(ItemStack.EMPTY), "empty stack has no capability");
        assertNull(PortableBatteryItem.of(new ItemStack(Items.REDSTONE)),
            "unrecognised ordinary item has no capability");

        ItemStack carrier = new ItemStack(Items.REDSTONE);
        carrier.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(100, 1000));
        assertNull(PortableBatteryItem.of(carrier),
            "component on an unrecognised item must not grant capability");

        assertNotNull(PortableBatteryItem.of(cell(EU8)), "registered EU cell is a portable battery");
    }

    // ------------------------------------------------------------------
    // 2. Family windows: EU8 1..16, EU32 16..64; family/voltage/count gating.
    // ------------------------------------------------------------------
    @Test
    void capabilityGatesFamilyVoltageAndCount() {
        PortableBatteryItem eu8 = PortableBatteryItem.of(cell(EU8));
        PortableBatteryItem eu32 = PortableBatteryItem.of(cell(EU32));
        assertNotNull(eu8);
        assertNotNull(eu32);

        assertTrue(eu8.acceptsFamily(StarterEnergyTypes.ELECTRICITY), "EU8 accepts EU");
        assertFalse(eu8.acceptsFamily(StarterEnergyTypes.LIGHT), "EU8 rejects LU");
        assertFalse(eu8.acceptsFamily(null), "null family rejected");

        ItemStack eu8Stack = cell(EU8);
        // EU8 window 1..16: 1 and 16 are legal, 0 and 17 are not.
        assertTrue(eu8.canInject(eu8Stack, StarterEnergyTypes.ELECTRICITY, 1), "EU8 min legal");
        assertTrue(eu8.canInject(eu8Stack, StarterEnergyTypes.ELECTRICITY, 4), "EU8 packet4 legal");
        assertTrue(eu8.canInject(eu8Stack, StarterEnergyTypes.ELECTRICITY, 16), "EU8 max legal");
        assertFalse(eu8.canInject(eu8Stack, StarterEnergyTypes.ELECTRICITY, 0), "EU8 below min invalid");
        assertFalse(eu8.canInject(eu8Stack, StarterEnergyTypes.ELECTRICITY, 17), "EU8 above max invalid");
        assertFalse(eu8.canInject(eu8Stack, StarterEnergyTypes.LIGHT, 8), "EU8 wrong family");
        assertFalse(eu8.canInject(eu8Stack.copyWithCount(2), StarterEnergyTypes.ELECTRICITY, 8),
            "EU8 count 2 rejected");

        ItemStack eu32Stack = cell(EU32);
        // EU32 window 16..64: 15 and 65 invalid, 16 and 64 legal.
        assertFalse(eu32.canInject(eu32Stack, StarterEnergyTypes.ELECTRICITY, 15), "EU32 below min invalid");
        assertFalse(eu32.canInject(eu32Stack, StarterEnergyTypes.ELECTRICITY, 65), "EU32 above max invalid");
        assertTrue(eu32.canInject(eu32Stack, StarterEnergyTypes.ELECTRICITY, 16), "EU32 min legal");
        assertTrue(eu32.canInject(eu32Stack, StarterEnergyTypes.ELECTRICITY, 64), "EU32 max legal");

        assertTrue(eu8.canExtract(eu8Stack, StarterEnergyTypes.ELECTRICITY, 8), "EU8 extract legal window");
        assertFalse(eu8.canExtract(eu8Stack, StarterEnergyTypes.ELECTRICITY, 0), "EU8 extract below min");
        assertFalse(eu8.canExtract(eu8Stack.copyWithCount(2), StarterEnergyTypes.ELECTRICITY, 8),
            "EU8 extract count 2 rejected");
        assertFalse(eu8.canExtract(eu8Stack, StarterEnergyTypes.LIGHT, 8), "EU8 extract wrong family");

        PortableBatteryItem lu8 = PortableBatteryItem.of(cell(LU8));
        assertNotNull(lu8);
        assertFalse(lu8.acceptsFamily(StarterEnergyTypes.ELECTRICITY), "LU cell rejects EU");
        assertTrue(lu8.acceptsFamily(StarterEnergyTypes.LIGHT), "LU cell accepts LU");
    }

    // ------------------------------------------------------------------
    // 3. Rec cap, whole packets, conservation, forged-capacity clamp.
    // ------------------------------------------------------------------
    @Test
    void injectionAndExtractionAreCappedAndConserveCharge() {
        PortableBatteryItem eu8 = PortableBatteryItem.of(cell(EU8));
        assertNotNull(eu8);

        // units 1_000_000 from empty: rec 8 limits to 8 packets of 8 = 64.
        ItemStack injectStack = cell(EU8);
        long filled = eu8.inject(injectStack, StarterEnergyTypes.ELECTRICITY, 8, 1_000_000);
        assertEquals(64, filled, "rec-8 cap limits to 8 packets");
        assertEquals(64, eu8.storedFor(injectStack), "stored equals injected");
        BatteryItemEnergy component = energyOf(injectStack);
        assertNotNull(component);
        assertEquals(16_000, component.capacity(), "written capacity pinned to catalog");

        // Non-multiple request moves only whole packets.
        ItemStack partial = cell(EU8);
        assertEquals(56, eu8.inject(partial, StarterEnergyTypes.ELECTRICITY, 8, 60), "60 -> 7 packets");
        assertEquals(56, eu8.storedFor(partial));

        // Extract EU8 at 8 from 1000 with units 320: rec 8 -> 8 packets = 64.
        ItemStack drainStack = cell(EU8);
        eu8.write(drainStack, 1000);
        PortableBatteryItem.Transfer transfer =
            eu8.extract(drainStack, StarterEnergyTypes.ELECTRICITY, 8, 320);
        assertEquals(64, transfer.units(), "rec-8 cap limits extraction");
        assertEquals(1000 - 64, eu8.storedFor(drainStack), "charge conserved across drain");

        // Forged component capacity is ignored; clamp to catalog capacity.
        ItemStack forged = cell(EU8);
        forged.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(999_999, 999_999));
        assertEquals(16_000, eu8.storedFor(forged), "forged capacity clamped to catalog");
        BatteryItemEnergy normalized = eu8.normalized(999_999);
        assertEquals(16_000, normalized.stored());
        assertEquals(16_000, normalized.capacity());

        // Headroom: stored 15989 + one 8-unit packet = 15997, not capacity.
        ItemStack nearFull = cell(EU8);
        eu8.write(nearFull, 15_989);
        long added = eu8.inject(nearFull, StarterEnergyTypes.ELECTRICITY, 8, 320);
        assertEquals(8, added, "one 8-unit packet fits before rec/headroom cap");
        assertEquals(15_997, eu8.storedFor(nearFull), "headroom respected, not overfilled");
    }

    private static final int EMPTY_IV_POWER_CELL = 14600;
    private static final int FILLED_IV_POWER_CELL = 14601;
    private static final long IV_PACKET = 8192L;
    private static final long IV_CAPACITY = 1_024_000_000L;

    @Test
    void suppliedIvPowerCellUsesExactOneWayWindowAndItsOwnCollapseIdentity() {
        var filled = cell(FILLED_IV_POWER_CELL);
        var empty = cell(EMPTY_IV_POWER_CELL);
        var adapter = PortableBatteryItem.of(filled);
        var emptyAdapter = PortableBatteryItem.of(empty);
        assertNotNull(adapter);
        assertNotNull(emptyAdapter);
        assertEquals(IV_CAPACITY, adapter.capacity());
        assertEquals(IV_CAPACITY, adapter.storedFor(filled));
        assertEquals(0, emptyAdapter.capacity());
        assertTrue(adapter.canExtract(filled, StarterEnergyTypes.ELECTRICITY, 1));
        assertTrue(adapter.canExtract(filled, StarterEnergyTypes.ELECTRICITY, IV_PACKET));
        assertFalse(adapter.canExtract(filled, StarterEnergyTypes.ELECTRICITY, IV_PACKET + 1));
        assertFalse(adapter.canExtract(filled, StarterEnergyTypes.LIGHT, IV_PACKET));
        assertFalse(adapter.canExtract(filled.copyWithCount(2), StarterEnergyTypes.ELECTRICITY, IV_PACKET));
        assertEquals(0, adapter.inject(filled, StarterEnergyTypes.ELECTRICITY, IV_PACKET, IV_PACKET));
        assertEquals(0, emptyAdapter.extract(empty, StarterEnergyTypes.ELECTRICITY, IV_PACKET, IV_PACKET).units());
        var partial = adapter.extract(filled, StarterEnergyTypes.ELECTRICITY, IV_PACKET, IV_PACKET);
        assertEquals(IV_PACKET, partial.units());
        assertEquals(IV_CAPACITY - IV_PACKET, adapter.storedFor(partial.stack()));

        // 独立单元测试直接定位最后一个包的边界，不冒充生存充电证据。
        adapter.write(filled, IV_PACKET + 1);
        filled.set(DataComponents.CUSTOM_NAME, Component.literal("iv-cell"));
        var collapsed = adapter.extract(filled, StarterEnergyTypes.ELECTRICITY, IV_PACKET, IV_PACKET);
        assertEquals(IV_PACKET, collapsed.units());
        assertSame(blockItemFor(EMPTY_IV_POWER_CELL), collapsed.stack().getItem());
        assertEquals(Component.literal("iv-cell"), collapsed.stack().get(DataComponents.CUSTOM_NAME));
        assertEquals(0, energyOf(collapsed.stack()).stored());
        assertEquals(0, energyOf(collapsed.stack()).capacity());
    }

    // ------------------------------------------------------------------
    // 4. Default states: filledOnPlace full, explicit zero honoured.
    // ------------------------------------------------------------------
    @Test
    void defaultStatesAndExplicitZeroAreHonoured() {
        PortableBatteryItem eu32 = PortableBatteryItem.of(cell(EU32));
        PortableBatteryItem filled = PortableBatteryItem.of(cell(FILLED_POWER));
        assertNotNull(eu32);
        assertNotNull(filled);

        assertEquals(0, eu32.storedFor(cell(EU32)), "ordinary cell defaults empty");
        assertEquals(64_000, eu32.capacity(), "EU32 catalog capacity");

        // filledOnPlace row defaults to full even without a component.
        assertEquals(3_200_000, filled.storedFor(cell(FILLED_POWER)),
            "filledOnPlace defaults to catalog capacity");

        // Explicit zero on a filledOnPlace cell must not be treated as absent.
        ItemStack zeroed = cell(FILLED_POWER);
        filled.write(zeroed, 0);
        assertEquals(0, filled.storedFor(zeroed), "explicit zero honoured on filledOnPlace cell");
    }

    // ------------------------------------------------------------------
    // 5. Power cell: refuses injection; drains and collapses to empty variant.
    // ------------------------------------------------------------------
    @Test
    void powerCellRefusesInjectionAndCollapsesToEmptyVariant() {
        PortableBatteryItem emptyPower = PortableBatteryItem.of(cell(EMPTY_POWER));
        PortableBatteryItem filledPower = PortableBatteryItem.of(cell(FILLED_POWER));
        assertNotNull(emptyPower);
        assertNotNull(filledPower);

        ItemStack emptyStack = cell(EMPTY_POWER);
        assertFalse(emptyPower.canInject(emptyStack, StarterEnergyTypes.ELECTRICITY, 8),
            "empty variant refuses injection");
        assertEquals(0, emptyPower.inject(emptyStack, StarterEnergyTypes.ELECTRICITY, 8, 8),
            "empty variant inject moves nothing");

        ItemStack filledStack = cell(FILLED_POWER);
        assertFalse(filledPower.canInject(filledStack, StarterEnergyTypes.ELECTRICITY, 8),
            "filled variant also refuses injection");
        assertEquals(0, filledPower.inject(filledStack, StarterEnergyTypes.ELECTRICITY, 8, 8),
            "filled variant inject moves nothing");

        // 700 charge, packet 512, units 512 -> 512 drained then collapse.
        ItemStack named = cell(FILLED_POWER);
        filledPower.write(named, 700);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("kept-name"));

        PortableBatteryItem.Transfer transfer =
            filledPower.extract(named, StarterEnergyTypes.ELECTRICITY, 512, 512);
        assertEquals(512, transfer.units(), "512 units drained from 700");

        ItemStack replacement = transfer.stack();
        assertNotSame(named, replacement, "collapse returns a replacement stack");
        assertSame(blockItemFor(EMPTY_POWER), replacement.getItem(), "collapsed to empty variant item");
        assertEquals(Component.literal("kept-name"), replacement.get(DataComponents.CUSTOM_NAME),
            "custom name preserved");
        BatteryItemEnergy collapsed = energyOf(replacement);
        assertNotNull(collapsed);
        assertEquals(0, collapsed.stored(), "collapsed cell is empty");
        assertEquals(0, collapsed.capacity(), "empty variant capacity is zero");
    }

    // ------------------------------------------------------------------
    // 6. Live handler: family-only admission, stack-of-two remainder, rejects.
    // ------------------------------------------------------------------
    @Test
    void handlerAdmitsFamilyOnlyAndHandlesStackedInput() {
        BatteryBoxBlockEntity euBox = box(EU_HOST);
        var euHandler = euBox.itemHandler(null);

        ItemStack euCell = cell(EU8);
        assertTrue(euHandler.isItemValid(0, euCell), "EU box admits EU cell");
        assertTrue(euHandler.isItemValid(0, cell(EU32)), "EU box admits any EU cell (family only)");
        assertFalse(euHandler.isItemValid(0, cell(LU8)), "EU box rejects LU cell");

        ItemStack unknown = new ItemStack(Items.REDSTONE);
        unknown.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(0, 100));
        assertFalse(euHandler.isItemValid(0, unknown), "component-only carrier not admitted");

        // Wrong-family insert: simulate and actual both return full input, slot empty.
        ItemStack luInput = cell(LU8);
        ItemStack luSim = euHandler.insertItem(0, luInput, true);
        assertEquals(luInput.getCount(), luSim.getCount(), "simulate wrong family returns full input");
        ItemStack luExec = euHandler.insertItem(0, luInput, false);
        assertEquals(luInput.getCount(), luExec.getCount(), "execute wrong family returns full input");
        assertTrue(euHandler.getStackInSlot(0).isEmpty(), "slot stays empty after rejection");

        // LU box rejects EU.
        BatteryBoxBlockEntity luBox = box(LU_HOST);
        var luHandler = luBox.itemHandler(null);
        assertFalse(luHandler.isItemValid(0, cell(EU8)), "LU box rejects EU cell");
        ItemStack euBadInput = cell(EU8);
        assertEquals(euBadInput.getCount(), luHandler.insertItem(0, euBadInput, true).getCount(),
            "LU box simulate rejects EU");
        assertEquals(euBadInput.getCount(), luHandler.insertItem(0, euBadInput, false).getCount(),
            "LU box execute rejects EU");
        assertTrue(luHandler.getStackInSlot(0).isEmpty(), "LU slot stays empty");

        // Stack-of-two valid same family: one remainder, original unchanged.
        BatteryBoxBlockEntity stacked = box(EU_HOST);
        var stackedHandler = stacked.itemHandler(null);
        ItemStack incoming = cell(EU8);
        incoming.setCount(2);
        ItemStack simRemainder = stackedHandler.insertItem(0, incoming, true);
        assertEquals(1, simRemainder.getCount(), "simulate leaves one remainder");
        assertTrue(stackedHandler.getStackInSlot(0).isEmpty(), "simulate does not mutate slot");
        ItemStack execRemainder = stackedHandler.insertItem(0, incoming, false);
        assertEquals(1, execRemainder.getCount(), "execute leaves one remainder");
        assertEquals(2, incoming.getCount(), "input stack unchanged");
        assertEquals(1, stackedHandler.getStackInSlot(0).getCount(), "slot holds one item");
        assertNull(energyOf(stackedHandler.getStackInSlot(0)), "admission does not synthesize component");
    }

    // ------------------------------------------------------------------
    // 7. Versioned persistence: energy + recognised and carrier slots round-trip.
    // ------------------------------------------------------------------
    @Test
    void persistedPayloadRoundTripsEnergyAndSlots() {
        BatteryBoxBlockEntity donor = box(EU_HOST);
        CompoundTag tag = new CompoundTag();
        donor.saveAdditional(tag, registries());

        CompoundTag data = tag.getCompound("gt6modern_battery_box");
        ListTag slots = data.getList("slots", Tag.TAG_COMPOUND);
        assertEquals(4, slots.size(), "EU box has 4 slots");

        // Index 0: charged LU cell (persisted wrong family must survive).
        ItemStack luCharged = cell(LU8);
        luCharged.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(123, 3_200_000));
        slots.set(0, luCharged.save(registries()));

        // Index 1: component-only redstone carrier.
        ItemStack carrier = new ItemStack(Items.REDSTONE);
        carrier.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(5, 100));
        slots.set(1, carrier.save(registries()));

        // Index 2: fresh untagged EU cell.
        ItemStack fresh = cell(EU32);
        slots.set(2, fresh.save(registries()));

        data.putLong("energy", 7L);

        BatteryBoxBlockEntity receiver = box(EU_HOST);
        receiver.loadAdditional(tag, registries());
        assertEquals(7L, receiver.energyStored(), "persisted box energy restored");

        var handler = receiver.itemHandler(null);
        ItemStack slot0 = handler.getStackInSlot(0);
        ItemStack slot1 = handler.getStackInSlot(1);
        ItemStack slot2 = handler.getStackInSlot(2);
        assertTrue(ItemStack.isSameItemSameComponents(slot0, luCharged), "LU cell preserved");
        assertTrue(ItemStack.isSameItemSameComponents(slot1, carrier), "carrier preserved");
        assertTrue(ItemStack.isSameItemSameComponents(slot2, fresh), "fresh EU cell preserved");
        assertTrue(handler.getStackInSlot(3).isEmpty(), "empty slot stays empty");

        // Re-save and reload: identical results.
        CompoundTag resaved = new CompoundTag();
        receiver.saveAdditional(resaved, registries());
        BatteryBoxBlockEntity reloaded = box(EU_HOST);
        reloaded.loadAdditional(resaved, registries());
        var reloadedHandler = reloaded.itemHandler(null);
        assertTrue(ItemStack.isSameItemSameComponents(reloadedHandler.getStackInSlot(0), luCharged),
            "second save preserves LU cell");
        assertTrue(ItemStack.isSameItemSameComponents(reloadedHandler.getStackInSlot(1), carrier),
            "second save preserves carrier");
        assertTrue(ItemStack.isSameItemSameComponents(reloadedHandler.getStackInSlot(2), fresh),
            "second save preserves fresh EU cell");
        assertEquals(7L, reloaded.energyStored(), "energy survives re-save");

        // Extraction returns the persisted slots unchanged (inert behind guards).
        assertEquals(1, reloadedHandler.extractItem(0, 1, false).getCount(), "LU cell extractable");
        assertEquals(1, reloadedHandler.extractItem(1, 1, false).getCount(), "carrier extractable");
        assertEquals(1, reloadedHandler.extractItem(2, 1, false).getCount(), "fresh cell extractable");
    }

    // ------------------------------------------------------------------
    // 8. Direct transfer path: rejects foreign family, count2, voltage17,
    //    units7 at packet8 without touching the original components.
    // ------------------------------------------------------------------
    @Test
    void directTransferRejectsInvalidRequestsWithoutMutatingComponents() {
        PortableBatteryItem eu8 = PortableBatteryItem.of(cell(EU8));
        assertNotNull(eu8);

        ItemStack stack = cell(EU8);
        eu8.write(stack, 1000);
        BatteryItemEnergy before = energyOf(stack);
        assertNotNull(before, "precondition: charge component present");
        assertEquals(1000, before.stored());
        assertEquals(16_000, before.capacity());

        // Foreign family at packet 8.
        assertEquals(0, eu8.inject(stack, StarterEnergyTypes.LIGHT, 8, 8),
            "foreign family inject moves nothing");
        PortableBatteryItem.Transfer wrongFamily =
            eu8.extract(stack, StarterEnergyTypes.LIGHT, 8, 8);
        assertEquals(0, wrongFamily.units(), "foreign family extract moves nothing");

        // Count 2 at packet 8.
        ItemStack two = stack.copyWithCount(2);
        BatteryItemEnergy twoBefore = energyOf(two);
        assertEquals(0, eu8.inject(two, StarterEnergyTypes.ELECTRICITY, 8, 8),
            "count-2 inject moves nothing");
        PortableBatteryItem.Transfer countTwo =
            eu8.extract(two, StarterEnergyTypes.ELECTRICITY, 8, 8);
        assertEquals(0, countTwo.units(), "count-2 extract moves nothing");
        assertSame(twoBefore, energyOf(two), "count-2 stack component untouched");

        // Voltage 17 above the EU8 window at packet 8.
        assertEquals(0, eu8.inject(stack, StarterEnergyTypes.ELECTRICITY, 17, 8),
            "voltage-17 inject moves nothing");
        PortableBatteryItem.Transfer voltage17 =
            eu8.extract(stack, StarterEnergyTypes.ELECTRICITY, 17, 8);
        assertEquals(0, voltage17.units(), "voltage-17 extract moves nothing");

        // Units 7 below the EU8 window at packet 8.
        assertEquals(0, eu8.inject(stack, StarterEnergyTypes.ELECTRICITY, 8, 7),
            "units-7 inject moves nothing");
        PortableBatteryItem.Transfer units7 =
            eu8.extract(stack, StarterEnergyTypes.ELECTRICITY, 8, 7);
        assertEquals(0, units7.units(), "units-7 extract moves nothing");

        // Original stack and component are unchanged by all rejected requests.
        assertSame(before, energyOf(stack), "original component instance unchanged");
        assertEquals(1000, eu8.storedFor(stack), "original charge unchanged");
        assertEquals(16_000, energyOf(stack).capacity(), "original capacity unchanged");
    }
}
