// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Locale;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;

/**
 * P12-H02 B2-A (T-H02-10): presentation-only rule set that extends the
 * METALLIC/COPPER/SHINY item-icon template discipline to the remaining
 * material-form items of the content catalog.
 *
 * <p>Zero-import policy (captain ruling 2026-09-09): every shape texture is
 * project-original, generated deterministically by {@link FormIconAssetsProvider};
 * no legacy PNG is copied. Forms whose name already matches an existing
 * METALLIC/COPPER/SHINY texture reuse that exact reviewed template instead of a
 * generated shape.</p>
 */
public final class FormIconRules {
    /** Neutral content tint for forms without a starter-material color. */
    public static final String NEUTRAL_TINT = "FFD8D8D8";

    private FormIconRules() {
    }

    /** ITEM-kind form icons are owned by this rule set; ARMOR/TOOL keep their placeholders. */
    public static boolean ownsForm(ContentKind kind) {
        return kind == ContentKind.ITEM;
    }

    /**
     * True when the form path already has an exact METALLIC/COPPER/SHINY base
     * texture, so the model must reuse the reviewed template instead of a
     * generated project-original shape.
     */
    public static boolean hasTemplateTexture(String formPath) {
        return StarterMaterialTextureCatalog.isStaticFormTextureName(formPath);
    }

    /**
     * Deterministic shape class for a form path. The closed set is drawn by
     * {@link FormIconAssetsProvider}; adding a new class requires extending that
     * drawer and the locked-shape test.
     */
    public static String shapeFor(String formPath) {
        String path = formPath.toLowerCase(Locale.ROOT);
        if (path.startsWith("wire")) return "wire";
        if (path.startsWith("cable")) return "cable";
        if (path.startsWith("pipe")) return "pipe";
        if (path.startsWith("plate") || path.startsWith("foil") || path.startsWith("sheet")) {
            return "plate";
        }
        if (path.startsWith("gear") || path.startsWith("rotor")) return "gear";
        if (path.startsWith("ring") || path.startsWith("toroid")) return "ring";
        if (path.startsWith("bolt") || path.startsWith("screw") || path.startsWith("nail")) {
            return "bolt";
        }
        if (path.startsWith("rod") || path.startsWith("stick") || path.startsWith("spring")) {
            return "rod";
        }
        if (path.contains("battery")) return "battery";
        if (path.startsWith("lens")) return "lens";
        if (path.contains("capsule") || path.contains("cell") || path.contains("canister")
            || path.contains("flask") || path.contains("vial") || path.contains("jar")
            || path.contains("bottle")) {
            return "capsule";
        }
        if (path.contains("crate") || path.endsWith("box") || path.contains("box_")) {
            return "crate";
        }
        if (path.startsWith("bullet") || path.startsWith("arrow") || path.startsWith("dart")) {
            return "bullet";
        }
        if (path.contains("rock") || path.contains("chunk") || path.contains("ore")
            || path.startsWith("raw")) {
            return "chunk";
        }
        if (path.contains("gem") || path.contains("opal") || path.contains("jasper")
            || path.contains("fluorite") || path.contains("_eye") || path.contains("pearl")) {
            return "gem";
        }
        if (path.startsWith("paper") || path.contains("book") || path.contains("schematic")
            || path.contains("disk") || path.contains("record") || path.startsWith("data")) {
            return "paper";
        }
        if (path.startsWith("plank") || path.contains("wood") || path.startsWith("log")) {
            return "plank";
        }
        if (path.startsWith("plant") || path.contains("seed") || path.contains("bean")
            || path.contains("berry") || path.contains("leaf") || path.contains("flower")
            || path.contains("bee") || path.startsWith("bamboo")) {
            return "plant";
        }
        return "chunk";
    }

    /**
     * Content tint for a form: starter-material forms reuse the reviewed
     * profile color, everything else stays neutral gray.
     */
    public static String tintHex(FormCatalogEntry form) {
        String material = form.postMaterial() != null && !form.postMaterial().isBlank()
            ? form.postMaterial()
            : form.preMaterial();
        if (material != null && !material.isBlank()) {
            var tint = StarterMaterialTextureCatalog.tintForMaterialName(material);
            if (tint.isPresent()) {
                return tint.orElseThrow();
            }
        }
        return NEUTRAL_TINT;
    }
}
