// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/** Versioned material, wear and electrical state shared by actions and presentation. */
public record ToolItemState(int schemaVersion, MaterialId primaryMaterialId, MaterialId secondaryMaterialId,
    long maximumDurability, long damage, long storedEnergy, long energyCapacity, long voltage, String mode) {

    public ToolItemState {
        if (schemaVersion != 1 || primaryMaterialId == null || secondaryMaterialId == null
            || maximumDurability <= 0 || damage < 0 || storedEnergy < 0 || energyCapacity < 0
            || storedEnergy > energyCapacity || voltage < 0 || mode == null || mode.isBlank()) {
            throw new IllegalArgumentException("Invalid versioned tool item state");
        }
    }

    public boolean broken() { return damage >= maximumDurability; }
    public boolean electric() { return energyCapacity > 0; }

    /** Plans wear and charge together; the caller commits this value only with its tool action. */
    public Optional<ToolItemState> use(long amount, boolean physicalWearRoll) {
        if (amount < 0) throw new IllegalArgumentException("Negative tool use");
        if (broken() || electric() && storedEnergy < amount) return Optional.empty();
        long nextDamage;
        if (!electric() || physicalWearRoll) {
            if (amount > Long.MAX_VALUE - damage) {
                // Wear does not fit in a long: refuse the action instead of
                // hiding an unrepresentable state behind ArithmeticException.
                return Optional.empty();
            }
            nextDamage = damage + amount;
        } else {
            nextDamage = damage;
        }
        return Optional.of(new ToolItemState(schemaVersion, primaryMaterialId, secondaryMaterialId,
            maximumDurability, nextDamage, electric() ? storedEnergy - amount : storedEnergy,
            energyCapacity, voltage, mode));
    }
}
