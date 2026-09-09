// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.client.resources.model.BlockModelRotation;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

class WoodSlabPresentationRotationTest {
    @Test
    void generatedRotationPutsTheBottomTemplateInTheOccupiedFacingHalf() throws Exception {
        var factory = StarterBlockStateProvider.class.getDeclaredMethod("slabRotation", String.class);
        factory.setAccessible(true);
        String[] facings = {"down", "up", "north", "south", "west", "east"};
        float[][] centers = {{0, -.25F, 0}, {0, .25F, 0}, {0, 0, -.25F},
            {0, 0, .25F}, {-.25F, 0, 0}, {.25F, 0, 0}};
        for (int index = 0; index < facings.length; index++) {
            int[] rotation = (int[]) factory.invoke(null, facings[index]);
            var actual = new Vector4f(0, -.25F, 0, 1)
                .mul(BlockModelRotation.by(rotation[0], rotation[1]).getRotation().getMatrix());
            assertEquals(centers[index][0], actual.x, .00001, facings[index] + " x");
            assertEquals(centers[index][1], actual.y, .00001, facings[index] + " y");
            assertEquals(centers[index][2], actual.z, .00001, facings[index] + " z");
        }
    }
}
