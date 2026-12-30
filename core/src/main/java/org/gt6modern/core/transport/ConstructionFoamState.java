// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.UUID;

/** Immutable connector coating, independent of fluid storage and transport. */
public record ConstructionFoamState(boolean foamed, boolean dried, boolean owned, int color, UUID owner) {
    public static final ConstructionFoamState BARE = new ConstructionFoamState(false, false, false, 0, null);

    public ConstructionFoamState {
        if (color < 0 || color > 15 || !foamed && (dried || owned || color != 0 || owner != null)
                || !owned && owner != null) throw new IllegalArgumentException("Invalid construction foam state");
    }

    public boolean allows(UUID actor) {
        return !dried || !owned || owner == null || owner.equals(actor);
    }

    public ConstructionFoamState apply(int diameterPixels, int color, boolean owned, UUID actor) {
        if (foamed || diameterPixels <= 0 || diameterPixels >= 16) return this;
        return new ConstructionFoamState(true, false, owned, color, owned ? actor : null);
    }

    public ConstructionFoamState dry() {
        return foamed && !dried ? new ConstructionFoamState(true, true, owned, color, owner) : this;
    }

    /** The timer is loaded host age, not coating age; the caller owns randomness. */
    public ConstructionFoamState tick(long loadedTicks, int oneIn5900) {
        return loadedTicks >= 100 && oneIn5900 == 0 ? dry() : this;
    }

    public ConstructionFoamState remove(UUID actor) {
        return foamed && dried && allows(actor) ? BARE : this;
    }

    public ConstructionFoamState placedBy(UUID actor) {
        return owned ? new ConstructionFoamState(foamed, dried, true, color, actor) : this;
    }
}
