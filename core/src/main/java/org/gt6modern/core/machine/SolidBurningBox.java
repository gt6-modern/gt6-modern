// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fuel.SolidFuels;

/**
 * Metal 1100–1112/1150–1162 and brick 1199 semantics from MultiTileEntityGeneratorSolid. P12-F06 S3 makes
 * the box fuel-map driven: the M1 {@code Fuel} enum collapses into the
 * reviewed solid-fuel rows ({@link SolidFuels}, including the eleven legacy burning
 * materials and the bounded vanilla plank family), and the per-item heat anchors to the
 * accepted M1 coal row (30,000 heat for 1,600 furnace ticks) scaled linearly
 * with the legacy {@code mFurnaceBurnTime}.
 */
public final class SolidBurningBox {
    /**
     * Snapshot schema 3: fuel, ash and pending ash retain material and form identities.
     * {@code fuelForm} is an opaque platform form tag (kept next to the fuel
     * material so the runtime can hand the untouched stack shape back); the
     * ash shapes are captured from the consumed {@link SolidFuels} row.
     */
    public record Snapshot(int schema, String fuelMaterial, String fuelForm, int fuelCount,
                           String ashMaterial, String ashForm, int ashCount, String pendingMaterial, String pendingForm,
                           int pendingAsh, long heat, boolean burning) {
        public Snapshot {
            if (schema != 3) throw new IllegalArgumentException("invalid solid box schema");
            if (fuelCount < 0 || fuelCount > 64 || ashCount < 0 || ashCount > 64
                || pendingAsh < 0 || pendingAsh > 64 || heat < 0 || heat > 1_000_000
                || (fuelCount > 0 && (fuelMaterial == null || fuelForm == null || !validWoodForm(fuelMaterial, fuelForm)))
                || (ashCount > 0 && !validAsh(ashMaterial, ashForm))
                || (pendingAsh > 0 && !validAsh(pendingMaterial, pendingForm))
                || (fuelCount == 0 && (fuelMaterial != null || fuelForm != null))
                || (ashCount == 0 && (ashMaterial != null || ashForm != null))
                || (pendingAsh == 0 && (pendingMaterial != null || pendingForm != null))) {
                throw new IllegalArgumentException("invalid solid box state");
            }
        }
    }
    private static boolean validWoodForm(String material, String form) {
        boolean plank = switch (form) {
            case "vanilla_oak_planks", "vanilla_spruce_planks", "vanilla_birch_planks",
                 "vanilla_jungle_planks", "vanilla_acacia_planks", "vanilla_dark_oak_planks" -> true;
            default -> false;
        };
        return "gt6modern:wood".equals(material) ? plank : !plank;
    }
    private static boolean validAsh(String material, String form) {
        for (SolidFuels.Row row : SolidFuels.rows()) {
            if (row.hasAsh() && row.ashMaterial().toString().equals(material) && row.ashForm().equals(form)) return true;
        }
        return false;
    }
    public record Tick(long heat, boolean burnFront) {}
    private final int rate;
    private final int efficiency;
    public SolidBurningBox() { this(1102); }
    public static boolean supports(int legacyId) {
        return legacyId == 1199 || legacyId >= 1100 && legacyId <= 1112
            || legacyId >= 1150 && legacyId <= 1162;
    }

