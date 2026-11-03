// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fuel.SolidFuels;

/**
 * Bronze 1102 and brick 1199 semantics from MultiTileEntityGeneratorSolid. P12-F06 S3 makes
 * the box fuel-map driven: the M1 {@code Fuel} enum collapses into the
 * reviewed solid-fuel rows ({@link SolidFuels}, the eleven legacy burning
 * materials of MT.java L1521-1531), and the per-item heat anchors to the
 * accepted M1 coal row (30,000 heat for 1,600 furnace ticks) scaled linearly
 * with the legacy {@code mFurnaceBurnTime}.
 */
public final class SolidBurningBox {
    /**
     * Snapshot schema 2: fuel, ash and pending ash are material identities.
     * {@code fuelForm} is an opaque platform form tag (kept next to the fuel
     * material so the runtime can hand the untouched stack shape back); the
     * ash shapes stay derived from the {@link SolidFuels} rows.
     */
    public record Snapshot(int schema, String fuelMaterial, String fuelForm, int fuelCount,
                           String ashMaterial, int ashCount, String pendingMaterial,
                           int pendingAsh, long heat, boolean burning) {
        public Snapshot {
            if (schema != 2) throw new IllegalArgumentException("invalid solid box schema");
            if (fuelCount < 0 || fuelCount > 64 || ashCount < 0 || ashCount > 64
                || pendingAsh < 0 || pendingAsh > 64 || heat < 0 || heat > 1_000_000
                || (fuelCount > 0 && (fuelMaterial == null || fuelForm == null))
                || (ashCount > 0 && ashMaterial == null)
                || (pendingAsh > 0 && pendingMaterial == null)
                || (fuelCount == 0 && (fuelMaterial != null || fuelForm != null))
                || (ashCount == 0 && ashMaterial != null)
                || (pendingAsh == 0 && pendingMaterial != null)) {
                throw new IllegalArgumentException("invalid solid box state");
            }
        }
    }
    public record Tick(long heat, boolean burnFront) {}
    private final int rate;
    private final int efficiency;
    public SolidBurningBox() { this(1102); }
    public SolidBurningBox(int legacyId) {
        if (legacyId != 1102 && legacyId != 1199) throw new IllegalArgumentException("unsupported solid box");
        rate = legacyId == 1199 ? 16 : 24;
        efficiency = legacyId == 1199 ? 2500 : 7500;
    }
    private Snapshot state = new Snapshot(2, null, null, 0, null, 0, null, 0, 0, false);
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot value) { state = Objects.requireNonNull(value); }

    /** Marks the box lit; legacy contact semantics (fire neighbour or player action). */
    public void ignite() {
        if (state.burning) return;
        state = new Snapshot(2, state.fuelMaterial, state.fuelForm, state.fuelCount,
            state.ashMaterial, state.ashCount, state.pendingMaterial, state.pendingAsh,
            state.heat, true);
    }

    /** Accepts the same fuel material and form, or the first stack; M1 slot semantics. */
    public int insert(String fuelMaterial, String fuelForm, int amount, boolean simulate) {
        Objects.requireNonNull(fuelMaterial, "fuelMaterial");
        Objects.requireNonNull(fuelForm, "fuelForm");
        if (SolidFuels.byMaterial(org.gt6modern.core.registry.NamespacedId.parse(fuelMaterial)) == null) {
            throw new IllegalArgumentException("not a burning material: " + fuelMaterial);
        }
        if (amount <= 0 || (state.fuelCount > 0
            && (!fuelMaterial.equals(state.fuelMaterial) || !fuelForm.equals(state.fuelForm)))) return 0;
        int accepted = Math.min(amount, 64 - state.fuelCount);
        if (!simulate && accepted > 0) state = new Snapshot(2, fuelMaterial, fuelForm, state.fuelCount + accepted,
            state.ashMaterial, state.ashCount, state.pendingMaterial, state.pendingAsh,
            state.heat, state.burning);
        return accepted;
    }
    public int extractAsh(int amount, boolean simulate) {
        int result = Math.min(Math.max(0, amount), state.ashCount);
        if (!simulate) {
            String ashMaterial = result == state.ashCount ? null : state.ashMaterial;
            state = new Snapshot(2, state.fuelMaterial, state.fuelForm, state.fuelCount,
                ashMaterial, state.ashCount - result, state.pendingMaterial, state.pendingAsh,
                state.heat, state.burning);
        }
        return result;
    }
    public int extractFuel(int amount, boolean simulate) {
        if (state.burning) return 0;
        int result = Math.min(Math.max(0, amount), state.fuelCount);
        String fuelMaterial = result == state.fuelCount ? null : state.fuelMaterial;
        String fuelForm = result == state.fuelCount ? null : state.fuelForm;
        if (!simulate) state = new Snapshot(2, fuelMaterial, fuelForm, state.fuelCount - result,
            state.ashMaterial, state.ashCount, state.pendingMaterial, state.pendingAsh,
            state.heat, state.burning);
        return result;
    }
    public Tick tick(boolean air) {
        if (!state.burning) return new Tick(0, false);
        long offered = state.heat >= rate ? rate : 0;
        long heat = state.heat - offered;
        boolean burnFront = heat < rate * 2;
        int fuel = state.fuelCount, ash = state.ashCount, pending = state.pendingAsh;
        String ashMaterial = state.ashMaterial, pendingMaterial = state.pendingMaterial;
        if (burnFront) {
            if (pending > 0 && ash + pending <= 64 && (ash == 0 || ashMaterial.equals(pendingMaterial))) {
                ashMaterial = pendingMaterial;
                ash += pending;
                pending = 0;
                pendingMaterial = null;
            }
            if (pending == 0 && fuel > 0 && air) {
                SolidFuels.Row row = SolidFuels.byMaterial(
                    org.gt6modern.core.registry.NamespacedId.parse(state.fuelMaterial));
                fuel--;
                heat += row.burnTicks() * 25 * efficiency / 10000;
                // RecipeMapFurnaceFuel ash view: each burned item leaves the row's
                // ash stack (MT.java setBurning; PeatBituminous leaves nothing).
                if (row.hasAsh()) {
                    pendingMaterial = row.ashMaterial().toString();
                    pending = row.ashCountPerItem();
                }
            }
        }
        String fuelMaterial = fuel == 0 ? null : state.fuelMaterial;
        String fuelForm = fuel == 0 ? null : state.fuelForm;
        state = new Snapshot(2, fuelMaterial, fuelForm, fuel, ashMaterial, ash, pendingMaterial,
            pending, heat, heat >= rate);
        return new Tick(offered, burnFront);
    }
}
