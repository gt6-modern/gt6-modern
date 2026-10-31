// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;

/**
 * Renders each catalog transport block from the geometry it actually collides with (#566).
 *
 * <p>{@code CatalogTransportBlock} resolves both its outline and its collision box through
 * {@code TransportConnectionGeometry.shape(state, definition.diameterPixels())}: a centre cube
 * plus one arm per connected side. The generated blockstate, meanwhile, was a single
 * property-less variant pointing at a full {@code cube_all}. So the block a player saw and the
 * block they walked into were two different shapes — solid where the arm geometry is thin, and
 * invisible where an arm extends.</p>
 *
 * <p>This provider emits a multipart blockstate driven by the same six boolean properties the
 * block state definition exposes, and the shells are shared per diameter rather than per id, so
 * 1,096 blocks cost a few dozen models instead of 1,096.</p>
 *
 * <p>Textures stay on the existing {@code minecraft:block/iron_block} placeholder: this change
 * is about geometry agreement, not art.</p>
 */
public final class TransportShellAssetsProvider implements DataProvider {
    private static final String SHELL_DIR = "transport/_shell";
    private static final String PLACEHOLDER_TEXTURE = "minecraft:block/iron_block";

    private final PackOutput output;

    public TransportShellAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID);

        var diameters = new TreeSet<Integer>();
        Gt6Blocks.catalogTransportBlocks().forEach((id, supplier) -> {
            int diameter = ((CatalogTransportBlock) supplier.get()).definition().diameterPixels();
            diameters.add(diameter);
            String path = id.getPath();
            writes.add(DataProvider.saveStable(cache, blockstate(path, diameter),
                assets.resolve("blockstates/" + path + ".json")));
            // The inventory form shows the centre shell: a full cube entry in the creative tab
            // for something that is a thin bar in the world would be the same mismatch again.
            writes.add(DataProvider.saveStable(cache, itemModel(diameter),
                assets.resolve("models/item/" + path + ".json")));
        });

        for (int diameter : diameters) {
            writes.add(DataProvider.saveStable(cache, centerModel(diameter),
                assets.resolve("models/block/" + SHELL_DIR + "/" + diameter + "_center.json")));
            for (Direction direction : Direction.values()) {
                writes.add(DataProvider.saveStable(cache, armModel(diameter, direction),
                    assets.resolve("models/block/" + SHELL_DIR + "/" + diameter
                        + "_arm_" + direction.getName() + ".json")));
            }
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Transport shell models: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * Multipart: the centre always draws, each arm only while its connection property is true.
     * The {@code when} keys are exactly the properties {@code TransportConnectionGeometry}
     * registers on the block state definition.
     */
    static JsonObject blockstate(String path, int diameter) {
        JsonArray multipart = new JsonArray();
        JsonObject center = new JsonObject();
        center.add("apply", reference(SHELL_DIR + "/" + diameter + "_center"));
        multipart.add(center);
        for (Direction direction : Direction.values()) {
            JsonObject when = new JsonObject();
            when.addProperty(direction.getName(), "true");
            JsonObject part = new JsonObject();
            part.add("when", when);
            part.add("apply", reference(SHELL_DIR + "/" + diameter + "_arm_" + direction.getName()));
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
        double[] span = span(diameter);
        return cuboid(span[0], span[0], span[0], span[1], span[1], span[1]);
    }

    /**
     * One arm: from the centre face out to the block edge, keeping the diameter on the other two
     * axes. The bounds mirror {@code TransportConnectionGeometry.shapes()} entry for entry.
     */
    static JsonObject armModel(int diameter, Direction direction) {
        double[] span = span(diameter);
        double low = span[0];
        double high = span[1];
        return switch (direction) {
            case DOWN -> cuboid(low, 0, low, high, low, high);
            case UP -> cuboid(low, high, low, high, 16, high);
            case NORTH -> cuboid(low, low, 0, high, high, low);
            case SOUTH -> cuboid(low, low, high, high, high, 16);
            case WEST -> cuboid(0, low, low, low, high, high);
            case EAST -> cuboid(high, low, low, 16, high, high);
        };
    }

    static JsonObject itemModel(int diameter) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/" + SHELL_DIR + "/"
            + diameter + "_center");
        return model;
    }

    private static JsonObject cuboid(
        double fromX, double fromY, double fromZ,
        double toX, double toY, double toZ
    ) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("ambientocclusion", false);
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", PLACEHOLDER_TEXTURE);
        textures.addProperty("all", PLACEHOLDER_TEXTURE);
        model.add("textures", textures);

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
            face.addProperty("texture", "#all");
            faces.add(direction.getName(), face);
        }
        element.add("faces", faces);
        JsonArray elements = new JsonArray();
        elements.add(element);
        model.add("elements", elements);
        return model;
    }

    private static JsonObject reference(String modelPath) {
        JsonObject apply = new JsonObject();
        apply.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + modelPath);
        return apply;
    }
}
