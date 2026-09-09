// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

/** Mojang 1.7.10 rv.class + FML 1.7.10 SRG/MCP mapping lock. */
class FluidPotionAppearanceTest {
    @Test
    void jumpPotionUsesThePinned1710ConstructorColor() {
        FluidCatalogEntry entry = Gt6Fluids.catalog().get(
            FluidId.gt6Modern("potion_jump")
        ).orElseThrow();
        List<IClientFluidTypeExtensions> installed = new ArrayList<>();
        Gt6Fluids.createFluidType(entry).initializeClient(installed::add);
        assertEquals(1, installed.size());
        IClientFluidTypeExtensions extension = installed.getFirst();
        assertEquals(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "block/fluid/source/potion"), extension.getStillTexture());
        assertEquals(0xFF786297, extension.getTintColor());
    }
}
