// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

public final class ToolItemStateCodecs {
    private ToolItemStateCodecs() { }
    private static final Codec<MaterialId> MATERIAL = Gt6DataComponents.MATERIAL_ID_CODEC
        .xmap(MaterialId::parse, MaterialId::toString);
    public static final Codec<ToolItemState> CODEC = RecordCodecBuilder.<Fields>create(instance -> instance.group(
        Codec.INT.fieldOf("version").forGetter(Fields::version),
        MATERIAL.fieldOf("primary_material").forGetter(Fields::primary),
        MATERIAL.fieldOf("secondary_material").forGetter(Fields::secondary),
        Codec.LONG.fieldOf("maximum_durability").forGetter(Fields::maximum),
        Codec.LONG.fieldOf("damage").forGetter(Fields::damage),
        Codec.LONG.fieldOf("stored_energy").forGetter(Fields::energy),
        Codec.LONG.fieldOf("energy_capacity").forGetter(Fields::capacity),
        Codec.LONG.fieldOf("voltage").forGetter(Fields::voltage),
        Codec.STRING.fieldOf("mode").forGetter(Fields::mode)
    ).apply(instance, Fields::new)).comapFlatMap(Fields::decode, state -> new Fields(
        state.schemaVersion(), state.primaryMaterialId(), state.secondaryMaterialId(), state.maximumDurability(),
        state.damage(), state.storedEnergy(), state.energyCapacity(), state.voltage(), state.mode()));

    /** Untrusted decoded fields stay outside the validated domain value until rejection is representable. */
    private record Fields(int version, MaterialId primary, MaterialId secondary, long maximum,
        long damage, long energy, long capacity, long voltage, String mode) {
        private DataResult<ToolItemState> decode() {
            try {
                return DataResult.success(new ToolItemState(version, primary, secondary, maximum,
                    damage, energy, capacity, voltage, mode));
            } catch (IllegalArgumentException invalidState) {
                return DataResult.error(() -> "Invalid tool state: " + invalidState.getMessage());
            }
        }
    }
}
