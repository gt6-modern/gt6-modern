// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure port of the legacy {@code Drops_SmallOre} drop semantics
 * (legacy-reference 3703e403,
 * {@code gregapi/block/behaviors/Drops_SmallOre.java} L48-L104).
 *
 * <p>A destroyed Small Ore block yields {@code oreMultiplier *
 * oreProcessingMultiplier} primary drops plus a Fortune bonus, and
 * optionally the host material's dust via the legacy secondary roll
 * {@code new Random(x ^ y ^ z).nextInt(3 + fortune) > 1}.</p>
 *
 * <p>Intentional simplification (recorded in the task report): the legacy
 * weighted gem-tier / crushed selector collapses to the material's crushed
 * form, which is the dominant legacy outcome and the only representable ore
 * form in the modern form catalog. The {@code gemLegendary} rare roll and the
 * Gneiss / Petrified Wood {@code rockGt} branch have no modern form and stay
 * deferred. The {@code mTargetCrushing} indirection is not modeled: callers
 * pass the material whose crushed item is dropped.</p>
 */
public final class SmallOreDrops {
    /** Primary drop form: the material's crushed item. */
    public static final MaterialFormId CRUSHED_FORM = MaterialFormId.gt6Modern("crushed");
    /** Secondary drop form: the host material's dust item. */
    public static final MaterialFormId DUST_FORM = MaterialFormId.gt6Modern("dust");

    /** Static drop parameters of one small-ore carrier. */
    public record Spec(
        int oreMultiplier,
        int oreProcessingMultiplier,
        Optional<MaterialId> secondaryHostMaterial
    ) {
        public Spec {
            if (oreMultiplier < 1 || oreProcessingMultiplier < 1) {
                throw new IllegalArgumentException(
                    "Small ore multipliers must be positive: " + oreMultiplier + "x"
                        + oreProcessingMultiplier
                );
            }
            if (secondaryHostMaterial == null) {
                throw new IllegalArgumentException("secondaryHostMaterial must be Optional");
            }
        }

        public static Spec plain(MaterialId secondaryHostMaterial) {
            return new Spec(1, 1, Optional.ofNullable(secondaryHostMaterial));
        }
    }

    /** One resolved drop entry: form item of a material with a stack count. */
    public record Drop(MaterialId material, MaterialFormId form, int count) {
    }

    private SmallOreDrops() {
    }

    /**
     * Deterministically computes the drops of one small-ore block.
     *
     * <p>Exact legacy random contract: {@code new Random(x ^ y ^ z)} warmed up
     * with sixteen {@code nextInt(10000)} draws, then one
     * {@code nextInt((1 + fortune) * multiplier)} draw for the Fortune bonus
     * and one {@code nextInt(3 + fortune)} draw for the secondary host dust.
     * Fortune bonus uses the legacy integer halving
     * {@code nextInt((1 + fortune) * m * p) / 2}.</p>
     */
    public static List<Drop> compute(
        Spec spec,
        MaterialId primaryMaterial,
        int x,
        int y,
        int z,
        int fortune,
        boolean silkTouch
    ) {
        Random random = new Random(x ^ y ^ z);
        for (int i = 0; i < 16; i++) {
            random.nextInt(10000);
        }
        int multiplier = spec.oreMultiplier() * spec.oreProcessingMultiplier();
        int count = Math.max(1, multiplier
            + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0));
        List<Drop> drops = new ArrayList<>();
        drops.add(new Drop(primaryMaterial, CRUSHED_FORM, count));
        if (spec.secondaryHostMaterial().isPresent()
            && random.nextInt(3 + Math.max(0, fortune)) > 1) {
            drops.add(new Drop(spec.secondaryHostMaterial().get(), DUST_FORM, 1));
        }
        return List.copyOf(drops);
    }
}
