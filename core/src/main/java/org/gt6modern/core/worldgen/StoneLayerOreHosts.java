// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Layer-owned ore carriers, independent of ordinary vein host classification. */
public final class StoneLayerOreHosts {
    public record Entry(NamespacedId id, NamespacedId host, MaterialId material,
        boolean small, boolean deepslate) {}

    private record Key(NamespacedId host, MaterialId material, boolean small) {}
    private static final Map<Key, Entry> ENTRIES = build();

    private StoneLayerOreHosts() {}

    public static List<Entry> entries() {
        return List.copyOf(ENTRIES.values());
    }

    public static Optional<NamespacedId> resolve(StoneLayerWindow.Slot current,
        boolean deep, MaterialId material, boolean small) {
        NamespacedId host = StoneLayerNoDeepSubstitution.isDeepslate(current.material())
            ? NamespacedId.parse("minecraft:deepslate")
            : deep ? current.layer().deepslateBlock() : current.layer().stoneBlock();
        return Optional.ofNullable(ENTRIES.get(new Key(host, material, small))).map(Entry::id);
    }

    private static Map<Key, Entry> build() {
        var result = new LinkedHashMap<Key, Entry>();
        var interfaceMaterials = new LinkedHashSet<MaterialId>();
        StoneLayerOreTables.INTERFACE_ENTRIES.forEach(pair -> pair.sites().stream()
            .filter(site -> site.explicitBlock().isEmpty())
            .forEach(site -> interfaceMaterials.add(site.material())));
        var byHost = new LinkedHashMap<NamespacedId, Set<MaterialId>>();
        for (var layer : OverworldStoneLayers.layers()) {
            var materials = byHost.computeIfAbsent(layer.stoneBlock(),
                unused -> new LinkedHashSet<>(interfaceMaterials));
            layer.inlineSites().stream().filter(site -> site.explicitBlock().isEmpty())
                .forEach(site -> materials.add(site.material()));
        }
        byHost.forEach((host, materials) -> {
            addLane(result, host, materials, false);
            var deepMaterials = new LinkedHashSet<>(materials);
            StoneLayerOreTables.DEEPSLATE_SITES.forEach(site -> deepMaterials.add(site.material()));
            NamespacedId deepHost = host.toString().equals("minecraft:stone")
                ? NamespacedId.parse("minecraft:deepslate")
                : new NamespacedId(host.namespace(), "deepslate_" + host.path());
            addLane(result, deepHost, deepMaterials, true);
        });
        return java.util.Collections.unmodifiableMap(result);
    }

    private static void addLane(Map<Key, Entry> result, NamespacedId host,
        Set<MaterialId> normalMaterials, boolean deep) {
        for (var material : normalMaterials) add(result, host, material, false, deep);
        var smallMaterials = new LinkedHashSet<>(normalMaterials);
        smallMaterials.addAll(RandomSmallGemOres.MATERIALS);
        for (var material : smallMaterials) add(result, host, material, true, deep);
    }

    private static void add(Map<Key, Entry> result, NamespacedId host,
        MaterialId material, boolean small, boolean deep) {
        String hostPath = host.toString().equals("minecraft:deepslate")
            ? "deepslate_stone" : host.path();
        var id = NamespacedId.parse("gt6modern:stone_layer_" + hostPath + "__"
            + material.value().path() + (small ? "_small_ore" : "_ore"));
        result.put(new Key(host, material, small), new Entry(id, host, material, small, deep));
    }
}
