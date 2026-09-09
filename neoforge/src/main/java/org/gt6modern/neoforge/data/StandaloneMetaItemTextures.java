// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Exact Loader_Items.java:41-46 class/name mapping, pinned legacy 3703e403. */
public final class StandaloneMetaItemTextures {
    private StandaloneMetaItemTextures() {
    }

    public static Optional<ResourceLocation> base(String legacyIdentity) {
        if (legacyIdentity.startsWith("gt.armor.hazmat.")) {
            String[] parts = legacyIdentity.split("\\.");
            if (parts.length != 5) throw new IllegalArgumentException("Invalid armor identity: " + legacyIdentity);
            String set = switch (parts[3]) {
                case "insect" -> "insects";
                case "biochemgas", "frost", "heat", "radiation", "universal" -> parts[3];
                default -> throw new IllegalArgumentException("Unknown armor set: " + legacyIdentity);
            };
            int slot = switch (parts[4]) {
                case "head" -> 0;
                case "chest" -> 1;
                case "legs" -> 2;
                case "boots" -> 3;
                default -> throw new IllegalArgumentException("Unknown armor slot: " + legacyIdentity);
            };
            return Optional.of(ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "item/legacy/armor/hazard_" + set + "/" + slot
            ));
        }
        int separator = legacyIdentity.indexOf(':');
        if (separator < 0) return Optional.empty();
        String directory = switch (legacyIdentity.substring(0, separator)) {
            case "MultiItemBooks" -> "gt.multiitem.books";
            case "MultiItemBottles" -> "gt.multiitem.bottles";
            case "MultiItemCans" -> "gt.multiitem.cans";
            case "MultiItemFood" -> "gt.multiitem.food";
            case "MultiItemRandomTools" -> "gt.multiitem.randomtools";
            case "MultiItemTechnological" -> "gt.multiitem.technological";
            default -> null;
        };
        if (directory == null) return Optional.empty();
        String metadata = legacyIdentity.substring(separator + 1);
        if (!metadata.matches("[0-9]+")) {
            throw new IllegalArgumentException("Invalid legacy item metadata: " + legacyIdentity);
        }
        return Optional.of(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "item/legacy/standalone/" + directory + "/" + metadata
        ));
    }
}