    public SolidBurningBox(int legacyId) {
        if (!supports(legacyId)) throw new IllegalArgumentException("unsupported solid box");
        if (legacyId == 1199) {
            rate = 16;
            efficiency = 2500;
            return;
        }
        // Loader_MultiTileEntities: dense metal boxes share efficiency and have 4x rate.
        boolean dense = legacyId >= 1150;
        int ordinary = dense ? legacyId - 50 : legacyId;
        int ordinaryRate = switch (ordinary) {
            case 1100, 1103 -> 16;
            case 1101 -> 20;
            case 1102, 1111 -> 24;
            case 1112 -> 28;
            case 1104 -> 32;
            case 1105 -> 112;
            case 1106, 1110 -> 96;
            case 1107, 1108 -> 128;
            case 1109 -> 256;
            default -> throw new IllegalArgumentException("unsupported solid metal box");
        };
        rate = ordinaryRate * (dense ? 4 : 1);
        efficiency = switch (ordinary) {
            case 1100 -> 5000;
            case 1101 -> 4500;
            case 1102 -> 7500;
            case 1103, 1107, 1109 -> 10000;
            case 1104 -> 7000;
            case 1105, 1106 -> 8500;
            case 1108, 1110, 1112 -> 9000;
            case 1111 -> 8000;
            default -> throw new IllegalArgumentException("unsupported solid metal box");
        };
    }
    public int rate() { return rate; }
    public int efficiency() { return efficiency; }
    private Snapshot state = new Snapshot(3, null, null, 0, null, null, 0, null, null, 0, 0, false);
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot value) { state = Objects.requireNonNull(value); }

    /** Marks the box lit; legacy contact semantics (fire neighbour or player action). */
    public void ignite() {
        if (state.burning) return;
        state = new Snapshot(3, state.fuelMaterial, state.fuelForm, state.fuelCount,
            state.ashMaterial, state.ashForm, state.ashCount, state.pendingMaterial, state.pendingForm, state.pendingAsh,
            state.heat, true);
    }

    /** Accepts the same fuel material and form, or the first stack; M1 slot semantics. */
    public int insert(String fuelMaterial, String fuelForm, int amount, boolean simulate) {
        Objects.requireNonNull(fuelMaterial, "fuelMaterial");
        Objects.requireNonNull(fuelForm, "fuelForm");
        if (SolidFuels.byMaterial(org.gt6modern.core.registry.NamespacedId.parse(fuelMaterial)) == null || !validWoodForm(fuelMaterial, fuelForm)) {
            throw new IllegalArgumentException("not a burning material: " + fuelMaterial);
        }
        if (amount <= 0 || (state.fuelCount > 0
            && (!fuelMaterial.equals(state.fuelMaterial) || !fuelForm.equals(state.fuelForm)))) return 0;
        int accepted = Math.min(amount, 64 - state.fuelCount);
        if (!simulate && accepted > 0) state = new Snapshot(3, fuelMaterial, fuelForm, state.fuelCount + accepted,
            state.ashMaterial, state.ashForm, state.ashCount, state.pendingMaterial, state.pendingForm, state.pendingAsh,
            state.heat, state.burning);
        return accepted;
    }
    public int extractAsh(int amount, boolean simulate) {
        int result = Math.min(Math.max(0, amount), state.ashCount);
        if (!simulate) {
            String ashMaterial = result == state.ashCount ? null : state.ashMaterial;
            String ashForm = result == state.ashCount ? null : state.ashForm;
            state = new Snapshot(3, state.fuelMaterial, state.fuelForm, state.fuelCount,
                ashMaterial, ashForm, state.ashCount - result, state.pendingMaterial, state.pendingForm, state.pendingAsh,
                state.heat, state.burning);
        }
        return result;
    }
    public int extractFuel(int amount, boolean simulate) {
        if (state.burning) return 0;
        int result = Math.min(Math.max(0, amount), state.fuelCount);
        String fuelMaterial = result == state.fuelCount ? null : state.fuelMaterial;
        String fuelForm = result == state.fuelCount ? null : state.fuelForm;
        if (!simulate) state = new Snapshot(3, fuelMaterial, fuelForm, state.fuelCount - result,
            state.ashMaterial, state.ashForm, state.ashCount, state.pendingMaterial, state.pendingForm, state.pendingAsh,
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
        String ashForm = state.ashForm, pendingForm = state.pendingForm;
        if (burnFront) {
            if (pending > 0 && ash + pending <= 64 && (ash == 0 || (ashMaterial.equals(pendingMaterial) && ashForm.equals(pendingForm)))) {
                ashMaterial = pendingMaterial;
                ashForm = pendingForm;
                ash += pending;
                pending = 0;
                pendingMaterial = null;
                pendingForm = null;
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
                    pendingForm = row.ashForm();
                    pending = row.ashCountPerItem();
                }
            }
        }
        String fuelMaterial = fuel == 0 ? null : state.fuelMaterial;
        String fuelForm = fuel == 0 ? null : state.fuelForm;
        state = new Snapshot(3, fuelMaterial, fuelForm, fuel, ashMaterial, ashForm, ash, pendingMaterial, pendingForm,
            pending, heat, heat >= rate);
        return new Tick(offered, burnFront);
    }
}
