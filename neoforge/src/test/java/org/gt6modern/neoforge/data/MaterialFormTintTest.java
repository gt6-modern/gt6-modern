// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class MaterialFormTintTest {
    @Test
    void registeredColorHandlerConsumesActualStackMaterialAndLeavesOverlayUncolored() {
        var copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        var gold = MaterialFormStacks.create(MaterialId.gt6Modern("gold"), "dust", 1);
        assertEquals(0xffff825a, MaterialFormTint.item(copper, 0));
        assertEquals(0xffffe650, MaterialFormTint.item(gold, 0));
        assertEquals(-1, MaterialFormTint.item(copper, 1));
        copper.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:gold");
        assertEquals(0xffffe650, MaterialFormTint.item(copper, 0),
            "Changing the component on the same ItemStack must change the display color");
    }
}
