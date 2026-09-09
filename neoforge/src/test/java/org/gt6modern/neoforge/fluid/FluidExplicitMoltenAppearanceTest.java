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

/** Locks the two distinct Loader_Fluids createMolten overload paths. */
class FluidExplicitMoltenAppearanceTest {
    @Test
    void noTextureOverloadRetainsAluminaMaterialFamily() {
        assertAppearance("molten_alumina", "block/material_family/metallic/molten", 0xFF78C3EB);
    }

    @Test
    void explicitTextureOverloadRetainsFluidFamilyOverride() {
        assertAppearance("molten_cheese", "block/material_family/fluid/molten", 0xFFFFEA00);
    }

    private static void assertAppearance(String path, String texturePath, int argb) {
        FluidCatalogEntry entry = Gt6Fluids.catalog().get(FluidId.gt6Modern(path)).orElseThrow();
        List<IClientFluidTypeExtensions> installed = new ArrayList<>();
        Gt6Fluids.createFluidType(entry).initializeClient(installed::add);
        assertEquals(1, installed.size());
        IClientFluidTypeExtensions extension = installed.getFirst();
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("gt6modern", texturePath);
        assertEquals(texture, extension.getStillTexture());
        assertEquals(texture, extension.getFlowingTexture());
        assertEquals(argb, extension.getTintColor());
    }
}
