// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.gt6modern.core.Gt6ModernCore;

/** Custom native GT packet capabilities; none convert through Forge Energy. */
public final class Gt6EnergyCapabilities {
    public static final BlockCapability<Gt6EnergyHandler, Direction> NATIVE_PACKET_ENERGY =
        BlockCapability.createSided(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "native_packet_energy"),
            Gt6EnergyHandler.class
        );
    public static final BlockCapability<KineticEnergyHandler, Direction> KINETIC =
        BlockCapability.createSided(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "kinetic_push"),
            KineticEnergyHandler.class
        );

    private Gt6EnergyCapabilities() {
    }
}
