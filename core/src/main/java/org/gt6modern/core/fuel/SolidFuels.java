// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Solid fuel rows for the 1102 and 1199 burning boxes: eleven
 * legacy burning materials with their vanilla furnace burn times and ash
 * by-products (pinned 3703e403, MT.java L1521-1531 — the trailing numeric
 * constructor argument sets {@code mFurnaceBurnTime = TICKS_PER_SMELT * N}
 * with TICKS_PER_SMELT = 200, and {@code setBurning} names the ash).
 *
 * <p>The furnace fuel map itself stays row-less (its legacy counterpart is
 * derived at runtime from vanilla burn values); this table is the solid
 * consumption view of exactly those derived values. Per-item heat anchors to
 * the reviewed M1 coal row (30,000 heat for 1,600 burn ticks) and scales
 * linearly with {@code mFurnaceBurnTime}, so coal and charcoal keep their
 * accepted M1 behaviour bit-for-bit while the other burning materials follow
 * the same legacy proportion.</p>
 */
public final class SolidFuels {
    /** One burning material: burn ticks, and the ash stack each burned item leaves. */
    public record Row(NamespacedId material, long burnTicks, NamespacedId ashMaterial,
                      String ashForm, int ashCountPerItem) {
        public Row {
            Objects.requireNonNull(material, "material");
            if (burnTicks <= 0) throw new IllegalArgumentException("burnTicks must be positive");
            boolean completeAsh = ashMaterial != null && ashForm != null && ashCountPerItem > 0;
            boolean noAsh = ashMaterial == null && ashForm == null && ashCountPerItem == 0;
            if (!completeAsh && !noAsh) {
                throw new IllegalArgumentException("ash material, form and count must come together");
            }
        }

        public boolean hasAsh() {
            return ashMaterial != null;
        }
    }

    private static final long M1_COAL_BURN_TICKS = 1600;
    private static final long M1_COAL_HEAT = 30_000;

    // The original vanilla plank family is resolved to this row only by the host.
    private static final List<Row> ROWS = List.of(
        new Row(new NamespacedId("gt6modern", "wood"), 300, new NamespacedId("gt6modern", "ashes"), "tiny_dust", 1),
        row("charcoal", 8, "ashes", "dust_small", 1),
        row("coal", 8, "dark_ashes", "dust_small", 1),
        row("coal_coke", 16, "dark_ashes", "tiny_dust", 1),
        row("anthracite", 24, "dark_ashes", "dust_small", 2),
        row("prismane", 48, "dark_ashes", "dust", 1),
        row("lonsdaleite", 96, "dark_ashes", "dust_small", 2),
        row("lignite", 4, "dark_ashes", "dust_small", 1),
        row("lignite_coke", 8, "dark_ashes", "tiny_dust", 1),
        row("pet_coke", 32, "dark_ashes", "tiny_dust", 1),
        row("peat", 10, "ashes", "dust_small", 2),
        // MT.java L1531: PeatBituminous has no setBurning call — it burns to nothing.
        new Row(new NamespacedId("gt6modern", "peat_bituminous"), 2400, null, null, 0)
    );

    private static final Map<NamespacedId, Row> BY_MATERIAL =
        ROWS.stream().collect(Collectors.toUnmodifiableMap(Row::material, Function.identity()));

    private static Row row(String material, long burnMultiplier, String ashMaterial,
                           String ashForm, int ashCountPerItem) {
        return new Row(new NamespacedId("gt6modern", material), burnMultiplier * 200,
            ashMaterial == null ? null : new NamespacedId("gt6modern", ashMaterial),
            ashForm, ashCountPerItem);
    }

    /** The row for a burning material, or null when the material does not burn here. */
    public static Row byMaterial(NamespacedId material) {
        return material == null ? null : BY_MATERIAL.get(material);
    }

    public static List<Row> rows() {
        return ROWS;
    }

    /**
     * Heat released per burned item: the M1 coal anchor (30,000 heat for
     * 1,600 ticks) scaled linearly with the legacy furnace burn time. Every
     * legacy multiplier lands on an exact integer.
     */
    public static long heatPerItem(Row row) {
        Objects.requireNonNull(row, "row");
        return row.burnTicks() * M1_COAL_HEAT / M1_COAL_BURN_TICKS;
    }

    private SolidFuels() {
    }
}
