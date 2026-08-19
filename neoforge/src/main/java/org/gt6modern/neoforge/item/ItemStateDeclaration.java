// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Auditable ownership decision for one registered GT6 Modern item. */
public record ItemStateDeclaration(
    ResourceLocation itemId,
    ItemStateOwnership ownership,
    String rationale
) {
    public ItemStateDeclaration {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(ownership, "ownership");
        Objects.requireNonNull(rationale, "rationale");
        if (rationale.isBlank()) {
            throw new IllegalArgumentException("Item-state rationale must not be blank");
        }
    }
}
