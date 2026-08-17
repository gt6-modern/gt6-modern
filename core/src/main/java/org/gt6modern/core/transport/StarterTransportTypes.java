// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Deliberately small transport catalog introduced one progression need at a time. */
public final class StarterTransportTypes {
    public static final TransportFamilyId FLUID_PIPE_FAMILY =
        TransportFamilyId.gt6Modern("fluid_pipe");
    public static final TransportType BRONZE_FLUID_PIPE = new TransportType(
        new NamespacedId(Gt6ModernCore.MOD_ID, "bronze_fluid_pipe"),
        FLUID_PIPE_FAMILY,
        StarterMaterials.BRONZE_ID
    );
    public static final TransportFamilyId ITEM_PIPE_FAMILY =
        TransportFamilyId.gt6Modern("item_pipe");
    public static final TransportType BRASS_ITEM_PIPE = new TransportType(
        new NamespacedId(Gt6ModernCore.MOD_ID, "brass_item_pipe"),
        ITEM_PIPE_FAMILY,
        MaterialId.gt6Modern("brass")
    );

    private StarterTransportTypes() {
    }
}
