// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class Gt6ItemStateAuditTest {
    @Test
    void everyCurrentItemHasAnExplicitNonItemOwnedStateDecision() {
        Gt6ItemStateAudit.validateRuntime();
        assertEquals(33, Gt6ItemStateAudit.declarations().size());
        assertFalse(Gt6ItemStateAudit.declarations().stream().anyMatch(
            declaration -> declaration.ownership().customDataComponentRequired()
        ));

        Map<ItemStateOwnership, Long> counts = Gt6ItemStateAudit.declarations().stream()
            .collect(Collectors.groupingBy(
                ItemStateDeclaration::ownership,
                Collectors.counting()
            ));
        assertEquals(26, counts.get(ItemStateOwnership.STATELESS_MATERIAL_FORM));
        assertEquals(2, counts.get(ItemStateOwnership.STATELESS_MACHINE_BLOCK));
        assertEquals(5, counts.get(ItemStateOwnership.VANILLA_FLUID_CONTAINER));
    }

    @Test
    void machineBlockItemsDoNotCarryPlacedMachineState() {
        ItemStack crusher = new ItemStack(Gt6Items.KINETIC_CRUSHER.get());
        ItemStack engine = new ItemStack(Gt6Items.BRONZE_STEAM_ENGINE.get());

        assertTrue(crusher.getComponentsPatch().isEmpty());
        assertTrue(engine.getComponentsPatch().isEmpty());
    }
}
