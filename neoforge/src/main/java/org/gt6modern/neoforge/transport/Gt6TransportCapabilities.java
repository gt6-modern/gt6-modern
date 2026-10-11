// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Native catalog transport capability without collapsing item/fluid/energy families. */
public final class Gt6TransportCapabilities {
    public static final BlockCapability<Gt6TransportHandler, Direction> NATIVE_TRANSPORT =
        BlockCapability.createSided(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "native_transport"),
            Gt6TransportHandler.class
        );

    private Gt6TransportCapabilities() {
    }

    public static void bootstrap(IEventBus eventBus) {
        eventBus.addListener(Gt6TransportCapabilities::register);
    }

    private static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            NATIVE_TRANSPORT,
            Gt6BlockEntities.CATALOG_TRANSPORT.get(),
            CatalogTransportBlockEntity::transportHandler
        );
        event.setNonProxyable(NATIVE_TRANSPORT);
        event.registerBlockEntity(
            net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
            Gt6BlockEntities.CATALOG_TRANSPORT.get(),
            CatalogTransportBlockEntity::itemHandler
        );
        event.registerBlockEntity(
            net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
            Gt6BlockEntities.CATALOG_TRANSPORT.get(),
            CatalogTransportBlockEntity::fluidHandler
        );
        event.registerBlockEntity(
            org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            Gt6BlockEntities.CATALOG_TRANSPORT.get(),
            CatalogTransportBlockEntity::nativeEnergyHandler
        );
    }
}
