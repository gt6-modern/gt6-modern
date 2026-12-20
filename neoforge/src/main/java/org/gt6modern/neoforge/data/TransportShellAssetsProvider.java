// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;

/**
 * Renders each catalog transport block from the geometry it actually collides with (#566),
 * and draws the axle and wire families with the iconsets imported in #456.
 *
 * <p>{@code CatalogTransportBlock} resolves both its outline and its collision box through
 * {@code TransportConnectionGeometry.shape(state, definition.diameterPixels())}: a centre cube
 * plus one arm per connected side. The generated blockstate, meanwhile, was a single
 * property-less variant pointing at a full {@code cube_all}. So the block a player saw and the
 * block they walked into were two different shapes — solid where the arm geometry is thin, and
 * invisible where an arm extends.</p>
 *
 * <p>This provider emits a multipart blockstate driven by the same six boolean properties the
 * block state definition exposes. Shells are shared: entries with an iconset share one model
 * set per iconset and diameter (tinted by the entry's material colour through block colours,
 * with the iconset's overlay sheet — e.g. {@code fiber_wire_overlay} — layered untinted on
 * top), and every other entry keeps sharing the neutral {@code minecraft:block/iron_block}
 * shell per diameter, so 1,096 blocks still cost a few dozen models instead of 1,096.</p>
 */
public final class TransportShellAssetsProvider implements DataProvider {
    private static final String SHELL_DIR = "transport/_shell";
    private static final String PLACEHOLDER_TEXTURE = "minecraft:block/iron_block";

    private record Shell(int diameter, String texture, String overlay, boolean tinted) {
    }

    private final PackOutput output;

