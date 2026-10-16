// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.control.MachineControlPort;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Only finite, implemented owners register this capability. It does not imply machine telemetry. */
public final class Gt6ControlCapabilities {
    public static final BlockCapability<MachineControlPort, Direction> CONTROL = BlockCapability.createSided(
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "machine_control"), MachineControlPort.class);
    private Gt6ControlCapabilities() {}
    static void register(RegisterCapabilitiesEvent event) {
        for (MachineFamily family : new MachineFamily[] {MachineFamily.PLACEABLE,
                MachineFamily.BASIC_PROCESSING, MachineFamily.COMPUTER, MachineFamily.STORAGE_ITEM}) {
            event.registerBlockEntity(CONTROL, Gt6BlockEntities.familyType(family),
                (entity, side) -> entity instanceof MachineBlockEntity machine
                    ? UniversalControlPorts.port(machine, side) : null);
        }
        event.setNonProxyable(CONTROL);
    }
}
