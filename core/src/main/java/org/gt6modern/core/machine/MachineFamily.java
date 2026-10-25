// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Behavior family of a GT6 machine catalog entry. */
public enum MachineFamily {
    BASIC_PROCESSING,
    BOILER_TANK,
    STEAM_ENGINE,
    BURNING_BOX_GENERATOR,
    ENERGY_CONVERTER,
    BATTERY_BOX,
    CRYSTAL_CHARGER,
    LASER_CHAIN,
    GEAR_BOX,
    MULTIBLOCK_ENERGY,
    MULTIBLOCK_PROCESSOR,
    MULTIBLOCK_STORAGE,
    MULTIBLOCK_PART,
    NUCLEAR_REACTOR,
    SENSOR,
    PORTAL,
    COMPUTER,
    AUTOTOOL,
    TOOL_MACHINE,
    FLUID_PUMP,
    STORAGE_ITEM,
    FLUID_TANK,
    PLACEABLE,
    FLUX_COMPAT,
    BUILDCRAFT_COMPAT,
    TRANSPORT;

    /**
     * Whether this family is delivered as modern machine blocks and items.
     *
     * <p>D188: {@link #FLUX_COMPAT} and {@link #BUILDCRAFT_COMPAT} describe legacy
     * machines whose only behavioural contract is an external mod API (CoFH Redstone
     * Flux, BuildCraft {@code ILaserTarget}). Neither API exists on 1.21.1, so those
     * catalogue rows stay as migration evidence but are not registered, are given no
     * BlockEntity, and must not attract presentation work. The enum values are
     * retained because the generated catalogue references them.</p>
     */
    public boolean isModernRegistrationEligible() {
        return this != FLUX_COMPAT && this != BUILDCRAFT_COMPAT;
    }
}
