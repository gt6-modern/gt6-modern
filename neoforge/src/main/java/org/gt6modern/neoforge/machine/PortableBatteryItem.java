// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 PR370: package-private contract for the portable battery family.
 *
 * <p>The authoritative capability is the actual registered {@link BlockItem}
 * whose block is a {@link PassiveBatteryBlock} with a non-null catalog entry and
 * a valid {@link PassiveBatteryBlockEntity#paramsFor(MachineCatalogEntry)} spec.
 * A carried {@link BatteryItemEnergy} component alone never grants capability or
 * family compatibility.</p>
 *
 * <p>Energy compatibility is the catalog spec's {@link EnergyTypeId} compared
 * against the requesting host's family packet type (EU vs LU shape matters), plus
 * the spec's packet window and the legacy single-stack limit. Charge and capacity
 * are governance only: stored is clamped to the immutable spec capacity, writes
 * are exact at spec capacity, and an explicit zero is honoured. Ordinary cells
 * default empty; rows flagged {@code filledOnPlace} default full.</p>
 */
final class PortableBatteryItem {
    private final PassiveBatteryBlockEntity.Params params;

    private PortableBatteryItem(PassiveBatteryBlockEntity.Params params) {
        this.params = params;
    }

    /**
     * Family lookup by actual block item shape. The battery component is
     * deliberately irrelevant: this only answers "is this the shipped item of a
     * passive battery registry row". Energy-family admission is a separate check
     * via {@link #acceptsFamily(EnergyTypeId)}.
     */
    static PortableBatteryItem of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (!(stack.getItem() instanceof BlockItem blockItem)) return null;
        if (!(blockItem.getBlock() instanceof PassiveBatteryBlock block)) return null;
        var entry = block.entry();
        if (entry == null) return null;
        PassiveBatteryBlockEntity.Params params = paramsOrNull(entry);
        if (params == null) return null;
        return new PortableBatteryItem(params);
    }

    private static PassiveBatteryBlockEntity.Params paramsOrNull(MachineCatalogEntry entry) {
        if (!PassiveBatteryBlockEntity.isPassiveBattery(entry)) return null;
        return PassiveBatteryBlockEntity.paramsFor(entry);
    }

    /** The item's spec capacity (immutable catalog identity). */
    long capacity() {
        return params.capacity();
    }

    /**
     * Energy-family compatibility only (legacy {@code isEnergyType}): the host's
     * family must be the spec's family. Charge, capacity and voltage are not
     * considered here.
     */
    boolean acceptsFamily(EnergyTypeId requested) {
        return requested != null && requested.equals(params.type());
    }

    /**
     * Legacy {@code canEnergyInjection}: family, single item and packet window
     * in [{@code sizeMin}, {@code sizeMax}]. Charge/headroom are checked by the
     * caller at transfer time; this is capability only.
     */
    boolean canInject(ItemStack stack, EnergyTypeId requested, long packetSize) {
        if (!acceptsFamily(requested)) return false;
        if (!params.acceptsInjection() || params.sizeRec() < 1) return false;
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) return false;
        long size = Math.abs(packetSize);
        return size >= params.sizeMin() && size <= params.sizeMax();
    }

    /**
     * Legacy {@code canEnergyExtraction}: family, single item and packet window.
     * Stored charge is not consulted here; the caller checks whole packets.
     */
    boolean canExtract(ItemStack stack, EnergyTypeId requested, long packetSize) {
        if (!acceptsFamily(requested)) return false;
        if (params.sizeRec() < 1) return false;
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) return false;
        long size = Math.abs(packetSize);
        return size >= params.sizeMin() && size <= params.sizeMax();
    }

    /**
     * Stored charge for the item: absent component defaults to empty, or full
     * for {@code filledOnPlace} rows. Component capacity is never trusted; the
     * stored value is clamped to the immutable catalog capacity. An explicit
     * zero is preserved (it is not treated as absent).
     */
    long storedFor(ItemStack stack) {
        BatteryItemEnergy component = stack.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (component == null) {
            return params.filledOnPlace() ? params.capacity() : 0;
        }
        return Math.max(0, Math.min(component.stored(), params.capacity()));
    }

    /**
     * Canonical charge state with capacity pinned to the immutable spec value.
     */
    BatteryItemEnergy normalized(long stored) {
        long clamped = Math.max(0, Math.min(stored, params.capacity()));
        return new BatteryItemEnergy(clamped, params.capacity());
    }

    void write(ItemStack stack, long stored) {
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), normalized(stored));
    }

    /**
     * Whole-packet injection capability plus headroom. Returns units filled, or 0.
     * Callers pass the host's packet size; the helper never resizes it.
     */
    long inject(ItemStack stack, EnergyTypeId requested, long packetSize, long units) {
        if (!canInject(stack, requested, packetSize)) return 0;
        long size = Math.abs(packetSize);
        long stored = storedFor(stack);
        long room = params.capacity() - stored;
        if (room <= 0) return 0;
        // Legacy mSizeRec caps packets per source scan, independent of the host window.
        long packets = Math.min(Math.min(room / size, units / size), params.sizeRec());
        if (packets <= 0) return 0;
        long filled = packets * size;
        write(stack, stored + filled);
        return filled;
    }

    /**
     * Whole-packet extraction capability plus available charge. Returns units
     * drained, or 0. Power Cell (acceptsInjection=false) drains below sizeMax and
     * collapses to its empty catalog variant, preserving unrelated components and
     * replacing the battery component with an exact empty charge.
     */
    Transfer extract(ItemStack stack, EnergyTypeId requested, long packetSize, long units) {
        if (!canExtract(stack, requested, packetSize)) return new Transfer(0, stack);
        long size = Math.abs(packetSize);
        long stored = storedFor(stack);
        // Legacy mSizeRec caps packets per source scan, independent of the host window.
        long packets = Math.min(Math.min(stored / size, units / size), params.sizeRec());
        if (packets <= 0) return new Transfer(0, stack);
        long drained = packets * size;
        long remaining = stored - drained;
        if (params.collapsesWhenEmpty() && remaining < params.sizeMax()) {
            return new Transfer(drained, collapse(stack));
        }
        write(stack, remaining);
        return new Transfer(drained, stack);
    }

    /**
     * Empty-collapse for one-way cells: returns the empty catalog variant as a NEW
     * stack (transmuteCopy preserves unrelated components), then pins the battery
     * component to an exact zero at the target's real capacity. The caller must
     * assign the returned stack; the in-place item never changes.
     */
    private ItemStack collapse(ItemStack stack) {
        var targetBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(params.emptyVariant());
        ItemStack replacement = stack.transmuteCopy(targetBlock.asItem(), 1);
        PassiveBatteryBlock replacementBlock = (PassiveBatteryBlock) targetBlock;
        PassiveBatteryBlockEntity.Params targetParams = PassiveBatteryBlockEntity.paramsFor(replacementBlock.entry());
        replacement.set(Gt6DataComponents.BATTERY_ENERGY.get(),
            new BatteryItemEnergy(0, targetParams.capacity()));
        return replacement;
    }

    /** Units moved plus the source stack after the transfer (replacement on collapse). */
    record Transfer(long units, ItemStack stack) {
    }
}
