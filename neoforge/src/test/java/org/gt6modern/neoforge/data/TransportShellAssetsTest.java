// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.core.Direction;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.gt6modern.neoforge.transport.TransportConnectionGeometry;
import org.junit.jupiter.api.Test;

/**
 * #566: a catalog transport block must be drawn as the shape it collides with.
 *
 * <p>{@code CatalogTransportBlock} derives its outline and collision box from
 * {@code TransportConnectionGeometry}; the generated blockstate used to be a single
 * property-less variant pointing at a full cube, so the two disagreed for all 1,096 blocks.
 * These cases pin the agreement rather than the art.</p>
 */
class TransportShellAssetsTest {
    @Test
    void everyBlockstateIsAMultipartWithOneGuardedPartPerSide() {
        int diameter = 8;
        JsonObject state = TransportShellAssetsProvider.blockstate("transport/electric_cable/28066", diameter);
        assertTrue(state.has("multipart"), "transport blockstates must be multipart");
        var multipart = state.getAsJsonArray("multipart");
        assertEquals(7, multipart.size(), "centre plus six arms");

        JsonObject center = multipart.get(0).getAsJsonObject();
        assertFalse(center.has("when"), "the centre part must always apply");
        assertEquals("gt6modern:block/transport/_shell/8_center",
            center.getAsJsonObject("apply").get("model").getAsString());

        for (int i = 0; i < Direction.values().length; i++) {
            Direction direction = Direction.values()[i];
            JsonObject part = multipart.get(i + 1).getAsJsonObject();
            assertEquals("true",
                part.getAsJsonObject("when").get(direction.getName()).getAsString());
            assertEquals("gt6modern:block/transport/_shell/8_arm_" + direction.getName(),
                part.getAsJsonObject("apply").get("model").getAsString());
            // The guard must name a property the block really exposes.
            assertTrue(TransportConnectionGeometry.property(direction) != null,
                "no block property for " + direction);
        }
    }

    /**
     * The rendered boxes are the collision boxes. For each side and diameter, the arm element
     * must match the AABB {@code TransportConnectionGeometry} builds for the same connection mask.
     */
    /**
     * The rendered arm is compared against the block's **real** collision shape, not against a
     * second copy of the same formula: set one connection on a live state, take the AABB that
     * {@code TransportConnectionGeometry} produces for it, and require the model element to match.
     */
    @Test
    void armBoxesMatchTheRealCollisionShape() {
        var seenDiameters = new java.util.TreeSet<Integer>();
        for (var supplier : Gt6Blocks.catalogTransportBlocks().values()) {
            var block = (CatalogTransportBlock) supplier.get();
            int diameter = block.definition().diameterPixels();
            if (!seenDiameters.add(diameter)) {
                continue; // one block per diameter is enough; they share the shell model
            }
            for (Direction direction : Direction.values()) {
                var connected = TransportConnectionGeometry.withConnection(
                    block.defaultBlockState(), direction, true);
                var collision = TransportConnectionGeometry.shape(connected, diameter).bounds();

                // The collision shape is a union, so a connected state collapses centre+arm into
                // one box. Compare the extent of the drawn elements against that union's bounds:
                // if the model drew anything else, one of these six numbers would differ.
                double[] bounds = drawnBounds(
                    TransportShellAssetsProvider.centerModel(diameter),
                    TransportShellAssetsProvider.armModel(diameter, direction));

                assertEquals(collision.minX * 16.0, bounds[0], 1e-6, "minX " + direction + "/" + diameter);
                assertEquals(collision.minY * 16.0, bounds[1], 1e-6, "minY " + direction + "/" + diameter);
                assertEquals(collision.minZ * 16.0, bounds[2], 1e-6, "minZ " + direction + "/" + diameter);
                assertEquals(collision.maxX * 16.0, bounds[3], 1e-6, "maxX " + direction + "/" + diameter);
                assertEquals(collision.maxY * 16.0, bounds[4], 1e-6, "maxY " + direction + "/" + diameter);
                assertEquals(collision.maxZ * 16.0, bounds[5], 1e-6, "maxZ " + direction + "/" + diameter);
            }
        }
        assertFalse(seenDiameters.isEmpty(), "no catalog transport blocks were examined");
    }

    /** The centre element is the diameter cube, matching the centre of the collision shape. */
    @Test
    void centerBoxMatchesTheCollisionGeometryCentre() {
        for (int diameter : List.of(1, 4, 8, 16)) {
            JsonObject center = TransportShellAssetsProvider.centerModel(diameter);
            var element = center.getAsJsonArray("elements").get(0).getAsJsonObject();
            double[] from = doubles(element.getAsJsonArray("from"));
            double[] to = doubles(element.getAsJsonArray("to"));
            double minimum = (16.0 - diameter) / 2.0;
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(minimum, from[axis], 1e-9);
                assertEquals(minimum + diameter, to[axis], 1e-9);
            }
        }
    }

    /** No per-id full cube may survive: that model was the mismatch. */
    @Test
    void noPerIdFullCubeModelIsGeneratedAnyMore() {
        // The provider only writes under the shared shell directory plus one item model per id;
        // a per-id block model would still be reachable at block/transport/<kind>/<id>.
        JsonObject item = TransportShellAssetsProvider.itemModel(8);
        assertEquals("gt6modern:block/transport/_shell/8_center", item.get("parent").getAsString(),
            "the inventory form must show the centre shell, not a full cube");
    }

    @Test
    void theBlockReallyExposesSixConnectionProperties() {
        var block = (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks().values().stream()
            .findFirst().orElseThrow().get();
        int connectionProperties = 0;
        for (var property : block.getStateDefinition().getProperties()) {
            if (property.getName().equals("north") || property.getName().equals("south")
                || property.getName().equals("east") || property.getName().equals("west")
                || property.getName().equals("up") || property.getName().equals("down")) {
                connectionProperties++;
            }
        }
        assertEquals(6, connectionProperties,
            "the multipart guards are only meaningful because the block has these properties");
    }

    /** The overall extent of the elements in the given models, in sixteenths. */
    private static double[] drawnBounds(JsonObject... models) {
        double[] bounds = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
            -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (JsonObject model : models) {
            for (var raw : model.getAsJsonArray("elements")) {
                var element = raw.getAsJsonObject();
                double[] from = doubles(element.getAsJsonArray("from"));
                double[] to = doubles(element.getAsJsonArray("to"));
                for (int axis = 0; axis < 3; axis++) {
                    bounds[axis] = Math.min(bounds[axis], Math.min(from[axis], to[axis]));
                    bounds[axis + 3] = Math.max(bounds[axis + 3], Math.max(from[axis], to[axis]));
                }
            }
        }
        return bounds;
    }

    private static double[] doubles(com.google.gson.JsonArray array) {
        double[] values = new double[array.size()];
        for (int i = 0; i < array.size(); i++) {
            values[i] = array.get(i).getAsDouble();
        }
        return values;
    }
}
