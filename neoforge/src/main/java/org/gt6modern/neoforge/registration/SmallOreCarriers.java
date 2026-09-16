// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;

/**
 * Block-id → drop-carrier mapping for the small-ore carriers, the modern
 * equivalent of the legacy {@code Drops_SmallOre} constructor arguments
 * (legacy-reference 3703e403, {@code Loader_Ores.java} L69-L75: stone-family
 * carriers use a Stone secondary, sand carriers Sand, and so on). The
 * secondary host is only wired when its dust item is actually registered.
 */
public final class SmallOreCarriers {
    /** Drop parameters of one small-ore carrier block. */
    public record Carrier(String materialPath, Optional<String> secondaryHostPath) {
    }

    private static volatile Map<ResourceLocation, Carrier> CARRIERS;

    private SmallOreCarriers() {
    }

    public static Map<ResourceLocation, Carrier> carriers() {
        Map<ResourceLocation, Carrier> map = CARRIERS;
        if (map == null) {
            synchronized (SmallOreCarriers.class) {
                map = CARRIERS;
                if (map == null) {
                    map = build();
                    CARRIERS = map;
                }
            }
        }
        return map;
    }

    private static Map<ResourceLocation, Carrier> build() {
        Map<ResourceLocation, Carrier> map = new HashMap<>();
        var materialFormItems =
            org.gt6modern.neoforge.registration.Gt6Items.materialFormItems();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            String materialPath = family.material().id().value().path();
            for (ResourceLocation id : family.smallOreIds()) {
                String blockPath = id.getPath();
                String hostPath;
                if (blockPath.equals("small_" + materialPath + "_ore")
                    || blockPath.equals("deepslate_small_" + materialPath + "_ore")
                    || blockPath.equals("gravel_small_" + materialPath + "_ore")) {
                    hostPath = "stone";
                } else if (blockPath.equals("sand_small_" + materialPath + "_ore")) {
                    hostPath = "sand";
                } else if (blockPath.equals("netherrack_small_" + materialPath + "_ore")) {
                    hostPath = "netherrack";
                } else if (blockPath.equals("end_stone_small_" + materialPath + "_ore")) {
                    hostPath = "endstone";
                } else {
                    continue;
                }
                var hostDust = ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, hostPath + "_dust");
                Optional<String> secondary = materialFormItems.containsKey(hostDust)
                    ? Optional.of(hostPath)
                    : Optional.empty();
                map.put(id, new Carrier(materialPath, secondary));
            }
        }
        return Map.copyOf(map);
    }
}
