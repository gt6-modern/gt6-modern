// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.junit.jupiter.api.Test;

/**
 * B06 audit-crops P1-8: every legacy ore-dict name FoodCropRuleCatalog listens to either
 * has a generated legacy_oredict tag source or is listed in the explicit deferred set, so
 * dead rule names stay a reviewed decision instead of silent drift. The sibling catalogs
 * (extraction/milling/seed/flower/remaining-direct) keep their own name lists.
 */
class FoodCropTagReachabilityTest {

    /**
     * Crop rule names that no registered modern item carries (external-mod items,
     * material data or excluded variants; B06 audit-crops 2026-12-31).
     */
    private static final Set<String> DEFERRED = Set.of(
        "crop_abyssal_oats",
        "crop_acorn",
        "crop_allspice",
        "crop_almond",
        "crop_apple",
        "crop_apple_white",
        "crop_apricot",
        "crop_avocado",
        "crop_beechnut",
        "crop_beet",
        "crop_beetroot",
        "crop_berry",
        "crop_black_cherry",
        "crop_blackthorn",
        "crop_brazil_nut",
        "crop_buddha_hand",
        "crop_butternut",
        "crop_cactusfruit",
        "crop_candlenut",
        "crop_cashew",
        "crop_cherry",
        "crop_cherry_plum",
        "crop_chestnut",
        "crop_citron",
        "crop_clove",
        "crop_coffee",
        "crop_crabapple",
        "crop_currants",
        "crop_curryleaf",
        "crop_dark_fruit",
        "crop_date",
        "crop_dragonfruit",
        "crop_elderberry",
        "crop_fig",
        "crop_finger_lime",
        "crop_gingko_nut",
        "crop_grape",
        "crop_grapefruit",
        "crop_heartberry",
        "crop_hellderberry",
        "crop_hemp",
        "crop_juniper",
        "crop_key_lime",
        "crop_kiwi",
        "crop_kumquat",
        "crop_lime",
        "crop_manderin",
        "crop_mango",
        "crop_nectarine",
        "crop_nutmeg",
        "crop_olive",
        "crop_orange",
        "crop_osange_orange",
        "crop_papaya",
        "crop_peach",
        "crop_peanuts",
        "crop_pear",
        "crop_pecan",
        "crop_pecannut",
        "crop_peppercorn",
        "crop_persimmon",
        "crop_pineapple",
        "crop_pistachio",
        "crop_plantain",
        "crop_plum",
        "crop_pomelo",
        "crop_prickly_pair",
        "crop_red_banana",
        "crop_rowanberry",
        "crop_sand_pear",
        "crop_satsuma",
        "crop_sour_cherry",
        "crop_soybean",
        "crop_star_anise",
        "crop_starfruit",
        "crop_sunflower",
        "crop_swampberry",
        "crop_tangerine",
        "crop_tea",
        "crop_torchberry",
        "crop_truffle",
        "crop_walnut",
        "crop_wild_cherry",
        "crop_wild_rice",
        "crop_wildcarrots",
        "crop_wyndberry",
        "fruits_acresia"
    );

    @Test
    void everyCropRuleNameIsEitherTaggedOrExplicitlyDeferred() throws IOException {
        Path tags = repoRoot().resolve(
            "neoforge/src/generated/resources/data/gt6modern/tags/item/legacy_oredict");
        Set<String> tagFiles;
        try (var stream = Files.list(tags)) {
            tagFiles = stream.map(p -> p.getFileName().toString())
                .filter(name -> name.endsWith(".json"))
                .map(name -> name.substring(0, name.length() - 5))
                .collect(Collectors.toSet());
        }
        Set<String> dead = new TreeSet<>();
        int live = 0;
        for (String name : FoodCropRuleCatalog.allLegacyNames()) {
            String path = FoodCropRuleCatalog.tag(name).path();
            String file = path.substring(path.lastIndexOf('/') + 1);
            if (tagFiles.contains(file)) live++;
            else dead.add(file);
        }
        assertEquals(42, live, "crop rule names backed by a generated legacy_oredict tag");
        assertEquals(DEFERRED, dead, "dead crop rule names must match the reviewed deferred set");
    }

    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found above " + System.getProperty("user.dir"));
        }
        return dir;
    }
}
