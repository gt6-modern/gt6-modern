// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;

/** Pure long-capacity container state; platform adapters retain exact component objects. */
public final class CatalogFluidStorageState {
    private final CatalogFluidStorageDefinition definition;
    private CeramicJugFluid contents;
    private CeramicJugFluid filter;
    public CatalogFluidStorageState(CatalogFluidStorageDefinition definition) {
        this.definition = java.util.Objects.requireNonNull(definition);
    }
    public CatalogFluidStorageDefinition definition() { return definition; }
    public Optional<CeramicJugFluid> contents() { return Optional.ofNullable(contents); }
    public long insert(CeramicJugFluid offered, boolean simple, boolean simulate) {
        if (!definition.accepts(offered, simple) || contents != null && !contents.sameIdentity(offered)
            || filter != null && !filter.sameIdentity(offered)) return 0;
        long current = contents == null ? 0 : contents.amountMb();
        long accepted = Math.min(offered.amountMb(), definition.capacityMb() - current);
        if (!simulate && accepted > 0) {
            contents = offered.withAmount(current + accepted);
            if (definition.keepsFilter()) filter = offered.withAmount(1);
        }
        return accepted;
    }
    public long extract(long requested, boolean simulate) {
        if (contents == null || requested <= 0) return 0;
        long taken = Math.min(contents.amountMb(), requested);
        if (!simulate) contents = taken == contents.amountMb() ? null : contents.withAmount(contents.amountMb() - taken);
        return taken;
    }
    public void restore(CeramicJugFluid restored, boolean simple) {
        restore(restored, definition.keepsFilter() && restored != null ? restored.withAmount(1) : null, simple);
    }
    public void restore(CeramicJugFluid restored, CeramicJugFluid retainedFilter, boolean simple) {
        if (restored != null && (restored.amountMb() > definition.capacityMb()
            || !definition.accepts(restored, simple))) throw new IllegalArgumentException("Invalid fluid storage contents");
        if (retainedFilter != null && (!definition.keepsFilter() || retainedFilter.amountMb() != 1
            || !definition.accepts(retainedFilter, simple)
            || restored != null && !retainedFilter.sameIdentity(restored))) {
            throw new IllegalArgumentException("Invalid retained fluid filter");
        }
        contents = restored;
        filter = retainedFilter;
    }
}
