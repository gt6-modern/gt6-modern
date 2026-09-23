// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.List;
import java.util.Optional;

/**
 * The honeycomb product a queen produces, keyed by the legacy product family.
 *
 * <p>Behavioral port of {@code MultiItemBumbles.bumbleProductStack} (pinned legacy
 * {@code 3703e403}): {@code meta / 100} selects the comb item, the unmapped default is
 * the honey comb. Each comb keeps a stable registry-path id; the platform owns the item
 * registration. Only the 20 GT6-native combs exist — addon combs (Forestry and
 * friends) are intentionally not ported (G08 gap plan).</p>
 */
public record BumbleComb(String id, int legacyFamily) {

    public static final BumbleComb HONEY = new BumbleComb("honey", 0);
    public static final BumbleComb WATER = new BumbleComb("water", 1);
    public static final BumbleComb MAGIC = new BumbleComb("magic", 2);
    public static final BumbleComb NETHER = new BumbleComb("nether", 3);
    public static final BumbleComb END = new BumbleComb("end", 4);
    public static final BumbleComb ROCK = new BumbleComb("rock", 5);
    public static final BumbleComb JUNGLE = new BumbleComb("jungle", 6);
    public static final BumbleComb FROZEN = new BumbleComb("frozen", 7);
    public static final BumbleComb SHROOM = new BumbleComb("shroom", 8);
    public static final BumbleComb SANDY = new BumbleComb("sandy", 9);
    public static final BumbleComb CLAY = new BumbleComb("clay", 100);
    public static final BumbleComb STICKY = new BumbleComb("sticky", 101);
    public static final BumbleComb ROYAL = new BumbleComb("royal", 102);
    public static final BumbleComb SOUL = new BumbleComb("soul", 103);
    public static final BumbleComb AMNESIC = new BumbleComb("amnesic", 104);
    public static final BumbleComb MILITARY = new BumbleComb("military", 105);
    public static final BumbleComb PYRO = new BumbleComb("pyro", 200);
    public static final BumbleComb CRYO = new BumbleComb("cryo", 201);
    public static final BumbleComb AERO = new BumbleComb("aero", 202);
    public static final BumbleComb TERA = new BumbleComb("tera", 203);

    /** All combs in legacy {@code bumbleProductStack} order. */
    public static final List<BumbleComb> ALL = List.of(
        HONEY, WATER, MAGIC, NETHER, END, ROCK, JUNGLE, FROZEN, SHROOM, SANDY,
        CLAY, STICKY, ROYAL, SOUL, AMNESIC, MILITARY, PYRO, CRYO, AERO, TERA);

    /** Legacy {@code meta / 100} → comb; unknown families fall back to honey. */
    public static BumbleComb forFamily(int family) {
        for (BumbleComb comb : ALL) {
            if (comb.legacyFamily() == family) return comb;
        }
        return HONEY;
    }

    /** The comb produced by the given bee meta (legacy {@code bumbleProductStack}). */
    public static BumbleComb forMeta(int meta) {
        return forFamily(BumbleMeta.family(meta));
    }

    public static Optional<BumbleComb> byId(String id) {
        for (BumbleComb comb : ALL) {
            if (comb.id().equals(id)) return Optional.of(comb);
        }
        return Optional.empty();
    }
}
