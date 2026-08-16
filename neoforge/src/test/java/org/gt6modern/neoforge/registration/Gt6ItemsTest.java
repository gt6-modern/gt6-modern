// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6ItemsTest {
    @Test
    void deferredItemsExactlyMatchTheApprovedStarterPlan() {
        Set<ResourceLocation> planned = StarterRegistrationPlan.materialFormItems().stream()
            .map(MaterialFormRegistration::itemId)
            .collect(Collectors.toUnmodifiableSet());

        assertEquals(planned, Gt6Items.materialFormItems().keySet());
        assertEquals(26, Gt6Items.materialFormItems().size());
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_ore")));
        assertFalse(Gt6Items.materialFormItems().containsKey(id("bronze_crushed")));
        assertEquals("steam_bucket", Gt6Items.STEAM_BUCKET_ID.getPath());
        assertEquals("distilled_water_bucket", Gt6Items.DISTILLED_WATER_BUCKET_ID.getPath());
        assertEquals("molten_copper_bucket", Gt6Items.MOLTEN_COPPER_BUCKET_ID.getPath());
        assertEquals("molten_tin_bucket", Gt6Items.MOLTEN_TIN_BUCKET_ID.getPath());
        assertEquals("molten_bronze_bucket", Gt6Items.MOLTEN_BRONZE_BUCKET_ID.getPath());
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Items.materialFormItems().clear()
        );
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
}
