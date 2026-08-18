// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Registers side-aware platform capabilities for machine BlockEntities. */
public final class Gt6MachineCapabilities {
    private Gt6MachineCapabilities() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6MachineCapabilities::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::itemHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(),
            BronzeSteamEngineBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.BRASS_ITEM_PIPE.get(),
            org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity::itemHandler
        );
        event.registerBlockEntity(
            Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.BRONZE_FLUID_PIPE.get(),
            org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.KINETIC,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::kineticHandler
        );
        event.registerBlockEntity(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.KINETIC_CRUSHER.get(),
            CrusherBlockEntity::nativeEnergyHandler
        );
        event.setNonProxyable(Gt6EnergyCapabilities.KINETIC);
        event.setNonProxyable(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY);
    }
}
