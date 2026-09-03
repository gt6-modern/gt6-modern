// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.ore.generated.GeneratedReviewedOreProcessingProfiles;
import org.junit.jupiter.api.Test;

class OreProcessingProfileTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final MaterialId COBALTITE = MaterialId.gt6Modern("cobaltite");
    private static final MaterialId GOLD = MaterialId.gt6Modern("gold");
    private static final MaterialId NICKEL = MaterialId.gt6Modern("nickel");
    private static final MaterialId MALACHITE = MaterialId.gt6Modern("malachite");
    private static final MaterialId ARSENIC = MaterialId.gt6Modern("arsenic");

    @Test
    void preservesExactTargetsOrderedByproductsAndImmutableCopies() {
        List<MaterialId> byproducts = new ArrayList<>(List.of(
            COBALTITE, GOLD, NICKEL, MALACHITE, ARSENIC
        ));
        Set<OreProcessingWash> washes = EnumSet.of(OreProcessingWash.PERSULFATE);
        Map<String, String> provenance = new HashMap<>(provenance());

        OreProcessingProfile profile = profile(byproducts, washes, provenance);
        byproducts.clear();
        washes.clear();
        provenance.clear();

        assertEquals(MaterialAmount.ONE_WHOLE, profile.crushingTargetAmount());
        assertEquals(MaterialAmount.ONE_WHOLE, profile.pulverTargetAmount());
        assertEquals(
            List.of("cobaltite", "gold", "nickel", "malachite", "arsenic"),
            profile.byproducts().stream().map(id -> id.value().path()).toList()
        );
        assertEquals(Set.of(OreProcessingWash.PERSULFATE), profile.specialWashes());
        assertEquals("legacy-reference/src/main/java/gregapi/data/MT.java",
            profile.legacyProvenance().get("legacyFile"));
        assertThrows(UnsupportedOperationException.class, () -> profile.byproducts().clear());
        assertThrows(UnsupportedOperationException.class, () -> profile.specialWashes().clear());
        assertThrows(UnsupportedOperationException.class,
            () -> profile.legacyProvenance().clear());
    }

    @Test
    void rejectsNonPositiveMultipliersAndNegativeToolQuality() {
        assertThrows(IllegalArgumentException.class, () -> new OreProcessingProfile(
            COPPER, COPPER, MaterialAmount.ONE_WHOLE, COPPER, MaterialAmount.ONE_WHOLE,
            0, 1, 0, List.of(GOLD), Set.of(), "materials/copper", provenance()
        ));
        assertThrows(IllegalArgumentException.class, () -> new OreProcessingProfile(
            COPPER, COPPER, MaterialAmount.ONE_WHOLE, COPPER, MaterialAmount.ONE_WHOLE,
            1, -1, 0, List.of(GOLD), Set.of(), "materials/copper", provenance()
        ));
        assertThrows(IllegalArgumentException.class, () -> new OreProcessingProfile(
            COPPER, COPPER, MaterialAmount.ONE_WHOLE, COPPER, MaterialAmount.ONE_WHOLE,
            1, 1, -1, List.of(GOLD), Set.of(), "materials/copper", provenance()
        ));
    }

    @Test
    void rejectsZeroTargetsSelfOrDuplicateByproductsAndNullWashes() {
        assertThrows(IllegalArgumentException.class, () -> new OreProcessingProfile(
            COPPER, COPPER, MaterialAmount.ZERO, COPPER, MaterialAmount.ONE_WHOLE,
            1, 1, 0, List.of(GOLD), Set.of(), "materials/copper", provenance()
        ));
        assertThrows(IllegalArgumentException.class, () -> profile(
            List.of(COPPER), Set.of(), provenance()
        ));
        assertThrows(IllegalArgumentException.class, () -> profile(
            List.of(GOLD, GOLD), Set.of(), provenance()
        ));
        Set<OreProcessingWash> withNull = new HashSet<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> profile(
            List.of(GOLD), withNull, provenance()
        ));
    }

    @Test
    void rejectsMissingReviewedIdentityAndProvenance() {
        assertThrows(IllegalArgumentException.class, () -> new OreProcessingProfile(
            COPPER, COPPER, MaterialAmount.ONE_WHOLE, COPPER, MaterialAmount.ONE_WHOLE,
            1, 1, 0, List.of(GOLD), Set.of(), " ", provenance()
        ));
        assertThrows(IllegalArgumentException.class, () -> profile(
            List.of(GOLD), Set.of(), Map.of()
        ));
        Map<String, String> blankFile = new HashMap<>(provenance());
        blankFile.put("legacyFile", " ");
        assertThrows(IllegalArgumentException.class, () -> profile(
            List.of(GOLD), Set.of(), blankFile
        ));
    }

    @Test
    void generatedReviewedProfilesPreserveLiteralTargetsAndByproductOrder() {
        List<OreProcessingProfile> profiles = GeneratedReviewedOreProcessingProfiles.all();
        assertEquals(
            List.of("bauxite", "copper", "gold", "ilmenite", "iron", "oil_shale", "rutile", "tin"),
            profiles.stream().map(profile -> profile.materialId().value().path()).toList()
        );

        Map<String, OreProcessingProfile> byMaterial = profiles.stream().collect(
            java.util.stream.Collectors.toMap(
                profile -> profile.materialId().value().path(),
                profile -> profile
            )
        );
        assertByproducts(byMaterial.get("bauxite"),
            "kaolinite", "ilmenite", "hematite", "alumina", "aluminium_hydroxide");
        assertByproducts(byMaterial.get("copper"),
            "cobaltite", "gold", "nickel", "malachite", "arsenic");
        assertByproducts(byMaterial.get("gold"), "copper", "nickel", "cinnabar");
        assertByproducts(byMaterial.get("ilmenite"),
            "rutile", "hematite", "magnesium_carbonate", "pyrolusite");
        assertByproducts(byMaterial.get("iron"));
        assertByproducts(byMaterial.get("oil_shale"));
        assertByproducts(byMaterial.get("rutile"), "hematite", "zircon");
        assertByproducts(byMaterial.get("tin"),
            "molybdenite", "wolframite", "black_fluorite", "arsenopyrite",
            "stannite", "sperrylite", "huebnerite", "apatite");

        OreProcessingProfile iron = byMaterial.get("iron");
        assertEquals("hematite", iron.crushingTargetMaterial().value().path());
        assertEquals("iron", iron.pulverTargetMaterial().value().path());
        assertEquals(3, iron.oreMultiplier());
        assertEquals(2, iron.toolQuality());
        assertEquals(Set.of(OreProcessingWash.PERSULFATE),
            byMaterial.get("copper").specialWashes());
        assertEquals(Set.of(OreProcessingWash.MERCURY),
            byMaterial.get("gold").specialWashes());
        assertEquals(Set.of(OreProcessingWash.FIRESTONE),
            byMaterial.get("ilmenite").specialWashes());
    }

    private static OreProcessingProfile profile(
        List<MaterialId> byproducts,
        Set<OreProcessingWash> washes,
        Map<String, String> provenance
    ) {
        return new OreProcessingProfile(
            COPPER,
            COPPER,
            MaterialAmount.ONE_WHOLE,
            COPPER,
            MaterialAmount.ONE_WHOLE,
            2,
            1,
            0,
            byproducts,
            washes,
            "materials/0290-copper",
            provenance
        );
    }

    private static Map<String, String> provenance() {
        return Map.of(
            "reviewBasis", "P12-F02 literal profile review",
            "legacyFile", "legacy-reference/src/main/java/gregapi/data/MT.java",
            "legacyLines", "418,3040",
            "registrationSite",
                "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Ores.java:385"
        );
    }

    private static void assertByproducts(OreProcessingProfile profile, String... expected) {
        assertEquals(
            List.of(expected),
            profile.byproducts().stream().map(id -> id.value().path()).toList()
        );
    }
}
