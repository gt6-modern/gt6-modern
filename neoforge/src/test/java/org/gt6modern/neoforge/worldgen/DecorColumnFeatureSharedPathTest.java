// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-183 locks: both decor-column features execute the one shared
 * column-scan skeleton declared by {@link Gt6DecorColumnFeature} (the base
 * owns and finalizes {@code place}), and each feature keeps its own pinned
 * pass configuration on the shared hooks.
 */
class DecorColumnFeatureSharedPathTest {
    @Test
    void bothFeaturesExtendTheSharedSkeleton() {
        assertTrue(Gt6BlackSandFeature.class.getSuperclass()
                == Gt6DecorColumnFeature.class,
            "black sand must execute the shared skeleton");
        assertTrue(Gt6TurfFeature.class.getSuperclass()
                == Gt6DecorColumnFeature.class,
            "turf must execute the shared skeleton");
    }

    @Test
    void theSharedSkeletonOwnsAndFinalizesPlace() throws NoSuchMethodException {
        Method place = Gt6DecorColumnFeature.class.getDeclaredMethod(
            "place", FeaturePlaceContext.class
        );
        assertEquals(Gt6DecorColumnFeature.class, place.getDeclaringClass(),
            "the column scan must live in the shared base");
        assertTrue(Modifier.isFinal(place.getModifiers()),
            "the shared skeleton must not be overridable");
    }

    @Test
    void eachFeatureKeepsItsPinnedPassConfiguration() {
        Gt6BlackSandFeature blackSand = new Gt6BlackSandFeature();
        assertEquals(64, blackSand.chunkProbability());
        assertEquals(1, blackSand.upperOffset());
        assertEquals(16, blackSand.shapeOriginOffset());
        Gt6TurfFeature turf = new Gt6TurfFeature();
        assertEquals(32, turf.chunkProbability());
        assertEquals(1, turf.upperOffset());
        assertEquals(16, turf.shapeOriginOffset());
        // D097: black sand scans seaLevel-12..seaLevel+1 inclusive;
        // turf keeps the legacy exclusive lower bound (seaLevel-11).
        assertEquals(-11, blackSand.lowerBoundY(1));
        assertEquals(-10, turf.lowerBoundY(1));
    }
}
