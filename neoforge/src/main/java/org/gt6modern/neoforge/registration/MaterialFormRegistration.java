// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialFormVariant;

/** A validated domain material/form variant and its stable Minecraft registry ID. */
public record MaterialFormRegistration(
    MaterialFormVariant variant,
    ResourceLocation itemId
) {
    public MaterialFormRegistration {
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(itemId, "itemId");
        ResourceLocation expected = RegistryNames.materialFormItem(variant);
        if (!expected.equals(itemId)) {
            throw new IllegalArgumentException(
                "Material/form registry ID must follow the canonical naming rule: " + expected
            );
        }
    }
}
