// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;

/**
 * One bumblebee caste container whose ItemStack components select species, scan state
 * and genes (modern translation of the legacy {@code speciesId * 10 + variant} meta
 * space, pinned legacy {@code 3703e403}).
 *
 * <p>Player-visible names resolve to stable per-species translation keys; unresolved or
 * invalid species components fall back to a generic caste name, mirroring the legacy
 * "No Genetic Data" stack state where genes fall back to random outsider-plains values
 * at the usage sites (S3+ consumers).</p>
 */
public class BumbleBeeItem extends Item {
    private final int caste;

    public BumbleBeeItem(int caste, Properties properties) {
        super(properties);
        if (caste != BumbleMeta.DRONE && caste != BumbleMeta.PRINCESS
            && caste != BumbleMeta.QUEEN && caste != BumbleMeta.DEAD) {
            throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        }
        this.caste = caste;
    }

    public int caste() {
        return caste;
    }

    @Override
    public Component getName(ItemStack stack) {
        Integer speciesId = stack.get(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SPECIES.get());
        Boolean scanned = stack.get(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SCANNED.get());
        if (speciesId != null && BumbleSpeciesCatalog.exists(speciesId)) {
            return Component.translatable(translationKey(speciesId, caste, scanned == Boolean.TRUE));
        }
        return Component.translatable(getDescriptionId());
    }

    /** Stable translation key for a species/caste/scan triple (catalog-validated id). */
    public static String translationKey(int speciesId, int caste, boolean scanned) {
        String path = BumbleSpeciesCatalog.byId(speciesId).orElseThrow().path()
            + "_" + casteTag(caste)
            + (scanned ? "_scanned" : "");
        return "item.gt6modern.bumble." + path;
    }

    private static String casteTag(int caste) {
        return switch (caste) {
            case BumbleMeta.DRONE -> "drone";
            case BumbleMeta.PRINCESS -> "princess";
            case BumbleMeta.QUEEN -> "queen";
            case BumbleMeta.DEAD -> "dead";
            default -> throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        };
    }
}
