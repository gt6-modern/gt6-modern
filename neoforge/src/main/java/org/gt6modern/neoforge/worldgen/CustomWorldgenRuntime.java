// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.CustomWorldgenCarrierCapabilities;
import org.gt6modern.core.worldgen.CustomWorldgenSlotCatalog;
import org.gt6modern.core.worldgen.CustomWorldgenSlotConfig;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.SmallOreCatalog;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.gt6modern.core.worldgen.WorldgenPlacementScope;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;

/** Atomically published custom Overworld generation consumed by real features. */
public final class CustomWorldgenRuntime {
    private static final CustomWorldgenRuntime INSTANCE = new CustomWorldgenRuntime();
    private static final Set<NamespacedId> OVERWORLD = Set.of(NamespacedId.parse("minecraft:overworld"));
    private volatile CustomWorldgenSlotCatalog custom = CustomWorldgenSlotCatalog.empty();

    public static CustomWorldgenRuntime instance() { return INSTANCE; }

    public void reload(String source) {
        var parsed = CustomWorldgenSlotConfig.parse(source, StarterMaterials.createRegistry(), capabilities());
        var builtinIds = new TreeSet<NamespacedId>();
        OverworldSmallOres.catalog().definitions().forEach(ore -> builtinIds.add(ore.id()));
        StarterOverworldOreVeins.catalog().definitions().forEach(vein -> builtinIds.add(vein.id().value()));
        for (var ore : parsed.smallOres().definitions()) {
            validateScope(ore.placementScope());
            if (ore.minimumYInclusive() < -64 || ore.maximumYExclusive() > 320)
                throw new IllegalArgumentException("Custom small ore escapes the standard Overworld build height");
            if (builtinIds.contains(ore.id())) throw new IllegalArgumentException("Custom ID collides with builtin " + ore.id());
        }
        for (var vein : parsed.largeVeins().definitions()) {
            validateScope(vein.placementScope());
            if (vein.heightRange().minimumGeneratedYInclusive() < -64
                || vein.heightRange().maximumLayerYExclusive() > 320)
                throw new IllegalArgumentException("Custom vein escapes the standard Overworld build height");
            if (builtinIds.contains(vein.id().value())) throw new IllegalArgumentException("Custom ID collides with builtin " + vein.id());
            if (vein.indicatorRocks()) {
                for (var material : vein.materials().distinctMaterials()) {
                    if (!StoneLayerIndicatorRockDrops.supports(material))
                        throw new IllegalArgumentException("No indicator rock payload for " + material);
                }
            }
        }
        // All checks complete before this single publication. In-flight feature
        // calls retain immutable catalogs; rejected reloads retain the old state.
        custom = parsed;
    }

    public SmallOreCatalog smallOres(SmallOreCatalog builtin) {
        var current = custom;
        if (current.smallOres().definitions().isEmpty()) return builtin;
        return new SmallOreCatalog(Stream.concat(builtin.definitions().stream(),
            current.smallOres().definitions().stream()).toList());
    }

    public OreVeinCatalog largeVeins(OreVeinCatalog builtin) {
        var current = custom;
        if (current.largeVeins().definitions().isEmpty()) return builtin;
        return new OreVeinCatalog(Stream.concat(builtin.definitions().stream(),
            current.largeVeins().definitions().stream()).toList());
    }

    private static void validateScope(WorldgenPlacementScope scope) {
        if (!scope.dimensionIds().equals(OVERWORLD) || !scope.dimensionTags().isEmpty()
            || !scope.isBiomeAgnostic()) {
            throw new IllegalArgumentException("Custom ore runtime currently requires biome-agnostic minecraft:overworld scope");
        }
    }

    private static CustomWorldgenCarrierCapabilities capabilities() {
        var large = new TreeSet<MaterialId>();
        var small = new TreeSet<MaterialId>();
        var resolver = OreBlockResolver.createDefault();
        var hosts = java.util.List.of(OreHostRock.STONE, OreHostRock.DEEPSLATE, OreHostRock.GRAVEL, OreHostRock.SAND);
        for (var material : StarterMaterials.createRegistry().values()) {
            if (hosts.stream().allMatch(host -> resolver.resolve(material.id(), host).isPresent())) large.add(material.id());
            if (hosts.stream().allMatch(host -> resolver.resolveSmall(material.id(), host).isPresent())) small.add(material.id());
        }
        // G03 has no runtime in this package: do not accept inert bedrock rows.
        return new CustomWorldgenCarrierCapabilities(Set.of(), small, large);
    }
}
