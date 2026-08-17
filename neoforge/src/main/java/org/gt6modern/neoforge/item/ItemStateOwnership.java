// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.item;

/** Determines whether state belongs to an ItemStack or to another owner. */
public enum ItemStateOwnership {
    STATELESS_MATERIAL_FORM(false),
    STATELESS_MACHINE_BLOCK(false),
    STATELESS_TRANSPORT_BLOCK(false),
    STATELESS_ATTACHMENT(false),
    VANILLA_FLUID_CONTAINER(false),
    ITEM_OWNED(true);

    private final boolean customDataComponentRequired;

    ItemStateOwnership(boolean customDataComponentRequired) {
        this.customDataComponentRequired = customDataComponentRequired;
    }

    public boolean customDataComponentRequired() {
        return customDataComponentRequired;
    }
}
