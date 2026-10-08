// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure port of the legacy {@code Drops_SmallOre} drop semantics
 * (legacy-reference 3703e403,
 * {@code gregapi/block/behaviors/Drops_SmallOre.java} L48-L104).
 *
 * <p>Legacy first replaces the block material with
 * {@code aMaterial.mTargetCrushing.mMaterial} and only then evaluates the rock
 * branch, the legendary roll, every gem form selector and the multiplier
 * expression. This port resolves the canonical crushing target exactly once up
 * front and uses it everywhere as the effective material. Only forms actually
 * supported by the content catalog or by a canonical vanilla provider
 * participate; unsupported tier forms fall back to the plain gem form, and the
 * plain gem branch folds into the crushed fallback when no gem is supported.</p>
 *
 * <p>Callers are responsible for supplying multipliers of the resolved
 * crushing target: {@link Spec#oreMultiplier()} and
 * {@link Spec#oreProcessingMultiplier()} are the target material's numbers, not
 * the original block material's numbers.</p>
 */
public final class SmallOreDrops {
    public static final MaterialFormId CRUSHED_FORM = MaterialFormId.gt6Modern("crushed");
    public static final MaterialFormId DUST_FORM = MaterialFormId.gt6Modern("dust");
    public static final MaterialFormId GEM_FORM = MaterialFormId.gt6Modern("gem");
    public static final MaterialFormId GEM_EXQUISITE_FORM = MaterialFormId.gt6Modern("gem_exquisite");
    public static final MaterialFormId GEM_FLAWLESS_FORM = MaterialFormId.gt6Modern("gem_flawless");
    public static final MaterialFormId GEM_FLAWED_FORM = MaterialFormId.gt6Modern("gem_flawed");
    public static final MaterialFormId GEM_CHIPPED_FORM = MaterialFormId.gt6Modern("gem_chipped");
    public static final MaterialFormId GEM_LEGENDARY_FORM = MaterialFormId.gt6Modern("gem_legendary");
    public static final MaterialFormId ROCK_GT_FORM = MaterialFormId.gt6Modern("rock_gt");

    private static final CompleteContentCatalog CATALOG = CompleteContentCatalog.loadDefault();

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

    public record Drop(MaterialId material, MaterialFormId form, int count) {
    }

    private SmallOreDrops() {
    }

    public static List<Drop> compute(
        Spec spec,
        MaterialId primaryMaterial,
        int x,
        int y,
        int z,
        int fortune,
        boolean silkTouch
    ) {
        MaterialId source = CatalogMaterialBindings.catalogId(primaryMaterial);
        MaterialId material = resolveCrushingTarget(source);
        Random random = new Random(x ^ y ^ z);
        for (int i = 0; i < 16; i++) {
            random.nextInt(10000);
        }
        int multiplier = spec.oreMultiplier() * spec.oreProcessingMultiplier();
        List<Drop> drops = new ArrayList<>();

        if (isRockMaterial(material)) {
            int count = Math.max(1, multiplier
                + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0)
                + random.nextInt(2));
            for (int i = 0; i < count; i++) {
                drops.add(new Drop(material, ROCK_GT_FORM, 1));
            }
        } else {
            if (supports(material, GEM_LEGENDARY_FORM)
                && random.nextInt(silkTouch ? 5000 : 10000) <= fortune) {
                drops.add(new Drop(material, GEM_LEGENDARY_FORM, 1));
            } else {
                List<Weighted> selector = buildSelector(material, silkTouch);
                if (!selector.isEmpty()) {
                    int count = Math.max(1, multiplier
                        + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0));
                    int total = 0;
                    for (Weighted w : selector) {
                        total += w.weight;
                    }
                    for (int i = 0; i < count; i++) {
                        int roll = random.nextInt(total);
                        for (Weighted w : selector) {
                            roll -= w.weight;
                            if (roll < 0) {
                                drops.add(new Drop(w.material, w.form, w.count));
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (spec.secondaryHostMaterial().isPresent()) {
            MaterialId host = resolveCrushingTarget(
                CatalogMaterialBindings.catalogId(spec.secondaryHostMaterial().get()));
            boolean secondaryRoll = random.nextInt(3 + Math.max(0, fortune)) > 1;
            if (secondaryRoll && supports(host, DUST_FORM)) {
                drops.add(new Drop(host, DUST_FORM, 1));
            }
        }
        return List.copyOf(drops);
    }

    private static boolean isRockMaterial(MaterialId material) {
        return material.equals(MaterialId.gt6Modern("gneiss"))
            || material.equals(MaterialId.gt6Modern("petrified_wood"));
    }

    private static MaterialId resolveCrushingTarget(MaterialId material) {
        return CatalogMaterialBindings.catalogId(
            org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(material)
                .crushing().materialId());
    }

    private static boolean supports(MaterialId material, MaterialFormId form) {
        return CATALOG.supports(material, form.value().path())
            || CatalogMaterialBindings.vanillaItem(material, form.value().path()).isPresent();
    }

    private static List<Weighted> buildSelector(MaterialId material, boolean silkTouch) {
        List<Weighted> selector = new ArrayList<>();

        boolean plainGem = supports(material, GEM_FORM);
        boolean flawed = supports(material, GEM_FLAWED_FORM);
        boolean chipped = supports(material, GEM_CHIPPED_FORM);
        boolean crushed = supports(material, CRUSHED_FORM);
        boolean dust = supports(material, DUST_FORM);

        if (supports(material, GEM_EXQUISITE_FORM)) {
            add(selector, material, GEM_EXQUISITE_FORM, 1, silkTouch ? 3 : 1);
        } else if (plainGem) {
            add(selector, material, GEM_FORM, 4, silkTouch ? 3 : 1);
        }
        if (supports(material, GEM_FLAWLESS_FORM)) {
            add(selector, material, GEM_FLAWLESS_FORM, 1, silkTouch ? 6 : 2);
        } else if (plainGem) {
            add(selector, material, GEM_FORM, 2, silkTouch ? 6 : 2);
        }
        if (plainGem) {
            add(selector, material, GEM_FORM, 1, silkTouch ? 6 : 12);
        }

        if (flawed) {
            add(selector, material, GEM_FLAWED_FORM, 2, silkTouch ? 10 : 5);
            if (crushed) {
                add(selector, material, CRUSHED_FORM, 1, silkTouch ? 5 : 10);
            }
        } else if (crushed) {
            add(selector, material, CRUSHED_FORM, 1, 15);
        }

        if (chipped) {
            add(selector, material, GEM_CHIPPED_FORM, 4, silkTouch ? 10 : 5);
            if (crushed) {
                add(selector, material, CRUSHED_FORM, 1, silkTouch ? 5 : 10);
            } else if (dust) {
                add(selector, material, DUST_FORM, 1, silkTouch ? 5 : 10);
            }
        } else if (crushed) {
            add(selector, material, CRUSHED_FORM, 1, 15);
        }
        return selector;
    }

    private static void add(
            List<Weighted> selector, MaterialId material, MaterialFormId form, int count, int weight) {
        selector.add(new Weighted(material, form, count, weight));
    }

    private record Weighted(MaterialId material, MaterialFormId form, int count, int weight) {
    }
}