    public TransportShellAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID);

        var shells = new TreeMap<String, Shell>();
        Gt6Blocks.catalogTransportBlocks().forEach((id, supplier) -> {
            TransportCatalogEntry definition = ((CatalogTransportBlock) supplier.get()).definition();
            String shellKey = shellKey(definition);
            TransportIconsetAssets.Art art = TransportIconsetAssets.artOf(definition);
            shells.putIfAbsent(shellKey, art == null
                ? new Shell(definition.diameterPixels(), PLACEHOLDER_TEXTURE, null, false)
                : new Shell(definition.diameterPixels(), art.texture(), art.overlay(), true));
            String path = id.getPath();
            writes.add(DataProvider.saveStable(cache, blockstate(shellKey),
                assets.resolve("blockstates/" + path + ".json")));
            // The inventory form shows the centre shell: a full cube entry in the creative tab
            // for something that is a thin bar in the world would be the same mismatch again.
            writes.add(DataProvider.saveStable(cache, itemModel(shellKey),
                assets.resolve("models/item/" + path + ".json")));
        });

        shells.forEach((shellKey, shell) -> {
            writes.add(DataProvider.saveStable(cache,
                centerModel(shell.diameter(), shell.texture(), shell.overlay(), shell.tinted()),
                assets.resolve("models/block/" + SHELL_DIR + "/" + shellKey + "_center.json")));
            for (Direction direction : Direction.values()) {
                writes.add(DataProvider.saveStable(cache,
                    armModel(shell.diameter(), direction, shell.texture(), shell.overlay(), shell.tinted()),
                    assets.resolve("models/block/" + SHELL_DIR + "/" + shellKey
                        + "_arm_" + direction.getName() + ".json")));
            }
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Transport shell models: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * The model-key stem a catalog entry's shell uses: entries with an iconset get one shell set
     * per iconset and diameter, everything else keeps sharing by diameter alone.
     */
    static String shellKey(TransportCatalogEntry definition) {
        TransportIconsetAssets.Art art = TransportIconsetAssets.artOf(definition);
        return art == null ? Integer.toString(definition.diameterPixels())
            : art.key() + "_" + definition.diameterPixels();
    }

    /**
     * Multipart: the centre always draws, each arm only while its connection property is true.
     * The {@code when} keys are exactly the properties {@code TransportConnectionGeometry}
     * registers on the block state definition.
     */
    static JsonObject blockstate(String path, int diameter) {
        return blockstate(Integer.toString(diameter));
    }

    static JsonObject blockstate(String shellKey) {
        JsonArray multipart = new JsonArray();
        JsonObject center = new JsonObject();
        center.add("apply", reference(SHELL_DIR + "/" + shellKey + "_center"));
        multipart.add(center);
        for (Direction direction : Direction.values()) {
            JsonObject when = new JsonObject();
            when.addProperty(direction.getName(), "true");
            JsonObject part = new JsonObject();
            part.add("when", when);
            part.add("apply", reference(SHELL_DIR + "/" + shellKey + "_arm_" + direction.getName()));
            multipart.add(part);
        }
        JsonObject state = new JsonObject();
        state.add("multipart", multipart);
        return state;
    }

    /** {@code [min, max]} for a diameter, matching {@code TransportConnectionGeometry}. */
    static double[] span(int diameter) {
        if (diameter < 1 || diameter > 16) {
            throw new IllegalArgumentException("Invalid transport diameter: " + diameter);
        }
        double minimum = (16.0 - diameter) / 2.0;
        return new double[] {minimum, minimum + diameter};
    }

    static JsonObject centerModel(int diameter) {
        return centerModel(diameter, PLACEHOLDER_TEXTURE, false);
    }

    static JsonObject centerModel(int diameter, String texture, boolean tinted) {
        return centerModel(diameter, texture, null, tinted);
    }

    static JsonObject centerModel(int diameter, String texture, String overlay, boolean tinted) {
        double[] span = span(diameter);
        return cuboid(span[0], span[0], span[0], span[1], span[1], span[1], texture, overlay, tinted);
    }

    /**
     * One arm: from the centre face out to the block edge, keeping the diameter on the other two
     * axes. The bounds mirror {@code TransportConnectionGeometry.shapes()} entry for entry.
     */
    static JsonObject armModel(int diameter, Direction direction) {
        return armModel(diameter, direction, PLACEHOLDER_TEXTURE, false);
    }

    static JsonObject armModel(int diameter, Direction direction, String texture, boolean tinted) {
        return armModel(diameter, direction, texture, null, tinted);
    }

    static JsonObject armModel(
        int diameter, Direction direction, String texture, String overlay, boolean tinted
    ) {
        double[] span = span(diameter);
        double low = span[0];
        double high = span[1];
        return switch (direction) {
            case DOWN -> cuboid(low, 0, low, high, low, high, texture, overlay, tinted);
            case UP -> cuboid(low, high, low, high, 16, high, texture, overlay, tinted);
            case NORTH -> cuboid(low, low, 0, high, high, low, texture, overlay, tinted);
            case SOUTH -> cuboid(low, low, high, high, high, 16, texture, overlay, tinted);
            case WEST -> cuboid(0, low, low, low, high, high, texture, overlay, tinted);
            case EAST -> cuboid(high, low, low, 16, high, high, texture, overlay, tinted);
        };
    }

    static JsonObject itemModel(int diameter) {
        return itemModel(Integer.toString(diameter));
    }

    static JsonObject itemModel(String shellKey) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/" + SHELL_DIR + "/"
            + shellKey + "_center");
        return model;
    }

    /**
     * One shell model. When the iconset carries an overlay sheet (legacy
     * {@code BlockTextureMulti.get(base, overlay)}: {@code fiber_wire} / {@code logistics_wire}),
     * a second element at the same bounds draws it untinted over the material-tinted base.
     */
    private static JsonObject cuboid(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ,
        String texture, String overlay, boolean tinted
    ) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("ambientocclusion", false);
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", texture);
        textures.addProperty("all", texture);
        if (overlay != null) {
            textures.addProperty("overlay", overlay);
        }
        model.add("textures", textures);

        JsonArray elements = new JsonArray();
        elements.add(cuboidElement(fromX, fromY, fromZ, toX, toY, toZ, "#all", tinted));
        if (overlay != null) {
            elements.add(cuboidElement(fromX, fromY, fromZ, toX, toY, toZ, "#overlay", false));
        }
        model.add("elements", elements);
        return model;
    }

    private static JsonObject cuboidElement(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ,
        String texture, boolean tinted
    ) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray();
        from.add(fromX);
        from.add(fromY);
        from.add(fromZ);
        JsonArray to = new JsonArray();
        to.add(toX);
        to.add(toY);
        to.add(toZ);
        element.add("from", from);
        element.add("to", to);
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", texture);
            if (tinted) {
                face.addProperty("tintindex", 0);
            }
            faces.add(direction.getName(), face);
        }
        element.add("faces", faces);
        return element;
    }

    private static JsonObject reference(String modelPath) {
        JsonObject apply = new JsonObject();
        apply.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + modelPath);
        return apply;
    }
}
