// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;

/** Default-on source site switches; material identity, not list-share ID, scopes each key. */
public record StoneLayerOreSettings(boolean enabled, Set<String> disabledSites) {
    public static final StoneLayerOreSettings DEFAULT = new StoneLayerOreSettings(true, Set.of());

    public StoneLayerOreSettings {
        disabledSites = Set.copyOf(disabledSites);
    }

    public List<StoneLayerOreSite> inlineSites(StoneLayerDefinition layer) {
        String category = "stonelayers." + layer.material().value().path() + ".";
        return filter(layer.inlineSites(), category);
    }

    public List<StoneLayerOreSite> interfaceSites(MaterialId top, MaterialId bottom) {
        return filter(StoneLayerOreTables.interfaceSites(top, bottom),
            "doublelayers." + top.value().path() + "." + bottom.value().path() + ".");
    }

    public List<StoneLayerOreSite> deepslateSites() {
        return filter(StoneLayerOreTables.DEEPSLATE_SITES, "stonelayers.deepslate.");
    }

    private List<StoneLayerOreSite> filter(List<StoneLayerOreSite> sites, String category) {
        if (!enabled) return List.of();
        return sites.stream().filter(site -> !disabledSites.contains(
            category + site.material().value().path())).toList();
    }
}
