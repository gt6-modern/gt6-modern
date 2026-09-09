// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class StoneLayerOreIdentityTest {
    @Test
    void distinctPhysicalHostMaterialPairsNeverAliasTheSameBlockIdentity() {
        var entries = StoneLayerOreHosts.entries();
        var ids = entries.stream().map(StoneLayerOreHosts.Entry::id).collect(java.util.stream.Collectors.toSet());
        assertEquals(5160, entries.size(), "Complete source host/material/size demand");
        assertEquals(entries.size(), ids.size(),
            "Every distinct host/material/size carrier must have its own registered Block ID");
        assertTrue(ids.contains(org.gt6modern.core.registry.NamespacedId.parse(
            "gt6modern:stone_layer_granite_red__fluorite_small_ore")));
        assertTrue(ids.contains(org.gt6modern.core.registry.NamespacedId.parse(
            "gt6modern:stone_layer_granite__red_fluorite_small_ore")));
        for (var entry : entries) {
            String path = entry.id().path();
            String[] identity = path.substring("stone_layer_".length()).split("__", -1);
            assertEquals(2, identity.length, "Exactly one stable host/material boundary: " + path);
            String host = entry.host().toString().equals("minecraft:deepslate")
                ? "deepslate_stone" : entry.host().path();
            assertEquals(host, identity[0], path);
            assertEquals(entry.material().value().path() + (entry.small() ? "_small_ore" : "_ore"),
                identity[1], path);
        }
    }
}
