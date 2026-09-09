// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

/** Determines whether state belongs to an ItemStack or to another owner. */
public enum ItemStateOwnership {
    STATELESS_MATERIAL_FORM(false),
    STATELESS_MACHINE_BLOCK(false),
    STATELESS_TRANSPORT_BLOCK(false),
    STATELESS_ATTACHMENT(false),
    VANILLA_FLUID_CONTAINER(false),
    MATERIAL_COMPONENT(true),
    VANILLA_DURABILITY(false),
    VANILLA_BOOK_COMPONENT(false),
    VANILLA_CONTAINER_COMPONENT(false),
    VANILLA_CUSTOM_DATA(false),
    STATELESS_STANDALONE(false),
    STATELESS_BLOCK(false),
    ITEM_OWNED(true);

    private final boolean customDataComponentRequired;

    ItemStateOwnership(boolean customDataComponentRequired) {
        this.customDataComponentRequired = customDataComponentRequired;
    }

    public boolean customDataComponentRequired() {
        return customDataComponentRequired;
    }
}
