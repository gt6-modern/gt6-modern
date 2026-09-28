// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * G03 gap 1(c) registration half: {@code gt6modern:prospector} must really be a
 * registered {@link ProspectorItem} with the legacy 256 durability, so the
 * standalone item D148 describes exists and is wired. The pure-core
 * {@code ProspectorProbeTest} cannot establish this; the behavioral half
 * (probe invocation, action-bar announcement, 10 damage per use) is locked by
 * {@code ProspectorItemGameTests}.
 */
class ProspectorItemRegistrationTest {

    @Test
    void prospectorIsRegisteredAsAStandaloneTool() {
        Item registered = BuiltInRegistries.ITEM.get(Gt6Items.PROSPECTOR_ID);
        assertInstanceOf(ProspectorItem.class, registered,
            "gt6modern:prospector must be registered as a ProspectorItem");
        assertSame(Gt6Items.PROSPECTOR.get(), registered,
            "the registry entry must be the item the registration supplier created");
        assertEquals(Gt6Items.PROSPECTOR_ID, BuiltInRegistries.ITEM.getKey(registered));
        assertEquals(256, new ItemStack(registered).getMaxDamage(),
            "legacy Behavior_Tool registers the prospector at 256 durability");
    }
}
