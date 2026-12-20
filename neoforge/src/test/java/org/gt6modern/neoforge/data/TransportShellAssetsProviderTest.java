// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * #566: the rendered model must be the geometry the block collides with.
 *
 * <p>The two sides are pinned to the same literals rather than to each other: the provider's
 * model space is 0..16 while {@code TransportConnectionGeometry} works in 0..1, and a test that
 * called one to derive the other would pass even if both drifted together. {@code 4} puts the
 * shell faces at 6 and 10, {@code 8} at 4 and 12, {@code 16} at 0 and 16 - the same numbers
 * {@code TransportConnectionGeometryTest} pins on the collision side.</p>
 */
class TransportShellAssetsProviderTest {
    @Test
    void centreShellSpansTheSameBoundsAsTheCollisionCentre() {
        assertCuboid(TransportShellAssetsProvider.centerModel(4), 6, 6, 6, 10, 10, 10);
        assertCuboid(TransportShellAssetsProvider.centerModel(8), 4, 4, 4, 12, 12, 12);
        assertCuboid(TransportShellAssetsProvider.centerModel(16), 0, 0, 0, 16, 16, 16);
    }

    @Test
    void eachArmStartsAtTheShellAndReachesItsOwnBlockEdge() {
        // diameter 8: shell faces at 4..12, so an arm runs 0..4 (down) or 12..16 (up) etc.
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.DOWN), 4, 0, 4, 12, 4, 12);
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.UP), 4, 12, 4, 12, 16, 12);
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.NORTH), 4, 4, 0, 12, 12, 4);
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.SOUTH), 4, 4, 12, 12, 12, 16);
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.WEST), 0, 4, 4, 4, 12, 12);
        assertCuboid(TransportShellAssetsProvider.armModel(8, Direction.EAST), 12, 4, 4, 16, 12, 12);
        assertCuboid(TransportShellAssetsProvider.armModel(4, Direction.UP), 6, 10, 6, 10, 16, 10);
    }

    @Test
    void blockstateDrawsTheCentreAlwaysAndOneArmPerConnectedSide() {
        JsonObject state = TransportShellAssetsProvider.blockstate("transport/pipe/1", 8);
        JsonArray parts = state.getAsJsonArray("multipart");

        assertEquals(7, parts.size(), "one centre part plus one part per direction");
        assertEquals(
            "gt6modern:block/transport/_shell/8_center",
            parts.get(0).getAsJsonObject().getAsJsonObject("apply").get("model").getAsString(),
            "the centre carries no when-clause, so it always draws");
        for (int index = 0; index < Direction.values().length; index++) {
            JsonObject part = parts.get(index + 1).getAsJsonObject();
            Direction direction = Direction.values()[index];
            assertEquals(
                "true",
                part.getAsJsonObject("when").get(direction.getName()).getAsString(),
                "the arm must key off the block property named after its direction");
            assertEquals(
                "gt6modern:block/transport/_shell/8_arm_" + direction.getName(),
                part.getAsJsonObject("apply").get("model").getAsString());
        }
    }

    @Test
    void iconsetShellUsesItsImportedTextureAndTintsEveryFace() {
        String texture = "gt6modern:block/transport/iconsets/axle";
        JsonObject model = TransportShellAssetsProvider.centerModel(6, texture, true);
        assertEquals(texture, model.getAsJsonObject("textures").get("all").getAsString());
        assertEquals(texture, model.getAsJsonObject("textures").get("particle").getAsString());
        assertTintedFaces(model, "centre");
        assertTintedFaces(
            TransportShellAssetsProvider.armModel(6, Direction.EAST, texture, true), "arm");
    }

    @Test
    void placeholderShellStaysUntintedOnIronBlock() {
        JsonObject model = TransportShellAssetsProvider.centerModel(6);
        assertEquals("minecraft:block/iron_block",
            model.getAsJsonObject("textures").get("all").getAsString());
        JsonObject face = model.getAsJsonArray("elements").get(0).getAsJsonObject()
            .getAsJsonObject("faces").getAsJsonObject(Direction.UP.getName());
        assertFalse(face.has("tintindex"),
            "the neutral placeholder must not pick up a material colour");
    }

    @Test
    void iconsetEntriesGetTheirOwnShellKeyWhileOtherKindsShareByDiameter() {
        var catalog = org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault();
        assertEquals("axle_6", TransportShellAssetsProvider.shellKey(
            catalog.byLegacyId(24770).orElseThrow()));
        assertEquals("insulation_full_4", TransportShellAssetsProvider.shellKey(
            catalog.byLegacyId(27006).orElseThrow()));
        assertEquals("wire_2", TransportShellAssetsProvider.shellKey(
            catalog.byLegacyId(27000).orElseThrow()));
        assertEquals("4", TransportShellAssetsProvider.shellKey(
            catalog.byLegacyId(28066).orElseThrow()),
            "a kind without an iconset keeps sharing the diameter shell");
        JsonObject state = TransportShellAssetsProvider.blockstate("axle_6");
        assertEquals("gt6modern:block/transport/_shell/axle_6_center",
            state.getAsJsonArray("multipart").get(0).getAsJsonObject()
                .getAsJsonObject("apply").get("model").getAsString());
        assertEquals("gt6modern:block/transport/_shell/axle_6_center",
            TransportShellAssetsProvider.itemModel("axle_6").get("parent").getAsString());
    }

    private static void assertTintedFaces(JsonObject model, String what) {
        JsonObject faces = model.getAsJsonArray("elements").get(0).getAsJsonObject()
            .getAsJsonObject("faces");
        for (Direction direction : Direction.values()) {
            JsonObject face = faces.getAsJsonObject(direction.getName());
            assertEquals("#all", face.get("texture").getAsString(), what + " " + direction);
            assertEquals(0, face.get("tintindex").getAsInt(),
                what + " " + direction + " must carry the material tint");
        }
    }

    @Test
    void iconsetOverlayIsLayeredUntintedOverTheTintedBase() {
        String base = "gt6modern:block/transport/iconsets/fiber_wire";
        String overlay = "gt6modern:block/transport/iconsets/fiber_wire_overlay";
        JsonObject model = TransportShellAssetsProvider.centerModel(6, base, overlay, true);
        var textures = model.getAsJsonObject("textures");
        assertEquals(base, textures.get("all").getAsString());
        assertEquals(overlay, textures.get("overlay").getAsString());
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size(), "base element plus the overlay element");
        JsonObject baseFaces = elements.get(0).getAsJsonObject().getAsJsonObject("faces");
        JsonObject overlayFaces = elements.get(1).getAsJsonObject().getAsJsonObject("faces");
        for (Direction direction : Direction.values()) {
            JsonObject under = baseFaces.getAsJsonObject(direction.getName());
            JsonObject over = overlayFaces.getAsJsonObject(direction.getName());
            assertEquals("#all", under.get("texture").getAsString());
            assertEquals(0, under.get("tintindex").getAsInt(), "base keeps the material tint");
            assertEquals("#overlay", over.get("texture").getAsString());
            assertFalse(over.has("tintindex"),
                "legacy composites the OVERLAY layer untinted");
        }
        assertEquals(elements.get(0).getAsJsonObject().getAsJsonArray("from"),
            elements.get(1).getAsJsonObject().getAsJsonArray("from"),
            "the overlay sits at the same bounds as the base");
    }

    private static void assertCuboid(
        JsonObject model, double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ
    ) {
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(1, elements.size(), "each shell is exactly one cuboid");
        JsonObject element = elements.get(0).getAsJsonObject();
        assertVector(element.getAsJsonArray("from"), fromX, fromY, fromZ);
        assertVector(element.getAsJsonArray("to"), toX, toY, toZ);
    }

    private static void assertVector(JsonArray vector, double x, double y, double z) {
        assertEquals(3, vector.size());
        assertEquals(x, vector.get(0).getAsDouble(), 1.0e-9);
        assertEquals(y, vector.get(1).getAsDouble(), 1.0e-9);
        assertEquals(z, vector.get(2).getAsDouble(), 1.0e-9);
    }
}
