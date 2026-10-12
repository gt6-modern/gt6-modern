// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Common-side immutable facing snapshot; no Minecraft client-render dependencies. */
public final class FilterModelData {
    public static final ModelProperty<Direction> FRONT = new ModelProperty<>();
    public static final ModelProperty<Direction> SECOND = new ModelProperty<>();

    private FilterModelData() { }

    public static ModelData data(Direction front, Direction second) {
        return ModelData.builder()
            .with(FRONT, Objects.requireNonNull(front))
            .with(SECOND, Objects.requireNonNull(second))
            .build();
    }
}
