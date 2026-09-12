// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** CR.REV material metadata for the eight F04 native outputs that declare it. */
public final class VanillaNativeRecoveryCompositions {
    public record Component(String materialGroup, long materialUnits) {
        public Component {
            if (materialGroup == null || materialGroup.isBlank() || materialUnits < 0) {
                throw new IllegalArgumentException("Invalid recovery component");
            }
        }
    }

    public record Composition(NamespacedId itemId, List<Component> components, boolean durabilityScaled) {
        public Composition {
            components = List.copyOf(components);
        }
    }

    private static final Map<NamespacedId, Composition> ENTRIES = entries();

    private VanillaNativeRecoveryCompositions() {
    }

    public static Optional<Composition> forItem(NamespacedId itemId, int damage, int maxDamage) {
        Composition source = ENTRIES.get(itemId);
        if (source == null) return Optional.empty();
        if (!source.durabilityScaled()) return Optional.of(source);
        if (maxDamage <= 0 || damage <= 0) return Optional.of(source);
        long remaining = Math.max(0L, (long) maxDamage - damage);
        List<Component> scaled = source.components().stream().map(component -> new Component(
            component.materialGroup(), Math.multiplyExact(component.materialUnits(), remaining) / maxDamage
        )).filter(component -> component.materialUnits() != 0).toList();
        return Optional.of(new Composition(source.itemId(), scaled, true));
    }

    public static List<Composition> all() {
        return List.copyOf(ENTRIES.values());
    }

    private static Map<NamespacedId, Composition> entries() {
        var values = new java.util.LinkedHashMap<NamespacedId, Composition>();
        put(values, "minecraft:chest_minecart", false,
            component("ANY.Wood", 5_189_184_000L), component("ANY.Fe", 3_243_240_000L));
        put(values, "minecraft:furnace_minecart", false,
            component("MT.Stone", 5_189_184_000L), component("ANY.Fe", 3_243_240_000L));
        put(values, "minecraft:hopper_minecart", false,
            component("ANY.Fe", 6_486_480_000L), component("ANY.Wood", 2_594_592_000L));
        put(values, "minecraft:tnt_minecart", false, component("ANY.Fe", 3_243_240_000L));
        put(values, "minecraft:chainmail_helmet", true, component("ANY.Steel", 810_810_000L));
        put(values, "minecraft:chainmail_chestplate", true, component("ANY.Steel", 1_297_296_000L));
        put(values, "minecraft:chainmail_leggings", true, component("ANY.Steel", 1_135_134_000L));
        put(values, "minecraft:chainmail_boots", true, component("ANY.Steel", 648_648_000L));
        return Map.copyOf(values);
    }

    private static Component component(String materialGroup, long materialUnits) {
        return new Component(materialGroup, materialUnits);
    }

    private static void put(
        Map<NamespacedId, Composition> values, String itemId, boolean durabilityScaled, Component... components
    ) {
        NamespacedId id = NamespacedId.parse(itemId);
        values.put(id, new Composition(id, List.of(components), durabilityScaled));
    }
}

