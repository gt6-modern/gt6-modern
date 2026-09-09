// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/** Exact food source-name bindings; G06's eleven berry/tree bindings remain G06-owned. */
public final class FoodItemTagBindings {
    public record Binding(NamespacedId item, NamespacedId tag, String legacyFile, int legacyLine) {}
    private static final List<Binding> ENTRIES = List.of(
        binding(12004, "cropRye", 57),
        binding(12005, "cropOats", 58),
        binding(12006, "cropBarley", 59),
        binding(12007, "cropRice", 60),
        binding(12010, "flowerCerublossom", 98),
        binding(12011, "flowerDesertNova", 99),
        binding(0, "cropLemon", 273),
        binding(10, "cropTomato", 279),
        binding(20, "cropTomato", 285),
        binding(30, "cropOnion", 290),
        binding(40, "cropCucumber", 296),
        binding(42, "cropPickle", 298),
        binding(42, "foodPickles", 298),
        binding(50, "cropChilipepper", 307),
        binding(60, "cropGrapeGreen", 311),
        binding(61, "foodRaisins", 312),
        binding(63, "cropGrapeWhite", 315),
        binding(64, "foodRaisins", 316),
        binding(66, "cropGrapeRed", 319),
        binding(67, "foodRaisins", 320),
        binding(70, "cropGrapePurple", 323),
        binding(71, "foodRaisins", 324),
        binding(72, "foodChocolateraisins", 327),
        binding(90, "cropBanana", 384),
        binding(100, "cropPomegranate", 390),
        binding(101, "foodRaisins", 391),
        binding(120, "cropGooseberry", 399),
        binding(200, "cropStrawberry", 431),
        binding(210, "cropAppleGreen", 436),
        binding(220, "cropAppleYellow", 443),
        binding(240, "cropAppleDarkRed", 457),
        binding(250, "cropPeanut", 467),
        binding(270, "cropAnanas", 476),
        binding(1000, "foodCheese", 490),
        binding(1060, "foodBoiledegg", 497),
        binding(1061, "foodBoiledegg", 498),
        binding(1070, "foodFriedegg", 499),
        binding(1071, "foodScrambledegg", 500),
        binding(1112, "foodBaconraw", 541),
        binding(1113, "foodBaconcooked", 542),
        binding(1998, "foodScrapmeat", 581),
        binding(32000, "foodDough", 583),
        binding(32001, "foodSugarDough", 584),
        binding(32004, "foodSugarDough", 587),
        binding(32005, "foodSugarDough", 588),
        binding(10000, "foodChum", 594),
        binding(12000, "itemGrass", 53),
        binding(12001, "itemGrassDry", 54),
        binding(12002, "itemGrassMoldy", 55),
        binding(12003, "itemGrassRotten", 56),
        binding(12400, "itemTusk", 201),
        binding(12400, "itemIvory", 201),
        binding(12500, "itemHoof", 206),
        binding(12600, "itemHorn", 213),
        binding(12701, "itemAntler", 218),
        new Binding(NamespacedId.parse("minecraft:apple"), NamespacedId.parse("gt6modern:legacy_oredict/crop_apple_red"),
            "legacy-reference/src/main/java/gregapi/load/LoaderItemData.java", 146),
        new Binding(NamespacedId.parse("minecraft:egg"), NamespacedId.parse("gt6modern:legacy_oredict/item_egg"),
            "legacy-reference/src/main/java/gregapi/load/LoaderItemData.java", 440),
        new Binding(NamespacedId.parse("minecraft:beef"), NamespacedId.parse("gt6modern:legacy_oredict/list_allbeefraw"),
            "legacy-reference/src/main/java/gregapi/load/LoaderItemData.java", 494),
        new Binding(NamespacedId.parse("minecraft:cod"), NamespacedId.parse("gt6modern:legacy_oredict/list_allfishraw"),
            "legacy-reference/src/main/java/gregapi/load/LoaderItemData.java", 501)
    );
    private FoodItemTagBindings() {}
    public static List<Binding> all() { return ENTRIES; }
    private static Binding binding(int metadata, String legacyName, int line) {
        return new Binding(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata),
            NamespacedId.parse("gt6modern:legacy_oredict/" + legacyName.replaceAll(
                "([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT)),
            "legacy-reference/src/main/java/gregtech/items/MultiItemFood.java", line);
    }
}
