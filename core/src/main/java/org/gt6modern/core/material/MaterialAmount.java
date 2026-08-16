// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

/** Exact non-negative quantity measured in legacy-compatible material units. */
public record MaterialAmount(long units) implements Comparable<MaterialAmount> {
    /** One normal ingot/dust material unit from GT6's {@code CS.U}. */
    public static final long UNITS_PER_WHOLE = 648_648_000L;
    public static final MaterialAmount ZERO = new MaterialAmount(0);
    public static final MaterialAmount ONE_WHOLE = new MaterialAmount(UNITS_PER_WHOLE);

    public MaterialAmount {
        if (units < 0) {
            throw new IllegalArgumentException("Material amount must not be negative");
        }
    }

    public static MaterialAmount ofWholeFraction(long numerator, long denominator) {
        if (numerator < 0) {
            throw new IllegalArgumentException("Fraction numerator must not be negative");
        }
        if (denominator <= 0) {
            throw new IllegalArgumentException("Fraction denominator must be positive");
        }
        long scaled = Math.multiplyExact(UNITS_PER_WHOLE, numerator);
        if (scaled % denominator != 0) {
            throw new IllegalArgumentException(
                "Fraction is not exactly representable in material units: "
                    + numerator + '/' + denominator
            );
        }
        return new MaterialAmount(scaled / denominator);
    }

    public MaterialAmount plus(MaterialAmount other) {
        return new MaterialAmount(Math.addExact(units, other.units));
    }

    public MaterialAmount minus(MaterialAmount other) {
        if (other.units > units) {
            throw new IllegalArgumentException("Material amount subtraction would be negative");
        }
        return new MaterialAmount(units - other.units);
    }

    public MaterialAmount times(long multiplier) {
        if (multiplier < 0) {
            throw new IllegalArgumentException("Material amount multiplier must not be negative");
        }
        return new MaterialAmount(Math.multiplyExact(units, multiplier));
    }

    @Override
    public int compareTo(MaterialAmount other) {
        return Long.compare(units, other.units);
    }
}
