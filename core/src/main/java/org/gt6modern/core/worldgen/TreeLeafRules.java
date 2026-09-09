// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** BlockTreeLeavesAB/CD.getDrops at 3703e403: independent fruit, conditional sticks. */
public final class TreeLeafRules {
    public enum Product { SAPLING, STICK, HAZELNUT, COCONUT }

    public static List<Product> drops(OverworldTrees.Species species, int fortune,
            IntUnaryOperator random) {
        int chance = fortune <= 0 ? 50 : fortune >= 4 ? 5 : Math.max(5, 50 - (5 << fortune));
        List<Product> result = new ArrayList<>();
        boolean sapling = random.applyAsInt(chance)
            < (species == OverworldTrees.Species.COCONUT ? 2 : 1);
        if (sapling && species == OverworldTrees.Species.BLUESPRUCE) {
            sapling = random.applyAsInt(3) == 0;
        }
        if (sapling) result.add(Product.SAPLING);
        else if ((species == OverworldTrees.Species.WILLOW
                || species == OverworldTrees.Species.BLUEMAHOE
                || species == OverworldTrees.Species.HAZEL) && random.applyAsInt(chance) < 2) {
            result.add(Product.STICK);
        }
        if (species == OverworldTrees.Species.HAZEL && random.applyAsInt(chance) < 2) {
            result.add(Product.HAZELNUT);
        }
        if (species == OverworldTrees.Species.COCONUT && random.applyAsInt(chance) < 2) {
            result.add(Product.COCONUT);
        }
        // Blue-spruce's optional Biomes O' Plenty pinecone does not exist clean-install.
        return List.copyOf(result);
    }

    public static int supportRadius(OverworldTrees.Species species) {
        return switch (species) {
            case RUBBER -> 2;
            case WILLOW, COCONUT -> 4;
            case BLUESPRUCE -> 6;
            default -> 3;
        };
    }

    public static int supportDepth(OverworldTrees.Species species) {
        return switch (species) {
            case BLUEMAHOE -> 4;
            case CINNAMON, RAINBOWOOD -> 3;
            case COCONUT -> 1;
            default -> 2;
        };
    }

    private TreeLeafRules() { }
}
