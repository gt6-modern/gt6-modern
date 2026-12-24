// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Catalog-driven blockstate/block-model/item-model generation for every T127E machine
 * block, including the '/' paths inside the registry id (e.g. machine/autotool/15001).
 */
public final class MachineBlockAssetsProvider implements DataProvider {
    private static final String PLACEHOLDER_TEXTURE = "minecraft:block/iron_block";

    private final PackOutput output;

    public MachineBlockAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        MachineCatalog catalog = MachineCatalog.loadDefault();
        Path chestLockerAssets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
        writes.add(DataProvider.saveStable(cache, materialChestClosedModel(),
            chestLockerAssets.resolve("models/block/machine/storage_item/metal_chest_closed.json")));
        writes.add(DataProvider.saveStable(cache, materialChestClosedModel(true),
            chestLockerAssets.resolve("models/block/machine/storage_item/wood_chest_closed.json")));
        writes.add(DataProvider.saveStable(cache, materialChestClosedModel("loot"),
            chestLockerAssets.resolve("models/block/machine/storage_item/loot_chest_closed.json")));
        writes.add(DataProvider.saveStable(cache, materialLockerModel(true),
            chestLockerAssets.resolve("models/block/machine/storage_item/locker_vertical.json")));
        writes.add(DataProvider.saveStable(cache, materialDrawerModel(true),
            chestLockerAssets.resolve("models/block/machine/storage_item/drawer_vertical.json")));
        for (MachineCatalogEntry entry : catalog.entries()) {
            if (Gt6Blocks.isTreeHole(entry) || Gt6Blocks.isSapBag(entry)) continue; // Specialized CC0 tree geometry provider.
            // D188 / #496: no generated blockstate/model/item model for a row the generator
            // marked as not ported; its historical PNGs stay in the tree.
            if (!Gt6Blocks.ownsItsCatalogShell(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            String path = id.getPath(); // e.g. machine/autotool/15001
            if (CustomGearboxAssets.handles(entry)) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, CustomGearboxAssets.blockstate(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, CustomGearboxAssets.model(entry), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, CustomGearboxAssets.item(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            if (org.gt6modern.neoforge.machine.AdvancedButtonRuntime.handles(entry)) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, AdvancedButtonAssets.blockstate(id), assets.resolve("blockstates/" + path + ".json")));
                for (net.minecraft.core.Direction facing : net.minecraft.core.Direction.values()) {
                    writes.add(DataProvider.saveStable(cache, AdvancedButtonAssets.model(facing),
                        assets.resolve("models/block/" + path + "_" + facing.getName() + ".json")));
                }
                writes.add(DataProvider.saveStable(cache, AdvancedButtonAssets.model(net.minecraft.core.Direction.NORTH),
                    assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            if (UsbSwitchAssets.handles(entry)) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, UsbSwitchAssets.blockstate(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, UsbSwitchAssets.model(entry), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            if (org.gt6modern.neoforge.machine.CatalogChestRuntime.isLootChest(entry)) {
                writes.add(DataProvider.saveStable(cache, bookshelfBlockstateJson(id),
                    chestLockerAssets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, materialChestWorldModel("loot"),
                    chestLockerAssets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, materialChestItemModel("loot"),
                    chestLockerAssets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var chestLocker = org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry);
            if (chestLocker.isPresent()) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                boolean chest = chestLocker.orElseThrow().chest();
                writes.add(DataProvider.saveStable(cache, chest ? bookshelfBlockstateJson(id) : materialLockerBlockstate(id),
                    assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, chest ? materialChestWorldModel(chestLocker.orElseThrow().woodChest()) : materialLockerModel(false),
                    assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, chest ? materialChestItemModel(chestLocker.orElseThrow().woodChest()) : itemJson(id),
                    assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var drawerMass = org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry);
            if (drawerMass.isPresent()) {
                boolean drawer = drawerMass.orElseThrow().drawer();
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, drawer ? materialDrawerBlockstate(id) : bookshelfBlockstateJson(id),
                    assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, drawer ? materialDrawerModel(false)
                    : s9FacingJson("massstorage/standard", true, true), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var materialStorage = org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry);
            if (materialStorage.isPresent()) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, bookshelfBlockstateJson(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, materialStorageModel(materialStorage.orElseThrow()), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var nativeWood = org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry);
            if (nativeWood.isPresent()) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, bookshelfBlockstateJson(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, nativeWoodStorageModel(nativeWood.orElseThrow(),
                    nativeWood.orElseThrow().bookshelf(entry)), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var bookshelf = org.gt6modern.core.machine.BookshelfVariant.forEntry(entry);
            if (bookshelf.isPresent()) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, bookshelfBlockstateJson(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, bookshelfModelJson(bookshelf.get().woodName()), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            var bottleWood = org.gt6modern.core.machine.BottleCrateState.variant(entry);
            if (bottleWood.isPresent()) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                JsonObject states = facingBlockstateJson(id);
                states.getAsJsonObject("variants").remove("facing=up");
                states.getAsJsonObject("variants").remove("facing=down");
                writes.add(DataProvider.saveStable(cache, states, assets.resolve("blockstates").resolve(path + ".json")));
                writes.add(DataProvider.saveStable(cache, bottleCrateModel(bottleWood.get().name()),
                    assets.resolve("models/block").resolve(path + ".json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item").resolve(path + ".json")));
                continue;
            }
            if (org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, keyLockedSafeBlockstateJson(id), assets.resolve("blockstates/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, keyLockedSafeModel(false), assets.resolve("models/block/" + path + ".json")));
                writes.add(DataProvider.saveStable(cache, keyLockedSafeModel(true), assets.resolve("models/block/" + path + "_open.json")));
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item/" + path + ".json")));
                continue;
            }
            String hopperDirectory = hopperTextureDirectory(entry);
            if (hopperDirectory != null) {
                Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
                writes.add(DataProvider.saveStable(cache, hopperBlockstateJson(id), assets.resolve("blockstates").resolve(path + ".json")));
                for (String side : List.of("down", "up", "north", "south", "west", "east")) {
                    String suffix = side.equals("down") ? "" : "_" + side;
                    writes.add(DataProvider.saveStable(cache, hopperModelJson(hopperDirectory, side), assets.resolve("models").resolve("block").resolve(path + suffix + ".json")));
                }
                writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models").resolve("item").resolve(path + ".json")));
                continue;
            }
            S4Family s4 = s4Family(id);
            Integer tail = machineTail(id);
            String s4Battery = tail == null ? null : S4_BATTERY_TEXTURES.get(tail);
            S7Texture s7 = s7Texture(id);
            boolean s7Facing = s7 != null && s7.facing();
            boolean s7Material = s7 == null && isToolMaterialMachine(entry);
            S5Texture s5 = isS5Fluid(entry) ? s5Texture(id) : null;
            String s6Gen = isS6Power(entry) ? s6GeneratorDir(id) : null;
            S6Solar s6Solar = isS6Power(entry) ? s6Solar(id) : null;
            S9Model s9 = s9Model(entry, id);
            boolean s6Steam = isS6Power(entry) && entry.legacyClass().equals("MultiTileEntityEngineSteam");
            writes.add(DataProvider.saveStable(
                cache,
                isFacingOnlyDedicated(entry)
                    ? facingBlockstateJsonForBlock(id)
                    : basicProcessingTexture(id) != null || s4 != null || s6Gen != null || s6Solar != null
                    ? blockDefinedBlockstateJson(id)
                    : s7Facing || s6Steam || entry.family() == MachineFamily.FLUID_PUMP || (s9 != null && s9.facing())
                        ? facingBlockstateJsonForBlock(id) : blockstateJson(id),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("blockstates").resolve(path + ".json")
            ));
            if (basicProcessingTexture(id) != null) {
                String tex = basicProcessingTexture(id);
                writes.add(DataProvider.saveStable(
                    cache,
                    basicMachineJson(tex, false),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
                writes.add(DataProvider.saveStable(
                    cache,
                    basicMachineJson(tex, true),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + "_active.json")
                ));
            } else if (s4 != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s4MachineJson(s4, false),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
                writes.add(DataProvider.saveStable(
                    cache,
                    s4MachineJson(s4, true),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + "_active.json")
                ));
            } else if (s7 != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s7Facing ? s7FacingJson(s7) : s7CubeOverlayJson(s7),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else if (s7Material) {
                writes.add(DataProvider.saveStable(
                    cache,
                    materialMachineJson(),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else if (s6Gen != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s6GeneratorJson(s6Gen, false),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
                writes.add(DataProvider.saveStable(
                    cache,
                    s6GeneratorJson(s6Gen, true),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + "_active.json")
                ));
            } else if (s6Solar != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s6SolarJson(s6Solar, false),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
                writes.add(DataProvider.saveStable(
                    cache,
                    s6SolarJson(s6Solar, true),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + "_active.json")
                ));
            } else if (s6Steam) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s6EngineJson(),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else if (s5 != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s5TankJson(s5),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else if (s4Battery != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s4BatteryJson(s4Battery),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else if (s9 != null) {
                writes.add(DataProvider.saveStable(
                    cache,
                    s9.json(),
                    output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                        .resolve("models/block").resolve(path + ".json")
                ));
            } else
            writes.add(DataProvider.saveStable(
                cache,
                entry.family() == MachineFamily.FLUID_PUMP ? fluidPumpJson()
                    : entry.legacyClass().equals("MultiTileEntityCell") ? cellJson()
                    : entry.legacyId() == 10061 ? pipelineEndpointJson()
                    : Gt6Blocks.isMeasuringPot(entry) ? measuringPotJson() : cubeAllJson(),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("models/block").resolve(path + ".json")
            ));
            writes.add(DataProvider.saveStable(
                cache,
                itemJson(id),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("models/item").resolve(path + ".json")
            ));
        }
        for (var id : Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS.keySet().stream().sorted().toList()) {
            Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID);
            writes.add(DataProvider.saveStable(cache, blockstateJson(id), assets.resolve("blockstates").resolve(id.getPath() + ".json")));
            var model = cubeAllJson();
            model.getAsJsonObject("textures").addProperty("all", "gt6modern:block/legacy/standalone/iconsets/long_dist_pipe_fluid");
            writes.add(DataProvider.saveStable(cache, model, assets.resolve("models/block").resolve(id.getPath() + ".json")));
            writes.add(DataProvider.saveStable(cache, itemJson(id), assets.resolve("models/item").resolve(id.getPath() + ".json")));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    /** Six source directions with a closed/open model, reusing the existing visual state channel. */
    static JsonObject keyLockedSafeBlockstateJson(ResourceLocation id) {
        var directions = facingBlockstateJson(id).getAsJsonObject("variants");
        JsonObject result = new JsonObject(), variants = new JsonObject();
        for (var direction : directions.entrySet()) {
            for (String state : List.of("idle", "active")) {
                var model = direction.getValue().getAsJsonObject().deepCopy();
                if (state.equals("active")) model.addProperty("model", "gt6modern:block/" + id.getPath() + "_open");
                variants.add(direction.getKey() + ",machine_state=" + state, model);
            }
        }
        result.add("variants", variants);
        return result;
    }

    static JsonObject keyLockedSafeModel(boolean opened) {
        JsonObject model = s9FacingJson("safes/keylocked", false, true);
        if (opened) {
            var textures = model.getAsJsonObject("textures");
            for (String name : List.copyOf(textures.keySet())) {
                textures.addProperty(name, textures.get(name).getAsString()
                    .replace("/colored/", "/colored_open/").replace("/overlay/", "/overlay_open/"));
            }
        }
        return model;
    }

    /** Empty world shell: the shared storage renderer owns the complete animated single chest. */
    static JsonObject materialChestWorldModel() { return materialChestWorldModel(false); }

    static JsonObject materialChestWorldModel(boolean wood) {
        return materialChestWorldModel(wood ? "wood" : "metal");
    }

    static JsonObject materialChestWorldModel(String sheet) {
        JsonObject model = new JsonObject();
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", "gt6modern:block/machine/chests/" + sheet + "_colored");
        model.add("textures", textures);
        model.add("elements", new JsonArray());
        return model;
    }

    static JsonObject materialChestItemModel() { return materialChestItemModel(false); }

    static JsonObject materialChestItemModel(boolean wood) {
        return materialChestItemModel(wood ? "wood" : "metal");
    }

    static JsonObject materialChestItemModel(String sheet) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "gt6modern:block/machine/storage_item/" + sheet + "_chest_closed");
        return model;
    }

    /** Closed source cuboids, facing NORTH, with the unchanged 64x64 entity-sheet UVs. */
    static JsonObject materialChestClosedModel() { return materialChestClosedModel(false); }

    static JsonObject materialChestClosedModel(boolean wood) {
        return materialChestClosedModel(wood ? "wood" : "metal");
    }

    static JsonObject materialChestClosedModel(String sheet) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout");
        JsonObject textures = new JsonObject();
        textures.addProperty("base", "gt6modern:block/machine/chests/" + sheet + "_colored");
        textures.addProperty("overlay", "gt6modern:block/machine/chests/" + sheet + "_plain");
        textures.addProperty("particle", "#base");
        model.add("textures", textures);
        JsonArray elements = new JsonArray();
        // Source renderer flips Y/Z. The static item additionally turns SOUTH to NORTH.
        for (boolean overlay : new boolean[]{false, true}) {
            elements.add(chestCuboid(1, 9, 1, 15, 14, 15, 14, 5, 14, 0, 0, overlay, true));
            elements.add(chestCuboid(7, 7, 0, 9, 11, 1, 2, 4, 1, 0, 0, overlay, true));
            elements.add(chestCuboid(1, 0, 1, 15, 10, 15, 14, 10, 14, 0, 19, overlay, true));
        }
        model.add("elements", elements);
        return model;
    }

    /**
     * The same closed chest geometry drawn from one full-colour sheet (#483).
     *
     * <p>Catalog chests are material-parameterised: {@code <sheet>_colored} is a greyscale
     * tint mask, every face carries {@code tintindex: 0}, and {@code <sheet>_plain} is layered
     * on top. A block that is one fixed identity — the dungeon safe — instead draws a dedicated
     * sheet as it is: one element set, no overlay layer and no tint.</p>
     */
    static JsonObject singleTextureChestClosedModel(String texture) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout");
        JsonObject textures = new JsonObject();
        textures.addProperty("base", texture);
        textures.addProperty("particle", texture);
        model.add("textures", textures);
        JsonArray elements = new JsonArray();
        elements.add(chestCuboid(1, 9, 1, 15, 14, 15, 14, 5, 14, 0, 0, false, false));
        elements.add(chestCuboid(7, 7, 0, 9, 11, 1, 2, 4, 1, 0, 0, false, false));
        elements.add(chestCuboid(1, 0, 1, 15, 10, 15, 14, 10, 14, 0, 19, false, false));
        model.add("elements", elements);
        return model;
    }

    private static JsonObject chestCuboid(int x0, int y0, int z0, int x1, int y1, int z1,
            int width, int height, int depth, int u, int v, boolean overlay, boolean tinted) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray(); from.add(x0); from.add(y0); from.add(z0);
        JsonArray to = new JsonArray(); to.add(x1); to.add(y1); to.add(z1);
        element.add("from", from); element.add("to", to);
        JsonObject faces = new JsonObject();
        faces.add("up", chestFace(u + depth, v, u + depth + width, v + depth, 180, overlay, tinted));
        faces.add("down", chestFace(u + depth + width, v + depth, u + depth + 2 * width, v, 180, overlay, tinted));
        faces.add("east", chestFace(u, v + depth, u + depth, v + depth + height, 0, overlay, tinted));
        faces.add("north", chestFace(u + depth, v + depth, u + depth + width, v + depth + height, 0, overlay, tinted));
        faces.add("west", chestFace(u + depth + width, v + depth, u + 2 * depth + width, v + depth + height, 0, overlay, tinted));
        faces.add("south", chestFace(u + 2 * depth + width, v + depth, u + 2 * depth + 2 * width, v + depth + height, 0, overlay, tinted));
        element.add("faces", faces);
        return element;
    }

    private static JsonObject chestFace(int u0, int v0, int u1, int v1, int rotation, boolean overlay, boolean tinted) {
        JsonObject face = new JsonObject();
        face.addProperty("texture", overlay ? "#overlay" : "#base");
        JsonArray uv = new JsonArray(); uv.add(u0 / 4F); uv.add(v0 / 4F); uv.add(u1 / 4F); uv.add(v1 / 4F);
        face.add("uv", uv);
        if (rotation != 0) face.addProperty("rotation", rotation);
        if (!overlay && tinted) face.addProperty("tintindex", 0);
        return face;
    }

    /** Drawer front/back precede world bottom/top; vertical sides always use side textures. */
    static JsonObject materialDrawerModel(boolean vertical) {
        JsonObject model = s9FacingJson("drawers/quad", true, true);
        if (vertical) {
            for (var raw : model.getAsJsonArray("elements")) {
                var faces = raw.getAsJsonObject().getAsJsonObject("faces");
                boolean overlay = faces.getAsJsonObject("up").get("texture").getAsString().startsWith("#overlay_");
                for (String side : List.of("north", "south", "east", "west", "up", "down")) {
                    String texture = side.equals("up") ? "front" : side.equals("down") ? "back" : "side";
                    faces.getAsJsonObject(side).addProperty("texture", "#" + (overlay ? "overlay_" : "") + texture);
                }
            }
        }
        return model;
    }

    static JsonObject materialDrawerBlockstate(ResourceLocation id) {
        JsonObject state = bookshelfBlockstateJson(id);
        JsonObject up = new JsonObject();
        up.addProperty("model", "gt6modern:block/machine/storage_item/drawer_vertical");
        state.getAsJsonObject("variants").add("facing=up", up);
        JsonObject down = up.deepCopy();
        down.addProperty("x", 180);
        state.getAsJsonObject("variants").add("facing=down", down);
        return state;
    }

    /** Source tests bottom/top before front/back, even when the Locker faces UP or DOWN. */
    static JsonObject materialLockerModel(boolean vertical) {
        JsonObject model = s9FacingJson("lockers/normal", true, true);
        if (vertical) {
            for (var raw : model.getAsJsonArray("elements")) {
                var faces = raw.getAsJsonObject().getAsJsonObject("faces");
                boolean overlay = faces.getAsJsonObject("up").get("texture").getAsString().startsWith("#overlay_");
                for (String side : List.of("north", "south", "east", "west")) {
                    faces.getAsJsonObject(side).addProperty("texture", overlay ? "#overlay_side" : "#side");
                }
            }
        }
        return model;
    }

    static JsonObject materialLockerBlockstate(ResourceLocation id) {
        JsonObject state = bookshelfBlockstateJson(id);
        JsonObject vertical = new JsonObject();
        vertical.addProperty("model", "gt6modern:block/machine/storage_item/locker_vertical");
        state.getAsJsonObject("variants").add("facing=up", vertical);
        state.getAsJsonObject("variants").add("facing=down", vertical.deepCopy());
        return state;
    }

    /** Reuses the existing source frame geometry; only the base layer carries material tint. */
    static JsonObject materialStorageModel(org.gt6modern.core.machine.MaterialStorageVariant variant) {
        JsonObject model = variant.bookshelf() ? bookshelfModelJson("oak") : bottleCrateModel("oak");
        String set = CompleteMaterialAppearance.require(variant.materialId()).textureSet().toLowerCase(java.util.Locale.ROOT);
        String texture = MaterialFamilyTextures.blockLocation(set, "casingmachine");
        JsonObject textures = model.getAsJsonObject("textures");
        textures.remove("wood");
        textures.addProperty("base", texture);
        textures.addProperty("overlay",
            MaterialFamilyTextures.blockLocation(set, "casingmachine_overlay"));
        textures.addProperty("particle", "#base");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        JsonArray layers = new JsonArray();
        for (var raw : model.getAsJsonArray("elements")) {
            for (boolean overlay : new boolean[]{false, true}) {
                JsonObject element = raw.getAsJsonObject().deepCopy();
                for (var face : element.getAsJsonObject("faces").entrySet()) {
                    JsonObject values = face.getValue().getAsJsonObject();
                    values.addProperty("texture", overlay ? "#overlay" : "#base");
                    if (!overlay) values.addProperty("tintindex", 0);
                }
                layers.add(element);
            }
        }
        model.add("elements", layers);
        return model;
    }

    /** Same frame geometry, using the already-colored exact native plank sprite without material tint. */
    static JsonObject nativeWoodStorageModel(org.gt6modern.core.machine.NativeWoodStorageVariant wood, boolean shelf) {
        JsonObject model = shelf ? bookshelfModelJson("oak") : bottleCrateModel("oak");
        model.getAsJsonObject("textures").addProperty("wood", wood.texture());
        model.getAsJsonObject("textures").addProperty("particle", "#wood");
        return model;
    }

    /** Source MultiTileEntityBookShelf passes1–6, canonical facing NORTH. */
    static JsonObject bookshelfModelJson(String wood) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        JsonObject textures = new JsonObject();
        textures.addProperty("wood", "minecraft:block/" + wood + "_planks");
        textures.addProperty("particle", "#wood");
        model.add("textures", textures);
        JsonArray elements = new JsonArray();
        elements.add(bookshelfElement(0, 0, 0, 16, 1, 16));
        elements.add(bookshelfElement(0, 15, 0, 16, 16, 16));
        elements.add(bookshelfElement(0, 1, 0, 1, 15, 16));
        elements.add(bookshelfElement(15, 1, 0, 16, 15, 16));
        elements.add(bookshelfElement(1, 1, 7, 15, 15, 9));
        elements.add(bookshelfElement(1, 7, 1, 15, 9, 15));
        model.add("elements", elements);
        return model;
    }

    private static JsonObject bookshelfElement(int x0, int y0, int z0, int x1, int y1, int z1) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray(); from.add(x0); from.add(y0); from.add(z0);
        JsonArray to = new JsonArray(); to.add(x1); to.add(y1); to.add(z1);
        element.add("from", from); element.add("to", to);
        JsonObject faces = new JsonObject();
        for (String side : List.of("north", "south", "east", "west", "up", "down")) {
            JsonObject face = new JsonObject(); face.addProperty("texture", "#wood");
            faces.add(side, face);
        }
        element.add("faces", faces);
        return element;
    }

    static JsonObject bookshelfBlockstateJson(ResourceLocation id) {
        JsonObject state = new JsonObject();
        JsonObject variants = new JsonObject();
        String[] sides = {"north", "east", "south", "west"};
        for (int i = 0; i < sides.length; i++) {
            JsonObject variant = new JsonObject();
            variant.addProperty("model", id.getNamespace() + ":block/" + id.getPath());
            if (i > 0) variant.addProperty("y", i * 90);
            variants.add("facing=" + sides[i], variant);
        }
        state.add("variants", variants);
        return state;
    }

    @Override
    public String getName() {
        return "Machine block assets: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * Dedicated single-block energy hosts that must render rotated six-direction blockstates
     * (battery boxes/chargers and packet converters) expose only BlockStateProperties.FACING
     * (no machine_state). Passive batteries/cells are deliberately excluded so the existing
     * unrotated default blockstateJson fallback handles all passive artwork via cube_bottom_top.
     */
    private static boolean isFacingOnlyDedicated(MachineCatalogEntry entry) {
        return switch (entry.legacyClass()) {
            case "MultiTileEntityBatteryBox", "MultiTileEntityBatteryBoxLarge",
                 "MultiTileEntityCrystalCharger", "MultiTileEntityCrystalChargerLarge" -> true;
            default -> org.gt6modern.neoforge.machine.EnergyConverterBlockEntity.isPacketConverter(entry);
        };
    }

    static JsonObject blockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        if (id.getPath().equals("machine/fluid_tank/10061")) {
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                JsonObject facing = new JsonObject();
                facing.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
                switch (side) {
                    case "south" -> facing.addProperty("y", 180);
                    case "west" -> facing.addProperty("y", 270);
                    case "east" -> facing.addProperty("y", 90);
                    case "up" -> facing.addProperty("x", 270);
                    case "down" -> facing.addProperty("x", 90);
                    default -> { }
                }
                variants.add("facing=" + side, facing);
            }
            root.add("variants", variants);
            return root;
        }
        JsonObject variant = new JsonObject();
        variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
        variants.add("", variant); // default variant applies to every FACING state
        root.add("variants", variants);
        return root;
    }

    private static JsonObject pipelineEndpointJson() {
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout");
        JsonObject textures = new JsonObject();
        for (String side : List.of("front", "back", "side")) {
            textures.addProperty(side, "gt6modern:block/machine/pipeline_fluid/colored/" + side);
            textures.addProperty("overlay_" + side, "gt6modern:block/machine/pipeline_fluid/overlay/" + side);
        }
        textures.addProperty("particle", "#side");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String texture = side.equals("north") ? "front" : side.equals("south") ? "back" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + texture);
                face.addProperty("cullface", side);
                if (!overlay) face.addProperty("tintindex", 0);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Six-direction facing variants mirroring the reviewed pipeline-endpoint scheme:
     * the pump model's north face is its legacy front, so horizontal facings rotate
     * with Y and vertical facings rotate with X. Source: MultiTileEntityPump
     * (TileEntityBase09FacingSingle) with machines/pump/rotation textures.
     */
    static JsonObject facingBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        for (String side : List.of("north", "south", "west", "east", "up", "down")) {
            JsonObject facing = new JsonObject();
            facing.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
            switch (side) {
                case "south" -> facing.addProperty("y", 180);
                case "west" -> facing.addProperty("y", 270);
                case "east" -> facing.addProperty("y", 90);
                case "up" -> facing.addProperty("x", 270);
                case "down" -> facing.addProperty("x", 90);
                default -> { }
            }
            variants.add("facing=" + side, facing);
        }
        root.add("variants", variants);
        return root;
    }

    /**
     * Legacy rotational-pump look: colored base plus static overlay on every face,
     * from the CC0 machines/pump/rotation set. The animated overlay_active layer is
     * deferred until the running state has a client-visible blockstate channel.
     */
    private static JsonObject fluidPumpJson() {
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", "#side");
        for (String side : List.of("front", "back", "side")) {
            textures.addProperty(side, "gt6modern:block/machine/fluid_pump/colored/" + side);
            textures.addProperty("overlay_" + side, "gt6modern:block/machine/fluid_pump/overlay/" + side);
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String texture = side.equals("north") ? "front" : side.equals("south") ? "back" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + texture);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * H03 S8 batch 1: catalog id -> legacy basicmachines texture family, anchored at the
     * pinned legacy source. Loader_MultiTileEntities.java registers each tier with
     * {@code NBT_TEXTURE, "<family>"}; MultiTileEntityBasicMachine.java:177-197 maps that
     * family to machines/basicmachines/<family>/{colored,overlay,overlay_active}/...
     * Batches: oven 20001-20004, shredder 20011-20014, lathe 20041-20044,
     * squeezer 20071-20074, centrifuge 20081-20084 (batch 1);
     * sifter 20051-20054, buzzsaw 20061-20064, compressor 20101-20104,
     * rollingmill 20111-20114, rollbender 20121-20124 (batch 2);
     * electrolyzer 20091-20095, canner 20161-20165, roaster 20171-20174,
     * mixer 20181-20184, distillery 20191-20194, extruder 20201-20204 (batch 3);
     * loom 20211-20214, polarizer 20221-20225, press 20231-20234,
     * smelter 20241-20244, crystallisationcrucible 20251-20254 (batch 4);
     * injector 20261-20265, printer 20271-20275, scannervisuals 20281-20285,
     * sluice 20291-20294, magneticseparator 20301-20305 (batch 5);
     * dryer 20311-20314, laserengraver 20321-20325, laserwelder 20331-20335,
     * autocrafter 20341-20345, electricmixer 20351-20355 (batch 6);
     * electricloom 20361-20365, electricsifter 20371-20375, slicer 20381-20385,
     * laminator 20391-20394, massfab 20411-20415 (batch 7);
     * scannermolecular 20423, replicator 20431-20435, nanofab 20441-20445,
     * catalyticcracker 20481-20484, steamcracker 20491-20494,
     * lightning 20501-20505 (batch 8);
     * sander 20511-20514, burnmixer 20521-20524, plantalyzer 20531-20535,
     * debarker 20551-20554, freezer 20561-20565 (batch 9);
     * cryomixer 20571-20575, boxinator 20581-20585, unboxinator 20591-20595
     * and the single-machine rows coagulator 22000, generifier 22001, bath 22002,
     * fermenter 22003, autoclave 22004, melter 22010 (batch 10, final).
     *
     * The four Crusher rows 20021-20024 are catalog shells of MultiTileEntityBasicMachine
     * (Loader_MultiTileEntities.java:1300-1303, NBT_TEXTURE "crusher"); they are NOT the
     * dedicated T111 kinetic_crusher block, which is a separate registration. Their art
     * lives at machines/basicmachines/crusher in the pinned legacy tree and was imported
     * into gt6modern:block/machine/crusher (see {@link #basicProcessingDirectory}).
     */
    private static final Map<Integer, String> BASIC_PROCESSING_TEXTURES = Map.ofEntries(
        Map.entry(20001, "oven"), Map.entry(20002, "oven"), Map.entry(20003, "oven"), Map.entry(20004, "oven"),
        // Crusher 20021-20024: catalog shells whose imported art sits under machine/crusher, not basicmachines/crusher.
        Map.entry(20021, "crusher"), Map.entry(20022, "crusher"), Map.entry(20023, "crusher"), Map.entry(20024, "crusher"),
        // Bumblelyzer 20541-20545 (MultiTileEntityBasicMachineElectric, machines/basicmachines/bumblelyzer).
        Map.entry(20541, "bumblelyzer"), Map.entry(20542, "bumblelyzer"), Map.entry(20543, "bumblelyzer"),
        Map.entry(20544, "bumblelyzer"), Map.entry(20545, "bumblelyzer"),
        Map.entry(20011, "shredder"), Map.entry(20012, "shredder"), Map.entry(20013, "shredder"), Map.entry(20014, "shredder"),
        Map.entry(20041, "lathe"), Map.entry(20042, "lathe"), Map.entry(20043, "lathe"), Map.entry(20044, "lathe"),
        Map.entry(20071, "squeezer"), Map.entry(20072, "squeezer"), Map.entry(20073, "squeezer"), Map.entry(20074, "squeezer"),
        Map.entry(20081, "centrifuge"), Map.entry(20082, "centrifuge"), Map.entry(20083, "centrifuge"), Map.entry(20084, "centrifuge"),
        Map.entry(20051, "sifter"), Map.entry(20052, "sifter"), Map.entry(20053, "sifter"), Map.entry(20054, "sifter"),
        Map.entry(20061, "buzzsaw"), Map.entry(20062, "buzzsaw"), Map.entry(20063, "buzzsaw"), Map.entry(20064, "buzzsaw"),
        Map.entry(20101, "compressor"), Map.entry(20102, "compressor"), Map.entry(20103, "compressor"), Map.entry(20104, "compressor"),
        Map.entry(20111, "rollingmill"), Map.entry(20112, "rollingmill"), Map.entry(20113, "rollingmill"), Map.entry(20114, "rollingmill"),
        Map.entry(20121, "rollbender"), Map.entry(20122, "rollbender"), Map.entry(20123, "rollbender"), Map.entry(20124, "rollbender"),
        Map.entry(20091, "electrolyzer"), Map.entry(20092, "electrolyzer"), Map.entry(20093, "electrolyzer"), Map.entry(20094, "electrolyzer"), Map.entry(20095, "electrolyzer"),
        Map.entry(20161, "canner"), Map.entry(20162, "canner"), Map.entry(20163, "canner"), Map.entry(20164, "canner"), Map.entry(20165, "canner"),
        Map.entry(20171, "roaster"), Map.entry(20172, "roaster"), Map.entry(20173, "roaster"), Map.entry(20174, "roaster"),
        Map.entry(20181, "mixer"), Map.entry(20182, "mixer"), Map.entry(20183, "mixer"), Map.entry(20184, "mixer"),
        Map.entry(20191, "distillery"), Map.entry(20192, "distillery"), Map.entry(20193, "distillery"), Map.entry(20194, "distillery"),
        Map.entry(20201, "extruder"), Map.entry(20202, "extruder"), Map.entry(20203, "extruder"), Map.entry(20204, "extruder"),
        Map.entry(20211, "loom"), Map.entry(20212, "loom"), Map.entry(20213, "loom"), Map.entry(20214, "loom"),
        Map.entry(20221, "polarizer"), Map.entry(20222, "polarizer"), Map.entry(20223, "polarizer"), Map.entry(20224, "polarizer"), Map.entry(20225, "polarizer"),
        Map.entry(20231, "press"), Map.entry(20232, "press"), Map.entry(20233, "press"), Map.entry(20234, "press"),
        Map.entry(20241, "smelter"), Map.entry(20242, "smelter"), Map.entry(20243, "smelter"), Map.entry(20244, "smelter"),
        Map.entry(20251, "crystallisationcrucible"), Map.entry(20252, "crystallisationcrucible"), Map.entry(20253, "crystallisationcrucible"), Map.entry(20254, "crystallisationcrucible"),
        Map.entry(20261, "injector"), Map.entry(20262, "injector"), Map.entry(20263, "injector"), Map.entry(20264, "injector"), Map.entry(20265, "injector"),
        Map.entry(20271, "printer"), Map.entry(20272, "printer"), Map.entry(20273, "printer"), Map.entry(20274, "printer"), Map.entry(20275, "printer"),
        Map.entry(20281, "scannervisuals"), Map.entry(20282, "scannervisuals"), Map.entry(20283, "scannervisuals"), Map.entry(20284, "scannervisuals"), Map.entry(20285, "scannervisuals"),
        Map.entry(20291, "sluice"), Map.entry(20292, "sluice"), Map.entry(20293, "sluice"), Map.entry(20294, "sluice"),
        Map.entry(20301, "magneticseparator"), Map.entry(20302, "magneticseparator"), Map.entry(20303, "magneticseparator"), Map.entry(20304, "magneticseparator"), Map.entry(20305, "magneticseparator"),
        Map.entry(20311, "dryer"), Map.entry(20312, "dryer"), Map.entry(20313, "dryer"), Map.entry(20314, "dryer"),
        Map.entry(20321, "laserengraver"), Map.entry(20322, "laserengraver"), Map.entry(20323, "laserengraver"), Map.entry(20324, "laserengraver"), Map.entry(20325, "laserengraver"),
        Map.entry(20331, "laserwelder"), Map.entry(20332, "laserwelder"), Map.entry(20333, "laserwelder"), Map.entry(20334, "laserwelder"), Map.entry(20335, "laserwelder"),
        Map.entry(20341, "autocrafter"), Map.entry(20342, "autocrafter"), Map.entry(20343, "autocrafter"), Map.entry(20344, "autocrafter"), Map.entry(20345, "autocrafter"),
        Map.entry(20351, "electricmixer"), Map.entry(20352, "electricmixer"), Map.entry(20353, "electricmixer"), Map.entry(20354, "electricmixer"), Map.entry(20355, "electricmixer"),
        Map.entry(20361, "electricloom"), Map.entry(20362, "electricloom"), Map.entry(20363, "electricloom"), Map.entry(20364, "electricloom"), Map.entry(20365, "electricloom"),
        Map.entry(20371, "electricsifter"), Map.entry(20372, "electricsifter"), Map.entry(20373, "electricsifter"), Map.entry(20374, "electricsifter"), Map.entry(20375, "electricsifter"),
        Map.entry(20381, "slicer"), Map.entry(20382, "slicer"), Map.entry(20383, "slicer"), Map.entry(20384, "slicer"), Map.entry(20385, "slicer"),
        Map.entry(20391, "laminator"), Map.entry(20392, "laminator"), Map.entry(20393, "laminator"), Map.entry(20394, "laminator"),
        Map.entry(20411, "massfab"), Map.entry(20412, "massfab"), Map.entry(20413, "massfab"), Map.entry(20414, "massfab"), Map.entry(20415, "massfab"),
        Map.entry(20423, "scannermolecular"),
        Map.entry(20431, "replicator"), Map.entry(20432, "replicator"), Map.entry(20433, "replicator"), Map.entry(20434, "replicator"), Map.entry(20435, "replicator"),
        Map.entry(20441, "nanofab"), Map.entry(20442, "nanofab"), Map.entry(20443, "nanofab"), Map.entry(20444, "nanofab"), Map.entry(20445, "nanofab"),
        Map.entry(20481, "catalyticcracker"), Map.entry(20482, "catalyticcracker"), Map.entry(20483, "catalyticcracker"), Map.entry(20484, "catalyticcracker"),
        Map.entry(20491, "steamcracker"), Map.entry(20492, "steamcracker"), Map.entry(20493, "steamcracker"), Map.entry(20494, "steamcracker"),
        Map.entry(20501, "lightning"), Map.entry(20502, "lightning"), Map.entry(20503, "lightning"), Map.entry(20504, "lightning"), Map.entry(20505, "lightning"),
        Map.entry(20511, "sander"), Map.entry(20512, "sander"), Map.entry(20513, "sander"), Map.entry(20514, "sander"),
        Map.entry(20521, "burnmixer"), Map.entry(20522, "burnmixer"), Map.entry(20523, "burnmixer"), Map.entry(20524, "burnmixer"),
        Map.entry(20531, "plantalyzer"), Map.entry(20532, "plantalyzer"), Map.entry(20533, "plantalyzer"), Map.entry(20534, "plantalyzer"), Map.entry(20535, "plantalyzer"),
        Map.entry(20551, "debarker"), Map.entry(20552, "debarker"), Map.entry(20553, "debarker"), Map.entry(20554, "debarker"),
        Map.entry(20561, "freezer"), Map.entry(20562, "freezer"), Map.entry(20563, "freezer"), Map.entry(20564, "freezer"), Map.entry(20565, "freezer"),
        Map.entry(20571, "cryomixer"), Map.entry(20572, "cryomixer"), Map.entry(20573, "cryomixer"), Map.entry(20574, "cryomixer"), Map.entry(20575, "cryomixer"),
        Map.entry(20581, "boxinator"), Map.entry(20582, "boxinator"), Map.entry(20583, "boxinator"), Map.entry(20584, "boxinator"), Map.entry(20585, "boxinator"),
        Map.entry(20591, "unboxinator"), Map.entry(20592, "unboxinator"), Map.entry(20593, "unboxinator"), Map.entry(20594, "unboxinator"), Map.entry(20595, "unboxinator"),
        Map.entry(22000, "coagulator"),
        Map.entry(22001, "generifier"),
        Map.entry(22002, "bath"),
        Map.entry(22003, "fermenter"),
        Map.entry(22004, "autoclave"),
        Map.entry(22010, "melter"),
        Map.entry(20131, "rollformer"), Map.entry(20132, "rollformer"), Map.entry(20133, "rollformer"), Map.entry(20134, "rollformer"),
        Map.entry(20141, "clustermill"), Map.entry(20142, "clustermill"), Map.entry(20143, "clustermill"), Map.entry(20144, "clustermill"),
        Map.entry(20151, "wiremill"), Map.entry(20152, "wiremill"), Map.entry(20153, "wiremill"), Map.entry(20154, "wiremill"),
        // H03 S9 batch 2: the multiblock_processor controller rows. TileEntityBase10MultiBlockMachine
        // extends MultiTileEntityBasicMachine, so its NBT_TEXTURE names resolve through the same
        // machines/basicmachines/<family>/{colored,overlay,overlay_active} mapping:
        // coke oven 17000, large centrifuge 17100, distillation tower 17101, large mixer 17102,
        // large electrolyzer 17103, large bath 17104, large coagulator 17105, large electric oven 17106,
        // large sluice 17107, large crusher 17108, large shredder 17109, implosion compressor 17110,
        // cryo distillation tower 17111, large autoclave 17112, large fermenter 17113,
        // large squeezer 17114, fusion reactor 17198, matter fabricator 17199.
        Map.entry(17000, "cokeoven"), Map.entry(17100, "largecentrifuge"), Map.entry(17101, "distillationtower"),
        Map.entry(17102, "largemixer"), Map.entry(17103, "largeelectrolyzer"), Map.entry(17104, "largebath"),
        Map.entry(17105, "largecoagulator"), Map.entry(17106, "largeoven"), Map.entry(17107, "largesluice"),
        Map.entry(17108, "largecrusher"), Map.entry(17109, "largeshredder"), Map.entry(17110, "implosioncompressor"),
        Map.entry(17111, "cryodistillationtower"), Map.entry(17112, "largeautoclave"), Map.entry(17113, "largefermenter"),
        Map.entry(17114, "largesqueezer"), Map.entry(17198, "fusionreactor"), Map.entry(17199, "largemassfab")
        // H03 S9 batch 4/5 flux_compat converters and dynamite (38 ids) are NOT listed here:
        // each class registers its icons through Textures.BlockIcons.CustomIcon("machines/..."),
        // so the per-class directory is the authority and the rows live in S4_TEXTURES
        // (heaters/heat_flux, cooler/cryo_flux, dynamos/flux_rotation, magnets/magnet_flux,
        // lasers/laser_flux, engines/kinetic_flux, motors/rotation_flux, tools/dynamite).
        // Their legacy dirs have no bottom/top/left/right faces (some add cage/engine/
        // engine_hull or the overlay_active_{ls,lf,rs,rf} sets, and dynamite adds
        // colored_active), so the basicMachineJson face set would not resolve either.
    );

    /**
     * H03 S4: catalog id -> legacy energy-domain texture family, anchored at the pinned
     * legacy source. Unlike basic_processing (Loader_MultiTileEntities NBT_TEXTURE),
     * these classes register their textures via their own
     * {@code Textures.BlockIcons.CustomIcon("machines/<dir>/...")} calls, so the
     * per-class CustomIcon path is the authority:
     * transformer_electric 10040-10048 (MultiTileEntityTransformerElectric),
     * longdistancetransformer_electric 10064-10068 (MultiTileEntityLongDistanceTransformer),
     * magnet_electric 10031-10035 (MultiTileEntityMagnetElectric) in batch 1;
     * heat_electric 10001-10005 (MultiTileEntityHeaterElectric),
     * cryo_electric 10161-10165 (MultiTileEntityCoolerElectric),
     * electric_rotation 10111-10115 (MultiTileEntityDynamoElectric),
     * kinetic_electric 10011-10015 (MultiTileEntityEngineElectric),
     * rotation_electric 10021-10025 (MultiTileEntityMotorElectric) in batch 2;
     * rotation_steam 1512-1548 (MultiTileEntityTurbineSteam, 15 rows),
     * motor_liquid 9145-9149+9197-9199 (MultiTileEntityMotorLiquid, diesel) in batch 3;
     * kinetic_rotation 24777-24897 (MultiTileEntityEngineRotation, 13 rows) and
     * transformer_rotation 24778-24898 (MultiTileEntityTransformerRotation, 13 rows)
     * in batch 4 - both swap their whole colored base to an animated colored_active
     * layer while running, carried by the S4Family.baseActive field.
     * The redstone sensors (21 rows, 31000-31023) each name their own
     * machines/redstone/sensors/<name> colored/overlay set in batch 6;
     * quantum_energizer_laser 10121-10125 (MultiTileEntityQuantumEnergizerLaser) in batch 5,
     * crystal_laser / crystal_laser_large 10130-10149 (MultiTileEntityCrystalCharger, 20 rows)
     * and zpm_electricity / zpm_quantum 11170-11171 (the ZPM dechargers) in batch 5, and
     * laser_absorber_electric 10151-10155 (MultiTileEntityLaserAbsorberElectric) in batch 6.
     * laser_electric 10101-10105 (MultiTileEntityLaserElectric) in batch 6.
     * The electric motor and steam turbine legacy running overlays pick one of
     * overlay_active_{lf,ls,rf,rs} by runtime rotation direction/speed; D145 has no
     * rotation channel, so the default slow-clockwise rs set is used.
     * The electric engine has no overlay_active at all (legacy shows running via a
     * render-pass engine-color tint); its active model reuses the static overlay.
     * Legacy {@code overlay_blinking} / {@code overlay_unloaded} middle states are not
     * ported: D145 exposes exactly two presentation states (idle/active).
     */
    record S4Family(String dir, String baseActive, String overlayActive, boolean hasBack) {}

    private static final Map<String, S4Family> S4_FAMILIES = Map.ofEntries(
        Map.entry("transformer_electric", new S4Family("transformers/transformer_electric", "colored", "overlay_active", true)),
        Map.entry("longdistancetransformer_electric", new S4Family("transformers/longdistancetransformer_electric", "colored", "overlay_active", true)),
        Map.entry("magnet_electric", new S4Family("magnets/magnet_electric", "colored", "overlay_active", true)),
        Map.entry("heat_electric", new S4Family("heaters/heat_electric", "colored", "overlay_active", true)),
        Map.entry("cryo_electric", new S4Family("cooler/cryo_electric", "colored", "overlay_active", true)),
        Map.entry("electric_rotation", new S4Family("dynamos/electric_rotation", "colored", "overlay_active", true)),
        Map.entry("kinetic_electric", new S4Family("engines/kinetic_electric", "colored", "overlay", true)),
        Map.entry("rotation_electric", new S4Family("motors/rotation_electric", "colored", "overlay_active_rs", true)),
        Map.entry("rotation_steam", new S4Family("turbines/rotation_steam", "colored", "overlay_active_rs", true)),
        Map.entry("motor_liquid", new S4Family("generators/motor_liquid", "colored", "overlay_active", true)),
        Map.entry("kinetic_rotation", new S4Family("engines/kinetic_rotation", "colored_active", "overlay_active", true)),
        Map.entry("transformer_rotation", new S4Family("transformers/transformer_rotation", "colored_active", "overlay_active", true)),
        Map.entry("battery_electric", new S4Family("energystorages/battery_electric", "colored", "overlay_active", false)),
        Map.entry("battery_electric_large", new S4Family("energystorages/battery_electric_large", "colored", "overlay_active", false)),
        // H03 S9 batch 4: flux_compat converter families.
        Map.entry("heat_flux", new S4Family("heaters/heat_flux", "colored", "overlay_active", true)),
        Map.entry("cryo_flux", new S4Family("cooler/cryo_flux", "colored", "overlay_active", true)),
        Map.entry("flux_rotation", new S4Family("dynamos/flux_rotation", "colored", "overlay_active", true)),
        Map.entry("magnet_flux", new S4Family("magnets/magnet_flux", "colored", "overlay_active", true)),
        Map.entry("laser_flux", new S4Family("lasers/laser_flux", "colored", "overlay_active", true)),
        // Redstone sensors: each class names its own machines/redstone/sensors/<name> set with
        // colored/overlay front/back/side and no active layer, so the family carries "overlay"
        // as its runtime layer. Directory names come from each class's own CustomIcon calls.
        Map.entry("thermometer", new S4Family("redstone/sensors/thermometer", "colored", "overlay", true)),
        Map.entry("luminometer", new S4Family("redstone/sensors/luminometer", "colored", "overlay", true)),
        Map.entry("chronometer", new S4Family("redstone/sensors/chronometer", "colored", "overlay", true)),
        Map.entry("gibblometer", new S4Family("redstone/sensors/gibblometer", "colored", "overlay", true)),
        Map.entry("kilogibblometer", new S4Family("redstone/sensors/kilogibblometer", "colored", "overlay", true)),
        Map.entry("itemometer", new S4Family("redstone/sensors/itemometer", "colored", "overlay", true)),
        Map.entry("stackometer", new S4Family("redstone/sensors/stackometer", "colored", "overlay", true)),
        Map.entry("fluidometer", new S4Family("redstone/sensors/fluidometer", "colored", "overlay", true)),
        Map.entry("bucketometer", new S4Family("redstone/sensors/bucketometer", "colored", "overlay", true)),
        Map.entry("kilobucketometer", new S4Family("redstone/sensors/kilobucketometer", "colored", "overlay", true)),
        Map.entry("lightweightometer", new S4Family("redstone/sensors/lightweightometer", "colored", "overlay", true)),
        Map.entry("mediumweightometer", new S4Family("redstone/sensors/mediumweightometer", "colored", "overlay", true)),
        Map.entry("heavyweightometer", new S4Family("redstone/sensors/heavyweightometer", "colored", "overlay", true)),
        Map.entry("superheavyweightometer", new S4Family("redstone/sensors/superheavyweightometer", "colored", "overlay", true)),
        Map.entry("tpsmeter", new S4Family("redstone/sensors/tpsmeter", "colored", "overlay", true)),
        Map.entry("playercounter", new S4Family("redstone/sensors/playercounter", "colored", "overlay", true)),
        Map.entry("progressmeter", new S4Family("redstone/sensors/progressmeter", "colored", "overlay", true)),
        Map.entry("geigercounter", new S4Family("redstone/sensors/geigercounter", "colored", "overlay", true)),
        Map.entry("electrometer", new S4Family("redstone/sensors/electrometer", "colored", "overlay", true)),
        Map.entry("tachometer", new S4Family("redstone/sensors/tachometer", "colored", "overlay", true)),
        Map.entry("laserometer", new S4Family("redstone/sensors/laserometer", "colored", "overlay", true)),
        // Crystal chargers (MultiTileEntityCrystalCharger / ...Large) and the ZPM dechargers.
        // The chargers name only front/side (hasBack=false, so back reuses side); the ZPM
        // dechargers name all three. Legacy overlay_blinking is not ported - D145 exposes
        // exactly two presentation states.
        Map.entry("crystal_laser",
            new S4Family("energystorages/crystal_laser", "colored", "overlay_active", false)),
        Map.entry("crystal_laser_large",
            new S4Family("energystorages/crystal_laser_large", "colored", "overlay_active", false)),
        Map.entry("zpm_electricity",
            new S4Family("energystorages/zpm_electricity", "colored", "overlay_active", true)),
        Map.entry("zpm_quantum",
            new S4Family("energystorages/zpm_quantum", "colored", "overlay_active", true)),
        // MultiTileEntityQuantumEnergizerLaser (10121-10125) declares the same colored/
        // overlay/overlay_active front/back/side set, under machines/quantumenergizer/quantum_laser.
        Map.entry("quantum_energizer_laser",
            new S4Family("quantumenergizer/quantum_laser", "colored", "overlay_active", true)),
        // MultiTileEntityLaserAbsorberElectric (the laser absorbers 10151-10155) declares the same
        // colored/overlay/overlay_active front/back/side set as the electric lasers, under
        // machines/laserabsorbers/electric_laser.
        Map.entry("laser_absorber_electric",
            new S4Family("laserabsorbers/electric_laser", "colored", "overlay_active", true)),
        // MultiTileEntityLaserElectric (the electric CO2 lasers 10101-10105) declares the same
        // colored/overlay/overlay_active front/back/side set as laser_flux, in its own
        // machines/lasers/laser_electric directory.
        Map.entry("laser_electric", new S4Family("lasers/laser_electric", "colored", "overlay_active", true)),
        Map.entry("kinetic_flux", new S4Family("engines/kinetic_flux", "colored", "overlay", true)),
        Map.entry("rotation_flux", new S4Family("motors/rotation_flux", "colored", "overlay_active_rs", true)),
        // H03 S9 batch 5: dynamite (MultiTileEntityDynamite, machines/tools/dynamite) -
        // lit state swaps the whole base to colored_active (facing + machine_state channel).
        Map.entry("dynamite", new S4Family("tools/dynamite", "colored_active", "overlay_active", true))
        ,
        // MultiTileEntityAutoToolHammer / MultiTileEntityAutoToolIgniter. The hammer carries the
        // full front/back/side set; the igniter names only front and side, so hasBack stays false
        // and its back faces reuse the side texture.
        Map.entry("autotool_hammer",
            new S4Family("autotools/hammer", "colored", "overlay", true)),
        Map.entry("autotool_igniter",
            new S4Family("autotools/igniter", "colored", "overlay", false))
    );

    /**
     * H03 S4 batch 5: catalog id -> legacy battery cell texture set
     * (machines/batteries/{eu,lu}/...). Classes register per-capacity sets via
     * CustomIcon: standard 14000-14024 (MultiTileEntityBatteryEU8..2048),
     * advanced 14030-14044 (MultiTileEntityBatteryAdvEU8..2048),
     * lu 14500-14515 (MultiTileEntityBatteryLU8..8192) in batch 6, plus the
     * PowerCell 14700/14701 and ZPM 14999 iconset cubes (POWERCELL / ZPM
     * BlockIcons constants, registered from iconsets/NAME.png; PowerCell uses
     * POWERCELL_TOP for both vertical faces - there is no POWERCELL_BOTTOM file).
     * The legacy charge-level `bar` overlay is not ported: it is a live charge
     * indicator (tinted per stored energy) and D145 has no charge channel.
     */
    private static final Map<Integer, String> S4_BATTERY_TEXTURES = Map.ofEntries(
        Map.entry(14000, "batteries/eu/standard/8"), Map.entry(14001, "batteries/eu/standard/32"),
        Map.entry(14002, "batteries/eu/standard/128"), Map.entry(14003, "batteries/eu/standard/512"),
        Map.entry(14004, "batteries/eu/standard/2048"),
        Map.entry(14010, "batteries/eu/standard/8"), Map.entry(14011, "batteries/eu/standard/32"),
        Map.entry(14012, "batteries/eu/standard/128"), Map.entry(14013, "batteries/eu/standard/512"),
        Map.entry(14014, "batteries/eu/standard/2048"),
        Map.entry(14020, "batteries/eu/standard/8"), Map.entry(14021, "batteries/eu/standard/32"),
        Map.entry(14022, "batteries/eu/standard/128"), Map.entry(14023, "batteries/eu/standard/512"),
        Map.entry(14024, "batteries/eu/standard/2048"),
        Map.entry(14030, "batteries/eu/advanced/8"), Map.entry(14031, "batteries/eu/advanced/32"),
        Map.entry(14032, "batteries/eu/advanced/128"), Map.entry(14033, "batteries/eu/advanced/512"),
        Map.entry(14034, "batteries/eu/advanced/2048"),
        Map.entry(14040, "batteries/eu/advanced/8"), Map.entry(14041, "batteries/eu/advanced/32"),
        Map.entry(14042, "batteries/eu/advanced/128"), Map.entry(14043, "batteries/eu/advanced/512"),
        Map.entry(14044, "batteries/eu/advanced/2048"),
        Map.entry(14500, "batteries/lu/8"), Map.entry(14501, "batteries/lu/32"),
        Map.entry(14502, "batteries/lu/128"), Map.entry(14503, "batteries/lu/512"),
        Map.entry(14504, "batteries/lu/2048"), Map.entry(14505, "batteries/lu/8192"),
        Map.entry(14510, "batteries/lu/8"), Map.entry(14511, "batteries/lu/32"),
        Map.entry(14512, "batteries/lu/128"), Map.entry(14513, "batteries/lu/512"),
        Map.entry(14514, "batteries/lu/2048"), Map.entry(14515, "batteries/lu/8192"),
        Map.entry(14700, "batteries/powercell"), Map.entry(14701, "batteries/powercell"),
        Map.entry(14999, "batteries/zpm")
    );

    /**
     * Legacy battery cell look (MultiTileEntityBatteryEU8 getTexture2): bottom/top on
     * the vertical faces, sides texture on all four horizontal faces. Non-facing.
     */
    private static JsonObject s4BatteryJson(String dir) {
        String base = "gt6modern:block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "sides");
        textures.addProperty("bottom", base + "bottom");
        textures.addProperty("top", base + "top");
        textures.addProperty("side", base + "sides");
        root.add("textures", textures);
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_bottom_top"));
        return root;
    }


    /**
     * H03 S7: catalog id -> legacy tool_machine fixed texture set, anchored at the pinned
     * legacy source. Authority is each class's Textures.BlockIcons.CustomIcon call (the
     * catalog texture field is empty for every tool_machine row):
     * mortar 32075/32076/32089/32094/32735 (MultiTileEntityMortar),
     * juicer 32722 (MultiTileEntityJuicer), grindstone 32703
     * (MultiTileEntityGrindStone), sifting_table 32702 (MultiTileEntitySiftingTable),
     * mold_coinage 32701 (MultiTileEntityMoldCoinage), mixing_bowl 32706 and the
     * table-top variant 32705 (MultiTileEntityMixingBowl(Table)) in machines/tools/;
     * crafting tables 5000181 (Advanced) and 5500182 (Charging) in
     * machines/craftingtables/. Facing rows use the legacy front/back/side set with the
     * static overlay layer (there is no overlay_active set for either crafting table).
     * The bowl/coinage/stone inner-detail textures (insides, middle*, hole, axle, legs
     * faces of the small legacy geometry) are not referenced by the full-cube D145 shell.
     */
    record S7Texture(String dir, String top, String bottom, String side, boolean facing) {}

    private static S7Texture s7Texture(ResourceLocation id) {
        Integer tail = machineTail(id);
        return tail == null ? null : S7_TEXTURES.get(tail);
    }

    private static final Map<Integer, S7Texture> S7_TEXTURES = Map.ofEntries(
        Map.entry(32075, new S7Texture("tools/mortar", "top", "bottom", "sides", false)),
        Map.entry(32076, new S7Texture("tools/mortar", "top", "bottom", "sides", false)),
        Map.entry(32089, new S7Texture("tools/mortar", "top", "bottom", "sides", false)),
        Map.entry(32094, new S7Texture("tools/mortar", "top", "bottom", "sides", false)),
        Map.entry(32735, new S7Texture("tools/mortar", "top", "bottom", "sides", false)),
        Map.entry(32722, new S7Texture("tools/juicer", "top", "bottom", "sides", false)),
        Map.entry(32706, new S7Texture("tools/mixing_bowl", "top", "bottom", "sides", false)),
        Map.entry(32705, new S7Texture("tools/mixing_bowl", "top", "tablebottom", "tableside", false)),
        Map.entry(32703, new S7Texture("tools/grindstone", "stone", "bottom", "stone", false)),
        Map.entry(32702, new S7Texture("tools/sifting_table", "grid", "legs", "plate", false)),
        Map.entry(32701, new S7Texture("tools/mold_coinage", "top", "bottom", "side", false)),
        Map.entry(5000181, new S7Texture("craftingtables/advanced", "top", "bottom", "side", true)),
        Map.entry(5500182, new S7Texture("craftingtables/charging", "top", "bottom", "side", true))
    );

    /** Legacy tool-machine look: colored base + static overlay on every full-cube face. */
    private static JsonObject s7CubeOverlayJson(S7Texture t) {
        String base = "gt6modern:block/machine/" + t.dir() + "/";
        JsonObject root = new JsonObject();
        // A model with `elements` and no parent inherits no display transforms, so every
        // BlockItem using it - including the catalog `machine/placeable/*` rows - rendered
        // untransformed in inventories, on the ground and in the hand.
        // minecraft:block/block supplies that standard set without contributing an element
        // of its own, so world rendering is unchanged.
        root.addProperty("parent", "minecraft:block/block");
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/" + t.side());
        textures.addProperty("bottom", base + "colored/" + t.bottom());
        textures.addProperty("top", base + "colored/" + t.top());
        textures.addProperty("side", base + "colored/" + t.side());
        textures.addProperty("overlay_bottom", base + "overlay/" + t.bottom());
        textures.addProperty("overlay_top", base + "overlay/" + t.top());
        textures.addProperty("overlay_side", base + "overlay/" + t.side());
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Legacy crafting-table look (MultiTileEntityAdvancedCraftingTable getTexture2
     * sColoreds/sOverlays: bottom, top, front, back, side): facing-dependent base plus
     * the static overlay on every face. No overlay_active set exists in legacy, so the
     * model has no active variant.
     */
    private static JsonObject s7FacingJson(S7Texture t) {
        String base = "gt6modern:block/machine/" + t.dir() + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("front", base + "colored/front");
        textures.addProperty("back", base + "colored/back");
        textures.addProperty("side", base + "colored/side");
        for (String side : List.of("bottom", "top", "front", "back", "side")) {
            textures.addProperty("overlay_" + side, base + "overlay/" + side);
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * H03 S7: the 192 material-derived tool_machine rows (MultiTileEntityMold/Basin/
     * Faucet/Smeltery render their material's blockSolid shape tinted with the material
     * color via OreDictMaterial.getTextureSmooth / BlockTextureDefault.get(OP.blockSolid);
     * MultiTileEntityAnvil uses getTextureSmooth the same way). D081/D136 placeholder
     * policy: the untinted METALLIC blockSolid shape texture stands in until a
     * per-material color batch owns these rows.
     */
    private static boolean isToolMaterialMachine(MachineCatalogEntry entry) {
        return switch (entry.legacyClass()) {
            case "MultiTileEntityMold", "MultiTileEntityBasin", "MultiTileEntityFaucet",
                 "MultiTileEntitySmeltery", "MultiTileEntityAnvil",
                 // H03 S9: book shelves and bottle crates tint their material's plank/casing
                 // texture (PlankData.PLANK_ICONS / OP.casingMachine block texture set).
                 "MultiTileEntityBookShelf", "MultiTileEntityBottleCrate",
                 // H03 S9 batch 5: material-tinted placeables - scaffold rod/plate/hatch
                 // (MultiTileEntityScaffold, BlockIcons.PLATE/HATCH), panels (wood plank
                 // index / colored material panels), sticks, rocks and the sandwich
                 // display block.
                 "MultiTileEntityScaffold", "MultiTileEntityPanelWood", "MultiTileEntityPanelConcrete",
                 "MultiTileEntityPanelCFoam", "MultiTileEntityPanelAsphalt", "MultiTileEntityStick",
                 "MultiTileEntityStickPlaced", "gregtech.tileentity.misc.MultiTileEntityRock",
                 "MultiTileEntityRockPlaced", "MultiTileEntitySandwich" -> true;
            default -> false;
        };
    }

    private static JsonObject materialMachineJson() {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", "gt6modern:block/material/metallic/block_solid");
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_all"));
        root.add("textures", textures);
        return root;
    }

    /**
     * H03 S9: container/placeable storage texture families, anchored at the pinned legacy
     * source. Authority is each class's Textures.BlockIcons.CustomIcon call (the catalog
     * texture field is empty for most rows): lockers 7300183/7500184
     * (MultiTileEntityLocker(Locking)) in machines/lockers/, drawer quad 4000185
     * (MultiTileEntityDrawerQuad) in machines/drawers/, safes 2000179/3000180
     * (MultiTileEntitySafeMechanical / SafeKeyLocked) in machines/safes/, mass storage
     * 6000186/6200187 and barrels 6983-6999/boxes 6993-6996 (MultiTileEntityMassStorage*)
     * in machines/massstorage/, hoppers 8000190/8200191 (MultiTileEntityHopper /
     * QueueHopper) in machines/automation/, ender garbage 32709/32710
     * (MultiTileEntityEnderGarbageBin/Dump) in machines/endergarbage/, storage inserter
     * 32751 (MultiTileEntityStorageInserter) in machines/massstorage/inserter, loot crate
     * 32110 (MultiTileEntityLootCrate, iconsets/CRATE.png), filters 30256-30259
     * (MultiTileEntityFilter(Prefix), NBT_TEXTURE filter_slots/filter_prefix rendered by
     * MultiTileEntityExtender with machines/extenders/&lt;name&gt;/colored/{in,out,side}) and
     * the long item pipeline endpoint 10060 (MultiTileEntityLongDistancePipelineItem,
     * machines/pipelines/item).
     * The metal/wood material chests and standalone 32745 lootchest bypass this path:
     * their 64x64 source sheets use the animated single-chest renderer and closed item models.
     * Intentional differences in this fallback: the safes' colored_open/overlay_open sets
     * are not ported (the lid state is player-driven, D145 has no open channel);
     * bookshelf plank variants and bottle-crate bottle fills render as the D136 material
     * placeholder. MultiTileEntityMassStorageBarrel/Box texture sets are shared by every
     * capacity tier.
     */
    record S9Model(JsonObject json, boolean facing) {}

    static S9Model s9Model(MachineCatalogEntry entry, ResourceLocation id) {
        boolean s9Family = entry.family() == MachineFamily.STORAGE_ITEM
            || entry.family() == MachineFamily.MULTIBLOCK_STORAGE || entry.family() == MachineFamily.MULTIBLOCK_PROCESSOR
            || entry.family() == MachineFamily.MULTIBLOCK_PART || entry.family() == MachineFamily.NUCLEAR_REACTOR
            || entry.family() == MachineFamily.GEAR_BOX || entry.family() == MachineFamily.PLACEABLE
            // Turbine/dynamo/heat-exchanger mains resolve through S9_MULTIBLOCK_MAINS too.
            || entry.family() == MachineFamily.MULTIBLOCK_ENERGY
            // Miniature portals (vanilla frame + pane textures, see s9MiniPortalJson).
            || entry.family() == MachineFamily.PORTAL;
        if (!s9Family) return null;
        if (org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)) {
            return new S9Model(s9FacingJson("safes/mechanical", false, true), true);
        }
        String reactorSet = S9_REACTOR_CORES.get(entry.legacyClass());
        if (reactorSet != null) return new S9Model(s9ReactorCoreJson(reactorSet), true);
        String rodSet = S9_REACTOR_RODS.get(entry.legacyClass());
        if (rodSet != null) return new S9Model(s7CubeOverlayJson(new S7Texture(rodSet, "top", "top", "sides", false)), false);
        // Gear boxes: legacy renders the rotating gear/axle configuration dynamically from
        // the iconsets GEARBOX/GEAR textures (MultiTileEntityGearBox getTexture2); the D145
        // full-cube shell uses the static untinted GEARBOX box texture, gear rotation and
        // axle connection faces are not ported (no rotation channel).
        if (entry.family() == MachineFamily.GEAR_BOX) return new S9Model(s9PlainCubeJson("gearbox/gearbox"), false);
        Integer tail = machineTail(id);
        if (tail == null) return null;
        // Tool crossings: eleven axis-aligned boxes tinted by the material's own colour. The
        // texture comes from the material appearance set, so no per-row asset is needed.
        if (entry.legacyClass().equals("MultiTileEntityCrossing")) {
            // ANY.Quartz row 1868 carries no usable material id (the catalog stores "-", and the
            // parsed entry can carry a blank), so fall back to the neutral set instead of asking
            // the material catalog about a value that is not a namespaced id.
            String rawMaterial = entry.materialId();
            String crossingSet = "none";
            if (rawMaterial != null && rawMaterial.indexOf(':') > 0) {
                crossingSet = CompleteMaterialAppearance.display(
                    org.gt6modern.core.material.MaterialId.parse(rawMaterial)).textureSet()
                    .toLowerCase(java.util.Locale.ROOT);
            }
            return new S9Model(s9CrossingJson(crossingSet), false);
        }
        // Miniature portals: thirteen boxes, the pane plus twelve frame strips, with the vanilla
        // textures the legacy subclasses copy (frame, portal). Row -> {frame, portal}.
        String[] miniPortal = S9_MINI_PORTALS.get(tail);
        if (miniPortal != null) {
            return new S9Model(s9MiniPortalJson(miniPortal[0], miniPortal[1]), false);
        }
        // H03 S9 batch 5: placeable rows (CustomIcon authority per class, see map javadoc).
        S7Texture overlay = S9_PLACEABLE_CUBEOVERLAY.get(tail);
        if (overlay != null) return new S9Model(s7CubeOverlayJson(overlay), false);
        String extenderSet = S9_PLACEABLE_EXTENDERS.get(tail);
        if (extenderSet != null) return new S9Model(s9ExtenderJson(extenderSet), true);
        String placeable = S9_PLACEABLE_TOPSIDES.get(tail);
        if (placeable != null) return new S9Model(s9PlaceableJson(placeable), false);
        String plain = S9_PLACEABLE_PLAIN.get(tail);
        if (plain != null) return new S9Model(s9PlainCubeJson(plain), false);
        if (tail == 32700) return new S9Model(s9CubeBottomTopJson("placeablesets/coin"), false);
        S9Facing facingSet = S9_STORAGE_FACING.get(tail);
        if (facingSet != null) return new S9Model(s9FacingJson(facingSet.dir(), facingSet.bottomTop(),
            tail == 6200187 || (tail >= 6983 && tail <= 6999)), true);
        String main = S9_MULTIBLOCK_MAINS.get(tail);
        if (main != null) return new S9Model(s9MultiBlockMainJson(main, isTintedMain(tail)), true);
        String part = S9_PART_CUBES.get(tail);
        if (part != null) return new S9Model(s7CubeOverlayJson(new S7Texture(part, "top", "bottom", "side", false)), false);
        S9CubeBottomTop bottomTop = S9_CUBE_BOTTOM_TOP.get(tail);
        if (bottomTop != null) return new S9Model(s9CubeBottomTopJson(bottomTop.dir()), false);
        String extender = S9_STORAGE_EXTENDERS.get(tail);
        if (extender != null) {
            // 10060 is the long-item-pipeline endpoint, whose legacy CustomIcon names are
            // front/back/side rather than the extender in/out pair.
            return new S9Model(
                "pipelines/item".equals(extender) ? s9ItemPipelineJson() : s9ExtenderJson(extender),
                true);
        }
        if (entry.id().toString().equals("gt6modern:machine/storage_item/32709")
                && entry.legacyClass().equals("MultiTileEntityEnderGarbageBin")) {
            return new S9Model(enderGarbageBinJson(), false);
        }
        S7Texture cube = S9_STORAGE_CUBES.get(tail);
        if (cube != null) return new S9Model(s7CubeOverlayJson(cube), false);
        String plainStorage = S9_STORAGE_PLAIN.get(tail);
        if (plainStorage != null) return new S9Model(s9PlainCubeJson(plainStorage), false);
        return null;
    }

    /** Nine wooden source render parts; bottles are dynamic geometry in BottleCrateRenderer. */
    static JsonObject bottleCrateModel(String wood) {
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        root.addProperty("ambientocclusion", false);
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", "minecraft:block/" + wood + "_planks");
        textures.addProperty("wood", "minecraft:block/" + wood + "_planks");
        for (String layer : List.of("bottle_cap", "bottle_sides", "bottle_top")) {
            textures.addProperty(layer, "gt6modern:block/machine/bottle_crate/" + layer);
        }
        root.add("textures", textures);
        int[][] boxes = {{1,0,1,15,1,15}, {1,1,5,15,5,6}, {1,1,10,15,5,11},
            {5,1,1,6,4,15}, {10,1,1,11,4,15}, {0,0,0,1,8,16}, {15,0,0,16,8,16},
            {1,5,0,15,7,1}, {1,5,15,15,7,16}};
        JsonArray elements = new JsonArray();
        for (int[] bounds : boxes) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(bounds[axis]); to.add(bounds[axis + 3]); }
            element.add("from", from);
            element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("down", "up", "north", "south", "west", "east")) {
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#wood");
                faces.add(side, face);
            }
            element.add("faces", faces);
            elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /** Source Bin render passes: full-width top slab and inset body, each with two layers. */
    static JsonObject enderGarbageBinJson() {
        String base = "gt6modern:block/machine/endergarbage/bin/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        for (String side : List.of("bottom", "top", "side")) {
            textures.addProperty(side, base + "colored/" + side);
            textures.addProperty("overlay_" + side, base + "overlay/" + side);
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        int[][] bounds = {{0, 12, 0, 16, 16, 16}, {1, 0, 1, 15, 12, 15}};
        for (int part = 0; part < bounds.length; part++) {
            int[] box = bounds[part];
            for (boolean overlay : new boolean[]{false, true}) {
                JsonObject element = new JsonObject();
                JsonArray from = new JsonArray(), to = new JsonArray();
                for (int axis = 0; axis < 3; axis++) {
                    from.add(box[axis]);
                    to.add(box[axis + 3]);
                }
                element.add("from", from);
                element.add("to", to);
                JsonObject faces = new JsonObject();
                for (String side : List.of("down", "up", "north", "south", "west", "east")) {
                    if (part == 1 && side.equals("up")) continue;
                    JsonObject face = new JsonObject();
                    String texture = side.equals("down") ? "bottom" : side.equals("up") ? "top" : "side";
                    face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + texture);
                    if (!overlay) face.addProperty("tintindex", 0);
                    // The cap underside and inset body sides are exposed, not boundary-cullable.
                    if ((part == 0 && !side.equals("down")) || (part == 1 && side.equals("down"))) {
                        face.addProperty("cullface", side);
                    }
                    faces.add(side, face);
                }
                element.add("faces", faces);
                elements.add(element);
            }
        }
        root.add("elements", elements);
        return root;
    }

    /** dir + whether the legacy set carries its own bottom/top names (safes do not). */
    record S9Facing(String dir, boolean bottomTop) {}

    private static final Map<Integer, S9Facing> S9_STORAGE_FACING = Map.ofEntries(
        Map.entry(7300183, new S9Facing("lockers/normal", true)),
        Map.entry(7500184, new S9Facing("lockers/charging", true)),
        Map.entry(2000179, new S9Facing("safes/mechanical", false)),
        Map.entry(3000180, new S9Facing("safes/keylocked", false)),
        Map.entry(6200187, new S9Facing("massstorage/logistics", true)),
        Map.entry(6983, new S9Facing("massstorage/barrel", true)), Map.entry(6984, new S9Facing("massstorage/barrel", true)),
        Map.entry(6985, new S9Facing("massstorage/barrel", true)), Map.entry(6986, new S9Facing("massstorage/barrel", true)),
        Map.entry(6987, new S9Facing("massstorage/barrel", true)), Map.entry(6988, new S9Facing("massstorage/barrel", true)),
        Map.entry(6989, new S9Facing("massstorage/barrel", true)), Map.entry(6990, new S9Facing("massstorage/barrel", true)),
        Map.entry(6991, new S9Facing("massstorage/barrel", true)), Map.entry(6992, new S9Facing("massstorage/barrel", true)),
        Map.entry(6997, new S9Facing("massstorage/barrel", true)), Map.entry(6998, new S9Facing("massstorage/barrel", true)),
        Map.entry(6999, new S9Facing("massstorage/barrel", true)),
        Map.entry(6993, new S9Facing("massstorage/box", true)), Map.entry(6994, new S9Facing("massstorage/box", true)),
        Map.entry(6995, new S9Facing("massstorage/box", true)), Map.entry(6996, new S9Facing("massstorage/box", true))
    );

    private static final Map<Integer, String> S9_STORAGE_EXTENDERS = Map.ofEntries(
        Map.entry(30256, "extenders/filter_slots"), Map.entry(30257, "extenders/filter_slots"),
        Map.entry(30258, "extenders/filter_slots"), Map.entry(30259, "extenders/filter_prefix"),
        Map.entry(10060, "pipelines/item")
    );

    private static final Map<Integer, S7Texture> S9_STORAGE_CUBES = Map.ofEntries(
        Map.entry(8000190, new S7Texture("automation/hopper", "top", "bottom", "side", false)),
        Map.entry(8200191, new S7Texture("automation/queuehopper", "top", "bottom", "side", false)),
        Map.entry(32710, new S7Texture("endergarbage/dump", "top", "bottom", "side", false)),
        Map.entry(32751, new S7Texture("massstorage/inserter", "sides", "sides", "sides", false))
    );

    private static final Map<Integer, String> S9_STORAGE_PLAIN = Map.ofEntries(
        Map.entry(32110, "crates/crate")
    );

    /**
     * H03 S9 batch 5: placeable rows, CustomIcon authority per legacy class:
     * fluid taps (MultiTileEntityFluidTap - dedicated HandCrank/tap block shapes exist,
     * the full-cube shell carries the attachment textures) machines/tools/{tap,funnel,
     * nozzle,capnozzle}, rope machines/tools/rope (single colored texture), crank
     * machines/tools/crank (frontspin animation not ported), bathing pots
     * machines/tools/bathing_pot(_wood) with the table variants using the tableside/
     * tablebottom names (inner insides render pass not ported), plant pot machines/plantpot,
     * dust funnel machines/tools/dust_funnel (hole face not referenced by the cube
     * shell), ingot/plate/plate-gem/scrap displays machines/placeables/* (top/sides),
     * CFoam iconsets CFOAM_HARDENED (fresh/owned variants not ported), coin iconsets
     * COIN_TOP/COIN_SIDE/COIN_BOTTOM (per-material tint not ported), fluid spring
     * iconsets FLUID_SPRING (fluid overlay pass not ported), Greg-O-Lantern iconsets
     * GREG_O_LANTERN (legacy copies vanilla lit_pumpkin onto the non-front faces),
     * certificate certificate/BACK (silver/gold front variants not ported), and the
     * bridges/extenders machines/extenders/{bridge_*,inv,tank,inv_tank,universal}.
     * Deferred on purpose: pipe crossings 1850-1899 (legacy renders the crossing pipes
     * themselves, no own block texture - transport visuals batch) and the advanced
     * button 32711 (dynamic button type/index texture selection).
     */
    private static final Map<Integer, S7Texture> S9_PLACEABLE_CUBEOVERLAY = Map.ofEntries(
        Map.entry(32080, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32728, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32729, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32730, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32731, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32732, new S7Texture("tools/tap", "top", "bottom", "side", false)),
        Map.entry(32081, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32723, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32724, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32725, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32726, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32727, new S7Texture("tools/funnel", "top", "bottom", "side", false)),
        Map.entry(32079, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32746, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32747, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32748, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32749, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32750, new S7Texture("tools/nozzle", "top", "bottom", "side", false)),
        Map.entry(32058, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32059, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32060, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32061, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32062, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32082, new S7Texture("tools/capnozzle", "top", "bottom", "side", false)),
        Map.entry(32111, new S7Texture("tools/crank", "front", "front", "front", false)),
        Map.entry(32065, new S7Texture("plantpot", "top", "bottom", "side", false)),
        Map.entry(32704, new S7Texture("tools/dust_funnel", "top", "bottom", "sides", false)),
        Map.entry(32708, new S7Texture("tools/bathing_pot", "top", "bottom", "sides", false)),
        Map.entry(32707, new S7Texture("tools/bathing_pot", "top", "tablebottom", "tableside", false)),
        Map.entry(32721, new S7Texture("tools/bathing_pot_wood", "top", "bottom", "sides", false)),
        Map.entry(32720, new S7Texture("tools/bathing_pot_wood", "top", "tablebottom", "tableside", false)),
        Map.entry(30500, new S7Texture("extenders/bridge_inv", "side", "side", "side", false)),
        Map.entry(30501, new S7Texture("extenders/bridge_tank", "side", "side", "side", false)),
        Map.entry(30502, new S7Texture("extenders/bridge_inv_tank", "side", "side", "side", false)),
        Map.entry(30755, new S7Texture("extenders/bridge_universal", "side", "side", "side", false)),
        // B10 bumble rows: MultiTileEntityBumbliary / MultiTileEntityBumbliaryAdvanced
        // (machines/tools/bumbliary{,_adv}/colored|overlay/{bottom,top,sides}) and
        // MultiTileEntityBumbleHive (nature/bumblehive/colored|overlay/{bottom,top,side}).
        // All three getTexture2 bodies index FACES_TBS[aSide] and never read the facing,
        // so neither row is a front/back set; the hive's legacy leaf name is singular
        // "side" while both bumbliaries use "sides", and the per-row side name keeps
        // that as-is instead of unifying it.
        Map.entry(32741, new S7Texture("tools/bumbliary", "top", "bottom", "sides", false)),
        Map.entry(32007, new S7Texture("tools/bumbliary_adv", "top", "bottom", "sides", false)),
        Map.entry(32755, new S7Texture("nature/bumblehive", "top", "bottom", "side", false))
    );

    // Path segments in these tables become ResourceLocation paths (see s9PlaceableJson),
    // so they must be lowercase snake_case; see AGENTS.md "Resource paths and form names".
    private static final Map<Integer, String> S9_PLACEABLE_EXTENDERS = Map.ofEntries(
        Map.entry(30000, "extenders/inv"), Map.entry(30001, "extenders/tank"),
        Map.entry(30002, "extenders/inv_tank"), Map.entry(30255, "extenders/universal")
    );

    private static final Map<Integer, String> S9_PLACEABLE_TOPSIDES = Map.ofEntries(
        Map.entry(32084, "placeables/ingot"), Map.entry(32085, "placeables/plate"),
        Map.entry(32086, "placeables/plate_gem"), Map.entry(32103, "placeables/scrap")
    );

    private static final Map<Integer, String> S9_PLACEABLE_PLAIN = Map.ofEntries(
        Map.entry(32011, "tools/rope/colored"), Map.entry(32012, "tools/rope/colored"),
        Map.entry(32013, "tools/rope/colored"), Map.entry(32014, "tools/rope/colored"),
        Map.entry(32108, "tools/rope/colored"), Map.entry(32112, "tools/rope/colored"),
        Map.entry(32765, "placeablesets/cfoam_hardened"),
        Map.entry(32763, "placeablesets/fluid_spring"),
        Map.entry(32758, "placeablesets/greg_o_lantern"),
        Map.entry(32764, "certificate/back"),
        Map.entry(32759, "plants/bush/colored/bush")
    );

    /**
     * H03 S9 batch 2: multiblock main/controller rows (TileEntityBase10MultiBlockBase,
     * NBT_TEXTURE -> machines/multiblockmains/&lt;name&gt;): tank wood 17001, tank metal
     * 17002-17007/17022-17027/17042-17047/17062-17067 (every 3x3x3 and 5x5x5 tier shares
     * the tank_metal set), crucibles 17302-17312, von Neumann-style Graagg aggregator 17996,
     * logistics core 17997, lightning rod 17998, bedrock drill controller 17999.
     * The aneutronic fusion power cells 14600/14601 use the iconset cubes instead.
     *
     * <p>Directory names are snake_case per #403 / the AGENTS.md resource-path rule, so they
     * no longer mirror the legacy {@code NBT_TEXTURE} spelling: {@code largeheatexchanger}
     * lives at {@code large_heat_exchanger}, and so on. The legacy name stays traceable
     * through {@code ASSET_PROVENANCE.md}, which records the legacy path per file. Two sets
     * keep a single-token name because they are single words: {@code crucible} and
     * {@code vondagraagg}.</p>
     */
    private static final Map<Integer, String> S9_MULTIBLOCK_MAINS = buildS9MultiBlockMains();

    /**
     * The multiblock_energy mains registered with distinct materials: the large heat exchanger
     * 17197, steam turbines 17211-17214, large dynamos 17221-17224 and gas turbines 17231-17234,
     * plus the large boiler 17201-17205 which its own branch maps. Their colored layer must carry
     * the per-material tint or every tier renders the same grey.
     */
    static boolean isTintedMain(int tail) {
        return tail == 17197
            || (tail >= 17201 && tail <= 17205)
            || (tail >= 17211 && tail <= 17214)
            || (tail >= 17221 && tail <= 17224)
            || (tail >= 17231 && tail <= 17234);
    }

    private static Map<Integer, String> buildS9MultiBlockMains() {
        Map<Integer, String> map = new java.util.HashMap<>();
        map.put(17001, "tank_wood");
        for (int i = 17002; i <= 17007; i++) map.put(i, "tank_metal");
        for (int i = 17022; i <= 17027; i++) map.put(i, "tank_metal");
        for (int i = 17042; i <= 17047; i++) map.put(i, "tank_metal");
        for (int i = 17062; i <= 17067; i++) map.put(i, "tank_metal");
        for (int i : new int[]{17302, 17303, 17304, 17305, 17306, 17307, 17309, 17312}) map.put(i, "crucible");
        map.put(17996, "vondagraagg");
        map.put(17997, "logistics_core");
        map.put(17998, "lightning_rod");
        map.put(17999, "bedrock_drill");
        // Multiblock energy mains. Directory names are snake_case (#403), not the legacy
        // NBT_TEXTURE spelling. The large boiler 17201-17205 belongs to its own branch and is
        // added there.
        map.put(17197, "large_heat_exchanger");
        // The large boiler 17201-17205 (MultiTileEntityLargeBoiler, legacy NBT_TEXTURE
        // "largeboiler").
        for (int i = 17201; i <= 17205; i++) map.put(i, "large_boiler");
        for (int i = 17211; i <= 17214; i++) map.put(i, "large_turbine");
        for (int i = 17221; i <= 17224; i++) map.put(i, "large_dynamo");
        for (int i = 17231; i <= 17234; i++) map.put(i, "gas_turbine");
        return Map.copyOf(map);
    }

    /** dir for the iconset cube-bottom-top rows (aneutronic fusion power cells 14600/14601). */
    record S9CubeBottomTop(String dir) {}

    private static final Map<Integer, S9CubeBottomTop> S9_CUBE_BOTTOM_TOP = Map.ofEntries(
        Map.entry(14600, new S9CubeBottomTop("aneutronicfusion")),
        Map.entry(14601, new S9CubeBottomTop("aneutronicfusion"))
    );

    /**
     * H03 S9 batch 3: multiblock parts (MultiTileEntityMultiBlockPart, NBT_TEXTURE ->
     * machines/multiblockparts/&lt;name&gt;/&lt;design&gt;; every GT6 registration defaults
     * mDesign to 0, so all rows use design 0 of their set) and nuclear reactor textures
     * keyed by legacy class because the reactor core rows carry combined id tails
     * (9300-734/9300-736) that are not numeric: MultiTileEntityReactorCore1x1 /
     * ReactorCore2x2 use machines/generators/reactor_core_{1x1,2x2} and every
     * MultiTileEntityReactorRod* subclass shares machines/generators/reactor_rods
     * (per-material tint is not ported - D145 has no tint channel).
     */
    private static final Map<Integer, String> S9_PART_CUBES = buildS9Parts();

    private static Map<Integer, String> buildS9Parts() {
        Map<Integer, String> map = new java.util.HashMap<>();
        map.put(18000, "multiblockparts/fire_bricks/0");
        map.put(18001, "multiblockparts/wood_wall/0");
        for (int i = 18002; i <= 18012; i++) map.put(i, "multiblockparts/metal_wall/0");
        for (int i = 18022; i <= 18032; i++) map.put(i, "multiblockparts/metal_wall_dense/0");
        for (int i = 18040; i <= 18045; i++) map.put(i, "multiblockparts/coil/0");
        map.put(18100, "multiblockparts/centrifuge_parts/0");
        map.put(18101, "multiblockparts/heat_acceptor/0");
        map.put(18102, "multiblockparts/distillation_tower_parts/0");
        map.put(18103, "multiblockparts/bedrock_drill/0");
        map.put(18104, "multiblockparts/lightning_rod/0");
        map.put(18105, "multiblockparts/electrolyzer_parts/0");
        map.put(18106, "multiblockparts/sluice_parts/0");
        map.put(18107, "multiblockparts/crusher_wheels/0");
        map.put(18108, "multiblockparts/shredder_blades/0");
        map.put(18200, "multiblockparts/processor_versatile/0");
        map.put(18201, "multiblockparts/processor_logic/0");
        map.put(18202, "multiblockparts/processor_control/0");
        map.put(18203, "multiblockparts/processor_storage/0");
        map.put(18204, "multiblockparts/processor_conversion/0");
        map.put(18299, "multiblockparts/ventilation_unit/0");
        return Map.copyOf(map);
    }

    private static final Map<String, String> S9_REACTOR_CORES = Map.ofEntries(
        Map.entry("MultiTileEntityReactorCore1x1", "generators/reactor_core_1x1"),
        Map.entry("MultiTileEntityReactorCore2x2", "generators/reactor_core_2x2")
    );

    private static final Map<String, String> S9_REACTOR_RODS = Map.ofEntries(
        Map.entry("MultiTileEntityReactorRodBase", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodNuclear", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodDepleted", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodBreeder", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodProduct", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodAbsorber", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodReflector", "generators/reactor_rods"),
        Map.entry("MultiTileEntityReactorRodModerator", "generators/reactor_rods")
    );

    /**
     * Legacy multiblock-main look (TileEntityBase10MultiBlockBase getTexture2 FACES_TBS):
     * colored bottom/top/side base plus overlay, with the dedicated colored_front/overlay_front
     * set on the facing side. No active variants (structure state has no D145 channel).
     */
    private static JsonObject s9MultiBlockMainJson(String dir) { return s9MultiBlockMainJson(dir, false); }

    /**
     * The multiblock_energy mains are registered with distinct materials, so their colored layer
     * carries the per-material tint while the overlay stays untinted.
     */
    private static JsonObject s9MultiBlockMainJson(String dir, boolean tintBase) {
        String base = "gt6modern:block/machine/multiblockmains/" + dir + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("front", base + "colored_front/side");
        textures.addProperty("back", base + "colored/side");
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("overlay_bottom", base + "overlay/bottom");
        textures.addProperty("overlay_top", base + "overlay/top");
        textures.addProperty("overlay_side", base + "overlay/side");
        textures.addProperty("overlay_front", base + "overlay_front/side");
        textures.addProperty("overlay_back", base + "overlay/side");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                if (tintBase && !overlay) face.addProperty("tintindex", 0);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Legacy crossing look (MultiTileEntityCrossing, the 39 tool crossing rows). The block is a
     * flat cross-shaped table: eleven axis-aligned boxes that together form a low cross with a
     * raised centre, drawn with the material's own solid block texture tinted by its colour.
     *
     * <p>Boxes transcribed from the pinned setBlockBounds2 (PX_P[n] = n, PX_N[n] = 16 - n), the
     * default case being the centre plate:
     * 0 the centre plate, 1-2 the two long arms, 3-10 the eight short arm segments.
     */
    /**
     * Legacy miniature portal look ({@code MultiTileEntityMiniPortal.sBlockBounds}, L282-297, and
     * {@code sRenderedSides}, L299-314): thirteen render passes. Pass 0 is the inner pane box drawn
     * with the pane texture; passes 1-12 are the twelve frame strips drawn with the frame texture.
     *
     * <p>The bounds are the pinned source's pixel cuboids, converted 1:1 from the
     * {@code PX_P[n] = n/16} / {@code PX_N[n] = 1 - n/16} pairs. Every box therefore has a
     * positive extent on all three axes - the source has no zero-thickness plane, and no row may
     * reintroduce one (the previous hand-written array had four {@code z: 0->0} planes plus a
     * full-width slab, which sheared the whole model).
     *
     * <p>{@code sRenderedSides} decides which of the six faces each pass draws (index order is the
     * source's {@code SIDE_Y_NEG, SIDE_Y_POS, SIDE_Z_NEG, SIDE_Z_POS, SIDE_X_NEG, SIDE_X_POS},
     * i.e. down, up, north, south, west, east). Honouring it keeps the overlapping strips from
     * z-fighting on their shared interior faces.
     *
     * <p>Render type: the pane copies {@code Blocks.portal}, whose texture is animated and
     * semi-transparent, so the model must render in the translucent pass - {@code cutout_mipped}
     * alpha-tests the pane texture and would draw it as opaque speckle. The frame strips carry
     * opaque textures; drawing them in the translucent pass is the repository's existing
     * treatment for mixed opaque/transparent element models (see {@code StarterBlockStateProvider}
     * glass variants and {@code LegacyColoredMaterialAssetProvider}) and is what a single-element-
     * list block model can express. Splitting into two layered models would move the rows into the
     * {@code multipart-connection} family and lose the per-family representative this batch adds,
     * so it is recorded as a rejected alternative in D181 instead.
     */
    private static JsonObject s9MiniPortalJson(String frame, String portal) {
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:translucent");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", frame);
        textures.addProperty("frame", frame);
        textures.addProperty("portal", portal);
        root.add("textures", textures);

        JsonArray elements = new JsonArray();
        for (int pass = 0; pass < MINI_PORTAL_BOUNDS.length; pass++) {
            int[] bounds = MINI_PORTAL_BOUNDS[pass];
            JsonObject element = new JsonObject();
            element.add("from", vec(bounds[0], bounds[1], bounds[2]));
            element.add("to", vec(bounds[3], bounds[4], bounds[5]));
            JsonObject faces = new JsonObject();
            for (int side = 0; side < MINI_PORTAL_FACE_NAMES.size(); side++) {
                if (!MINI_PORTAL_RENDERED_SIDES[pass][side]) continue;
                JsonObject face = new JsonObject();
                face.addProperty("texture", pass == 0 ? "#portal" : "#frame");
                faces.add(MINI_PORTAL_FACE_NAMES.get(side), face);
            }
            element.add("faces", faces);
            elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /** Source face-index order: SIDE_Y_NEG, SIDE_Y_POS, SIDE_Z_NEG, SIDE_Z_POS, SIDE_X_NEG, SIDE_X_POS. */
    private static final List<String> MINI_PORTAL_FACE_NAMES =
        List.of("down", "up", "north", "south", "west", "east");

    /**
     * {@code MultiTileEntityMiniPortal.sBlockBounds} L283-296 in pixels, in pass order. Row 0 is
     * the pane, rows 1-12 the frame strips. Derived verbatim from the source's
     * {@code PX_P}/{@code PX_N} lookups - do not hand-edit without re-reading the pinned lines.
     */
    private static final int[][] MINI_PORTAL_BOUNDS = {
        // pass 0: pane, PX_P[1] .. PX_N[1] on every axis.
        {1, 1, 1, 15, 15, 15},
        // pass 1: bottom front rail, y 0..2 z 0..2.
        {0, 0, 0, 16, 2, 2},
        // pass 2: bottom west rail, x 0..2 y 2..14 z 0..2.
        {0, 2, 0, 2, 14, 2},
        // pass 3: west bottom rail, x 0..2 y 0..2 z 0..16.
        {0, 0, 0, 2, 2, 16},
        // pass 4: east bottom rail, x 14..16 y 0..2 z 0..16.
        {14, 0, 0, 16, 2, 16},
        // pass 5: bottom east rail, x 14..16 y 2..14 z 0..2.
        {14, 2, 0, 16, 14, 2},
        // pass 6: top west rail, x 0..2 y 14..16 z 0..16.
        {0, 14, 0, 2, 16, 16},
        // pass 7: top front rail, y 14..16 z 0..2.
        {0, 14, 0, 16, 16, 2},
        // pass 8: bottom west back rail, x 0..2 y 2..14 z 14..16.
        {0, 2, 14, 2, 14, 16},
        // pass 9: bottom back rail, y 0..2 z 14..16.
        {0, 0, 14, 16, 2, 16},
        // pass 10: top back rail, y 14..16 z 14..16.
        {0, 14, 14, 16, 16, 16},
        // pass 11: middle east back rail, x 14..16 y 2..14 z 14..16.
        {14, 2, 14, 16, 14, 16},
        // pass 12: top east rail, x 14..16 y 14..16 z 0..16.
        {14, 14, 0, 16, 16, 16},
    };

    /**
     * {@code MultiTileEntityMiniPortal.sRenderedSides} L299-314 in pass order and the source's
     * side order (down, up, north, south, west, east).
     */
    private static final boolean[][] MINI_PORTAL_RENDERED_SIDES = {
        {true, true, true, true, true, true},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
        {true, true, false, false, true, true},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, true, true, false, false},
        {true, true, true, true, false, false},
        {false, false, true, true, true, true},
        {true, true, false, false, true, true},
    };

    private static JsonArray vec(int x, int y, int z) {
        JsonArray array = new JsonArray();
        array.add(x); array.add(y); array.add(z);
        return array;
    }
    private static JsonObject s9CrossingJson(String set) {
        String base = MaterialFamilyTextures.blockLocation(set, "blocksolid");
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base);
        textures.addProperty("base", base);
        textures.addProperty("overlay",
            MaterialFamilyTextures.blockLocation(set, "blocksolid_overlay"));
        root.add("textures", textures);

        int[][] boxes = {
            {6, 1, 0, 10, 2, 16},     // 0 centre plate (default case)
            {0, 1, 6, 6, 2, 10},      // 1 long arm, negative X
            {10, 1, 6, 16, 2, 10},    // 2 long arm, positive X
            {5, 2, 0, 6, 6, 5},       // 3
            {5, 2, 11, 6, 6, 16},     // 4
            {0, 2, 5, 6, 6, 6},       // 5
            {10, 2, 5, 16, 6, 6},     // 6
            {10, 2, 0, 11, 6, 5},     // 7
            {10, 2, 11, 11, 6, 16},   // 8
            {0, 2, 10, 6, 6, 11},     // 9
            {10, 2, 10, 16, 6, 11},   // 10
        };
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            for (int[] b : boxes) {
                JsonObject element = new JsonObject();
                element.add("from", vec(b[0], b[1], b[2]));
                element.add("to", vec(b[3], b[4], b[5]));
                JsonObject faces = new JsonObject();
                for (String dir : List.of("north", "south", "west", "east", "up", "down")) {
                    JsonObject face = new JsonObject();
                    face.addProperty("texture", overlay ? "#overlay" : "#base");
                    if (!overlay) face.addProperty("tintindex", 0);
                    faces.add(dir, face);
                }
                element.add("faces", faces);
                elements.add(element);
            }
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Miniature portal rows -> {frame texture, pane texture}. Every row was read from its own
     * subclass's {@code getFrameTexture}/{@code getPortalTexture} declaration, following the
     * third argument of the {@code ST.block(mod, name, <replacement>)} fallback that the
     * mod-compat rows use (all those mods are absent here, so the replacement block is what
     * actually renders). The side argument matters too: a {@code SIDE_TOP} copy selects the
     * block's top texture, which is why the End frame is {@code end_portal_frame_top} and not
     * the side. The pane is the vanilla nether portal animation on every row.
     *
     * <p>Three rows are easy to get wrong and are called out in issue #455:
     * <ul>
     *   <li>Erebus (32002, {@code MultiTileEntityMiniPortalErebus} L130-132): the pane
     *       falls back to {@code Blocks.portal} but the frame falls back to
     *       {@code Blocks.stone}, not to the portal.
     *   <li>Aroma (32096, {@code MultiTileEntityMiniPortalAroma} L129-131): the frame falls
     *       back to {@code Blocks.stonebrick}.
     *   <li>Atum (32005, {@code MultiTileEntityMiniPortalAtum} L131-133): the frame falls
     *       back to {@code BlocksGT.Limestone}, a GT block - hence a {@code gt6modern:}
     *       stone-host texture rather than a vanilla one.
     * </ul>
     *
     * <p>The per-row colour multiplier the source passes to {@code BlockTextureCopied}
     * (End {@code DYE_Black}, Enviromine {@code 0x00ff0000}, Twilight {@code DYE_Green} on the
     * grass top, Alfheim's dimension-dependent pane pair) is not applied: D145 records that the
     * modern machine shell has no tint channel, and Alfheim's value is runtime-dimension
     * dependent, so it has no static representation.
     */
    private static final Map<Integer, String[]> S9_MINI_PORTALS = Map.ofEntries(
        // Nether 32766, MultiTileEntityMiniPortalNether L133: pane Blocks.portal, frame Blocks.obsidian.
        Map.entry(32766, new String[]{"minecraft:block/obsidian", "minecraft:block/nether_portal"}),
        // End 32000, MultiTileEntityMiniPortalEnd L128: frame Blocks.end_portal_frame SIDE_TOP.
        Map.entry(32000, new String[]{"minecraft:block/end_portal_frame_top", "minecraft:block/nether_portal"}),
        // Twilight 32001, MultiTileEntityMiniPortalTwilight L131: frame Blocks.grass SIDE_TOP.
        Map.entry(32001, new String[]{"minecraft:block/grass_block_top", "minecraft:block/nether_portal"}),
        // Erebus 32002, MultiTileEntityMiniPortalErebus L130: frame fallback Blocks.stone.
        Map.entry(32002, new String[]{"minecraft:block/stone", "minecraft:block/nether_portal"}),
        // Atum 32005, MultiTileEntityMiniPortalAtum L131: frame fallback BlocksGT.Limestone SIDE_ANY meta 0.
        Map.entry(32005, new String[]{
            "gt6modern:block/legacy/stone_hosts/gt.stone.limestone/stone", "minecraft:block/nether_portal"}),
        // Betweenlands 32006, MultiTileEntityMiniPortalBetweenlands L130: frame fallback Blocks.stone.
        Map.entry(32006, new String[]{"minecraft:block/stone", "minecraft:block/nether_portal"}),
        // Aether 32015, MultiTileEntityMiniPortalAether L132: frame Blocks.glowstone.
        Map.entry(32015, new String[]{"minecraft:block/glowstone", "minecraft:block/nether_portal"}),
        // Enviromine 32051, MultiTileEntityMiniPortalEnviromine L129: frame Blocks.bedrock.
        Map.entry(32051, new String[]{"minecraft:block/bedrock", "minecraft:block/nether_portal"}),
        // Aroma 32096, MultiTileEntityMiniPortalAroma L129: frame fallback Blocks.stonebrick.
        Map.entry(32096, new String[]{"minecraft:block/stone_bricks", "minecraft:block/nether_portal"}),
        // CW2 Caveworld/Cavern/AquaCavern/Caveland/Cavenia 32097-32101: frame Blocks.mossy_cobblestone.
        Map.entry(32097, new String[]{"minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
        Map.entry(32098, new String[]{"minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
        Map.entry(32099, new String[]{"minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
        Map.entry(32100, new String[]{"minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
        Map.entry(32101, new String[]{"minecraft:block/mossy_cobblestone", "minecraft:block/nether_portal"}),
        // Alfheim 32052, MultiTileEntityMiniPortalAlfheim L131: frame fallback Blocks.planks meta 0.
        Map.entry(32052, new String[]{"minecraft:block/oak_planks", "minecraft:block/nether_portal"}),
        // Tropics 32053, MultiTileEntityMiniPortalTropics L128: frame fallback Blocks.planks SIDE_FRONT meta 0.
        Map.entry(32053, new String[]{"minecraft:block/oak_planks", "minecraft:block/nether_portal"}),
        // CandyCraft 32054, MultiTileEntityMiniPortalCandyCraft L129: frame fallback Blocks.quartz_block SIDE_FRONT.
        Map.entry(32054, new String[]{"minecraft:block/quartz_block_side", "minecraft:block/nether_portal"}),
        // DeepDark 32003, MultiTileEntityMiniPortalDeepDark L130: frame fallback Blocks.bedrock.
        Map.entry(32003, new String[]{"minecraft:block/bedrock", "minecraft:block/nether_portal"}),
        // EndOfTime 32004, MultiTileEntityMiniPortalEndOfTime L130: frame fallback Blocks.stonebrick meta 2.
        Map.entry(32004, new String[]{"minecraft:block/cracked_stone_bricks", "minecraft:block/nether_portal"})
    );
    /** Legacy iconset cube look (MultiTileEntityAneutronicFusion getTexture2 SIDES_VERTICAL). */
    private static JsonObject s9CubeBottomTopJson(String dir) {
        String base = "gt6modern:block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_bottom_top"));
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "sides");
        textures.addProperty("bottom", base + "bottom");
        textures.addProperty("top", base + "top");
        textures.addProperty("side", base + "sides");
        root.add("textures", textures);
        return root;
    }

    /** Legacy placeable-item display look (MultiTileEntityPlaceable): top texture + sides on the rest. */
    private static JsonObject s9PlaceableJson(String dir) {
        String base = "gt6modern:block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_bottom_top"));
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "sides");
        textures.addProperty("bottom", base + "sides");
        textures.addProperty("top", base + "top");
        textures.addProperty("side", base + "sides");
        root.add("textures", textures);
        return root;
    }

    /**
     * Legacy reactor-core look (MultiTileEntityReactorCore1x1/2x2 getTexture2 mTextures[4]/[5]
     * on the two along-axis ends, side1/side2 on the remaining faces): face1/face2 on the
     * axis ends and side1/side2 on the sides, plus the matching overlay layers. The legacy
     * covered-side/along-axis multi-render passes collapse into the full-cube shell.
     */
    private static JsonObject s9ReactorCoreJson(String set) {
        String base = "gt6modern:block/machine/" + set + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side1");
        // MultiTileEntityReactorCore1x1/2x2 name the two along-axis ends and the four
        // sides face1/face2 and side1/side2 in BOTH the colored and the overlay icon
        // arrays (sColoreds/sOverlays, same order), so the overlay layer must reuse the
        // same legacy file names as the base layer. The previous front/back/left/right
        // overlay names exist on neither the colored nor the overlay disk set and left
        // four overlay texture ids unresolved per core.
        java.util.LinkedHashMap<String, String> faceTexture = new java.util.LinkedHashMap<>();
        faceTexture.put("bottom", "bottom");
        faceTexture.put("top", "top");
        faceTexture.put("front", "face1");
        faceTexture.put("back", "face2");
        faceTexture.put("left", "side1");
        faceTexture.put("right", "side2");
        for (var face : faceTexture.entrySet()) {
            textures.addProperty(face.getKey(), base + "colored/" + face.getValue());
            textures.addProperty("overlay_" + face.getKey(), base + "overlay/" + face.getValue());
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom"
                    : side.equals("east") ? "left" : "right";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /** Legacy facing container look: colored front/back/side (+ own bottom/top when present) plus overlay. */
    private static JsonObject s9FacingJson(String dir, boolean bottomTop, boolean tintBase) {
        String base = "gt6modern:block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        textures.addProperty("bottom", base + (bottomTop ? "colored/bottom" : "colored/side"));
        textures.addProperty("top", base + (bottomTop ? "colored/top" : "colored/side"));
        textures.addProperty("front", base + "colored/front");
        textures.addProperty("back", base + "colored/back");
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("overlay_bottom", base + (bottomTop ? "overlay/bottom" : "overlay/side"));
        textures.addProperty("overlay_top", base + (bottomTop ? "overlay/top" : "overlay/side"));
        textures.addProperty("overlay_front", base + "overlay/front");
        textures.addProperty("overlay_back", base + "overlay/back");
        textures.addProperty("overlay_side", base + "overlay/side");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                if (tintBase && !overlay) face.addProperty("tintindex", 0);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Legacy long-item-pipeline endpoint (MultiTileEntityLongDistancePipelineItem,
     * machines/pipelines/item): colored front/back/side plus overlay front/back/side. Unlike
     * MultiTileEntityExtender it does not name its ends in/out, so it must not reuse the
     * extender face names - that left colored/in, colored/out, overlay/in and overlay/out
     * unresolved for id 10060.
     */
    private static JsonObject s9ItemPipelineJson() {
        JsonObject model = s9EndFaceCubeJson("pipelines/item", "front", "back");
        // Only the source Platinum base is colored; the six overlay faces remain white.
        model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces")
            .entrySet().forEach(face -> face.getValue().getAsJsonObject().addProperty("tintindex", 0));
        return model;
    }

    /** Legacy extender look (MultiTileEntityExtender): in/out on the two ends, side elsewhere. */
    private static JsonObject s9ExtenderJson(String dir) {
        return s9EndFaceCubeJson(dir, "in", "out");
    }

    /**
     * Cube shell for the legacy extender-family shapes: colored and overlay layers, with the
     * north/south ends drawn from {@code frontFace}/{@code backFace} and every other face from
     * the shared side texture.
     */
    private static JsonObject s9EndFaceCubeJson(String dir, String frontFace, String backFace) {
        String base = "gt6modern:block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        textures.addProperty("bottom", base + "colored/side");
        textures.addProperty("top", base + "colored/side");
        textures.addProperty("front", base + "colored/" + frontFace);
        textures.addProperty("back", base + "colored/" + backFace);
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("overlay_bottom", base + "overlay/side");
        textures.addProperty("overlay_top", base + "overlay/side");
        textures.addProperty("overlay_front", base + "overlay/" + frontFace);
        textures.addProperty("overlay_back", base + "overlay/" + backFace);
        textures.addProperty("overlay_side", base + "overlay/side");
        root.add("textures", textures);
        return extendCubeShell(root);
    }

    /** The two-element full-cube shell (base + overlay) shared by the S9 extender shapes. */
    private static JsonObject extendCubeShell(JsonObject root) {
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /** Legacy plain single-texture look (iconset cubes such as the loot crate). */
    private static JsonObject s9PlainCubeJson(String dir) {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", "gt6modern:block/machine/" + dir);
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_all"));
        root.add("textures", textures);
        return root;
    }

    /**
     * H03 S5: fluid/steam tank texture families, anchored at the pinned legacy source.
     * Authority is each class's Textures.BlockIcons.CustomIcon call (the catalog texture
     * field is empty for every tank row): MultiTileEntityBoilerTank 1200-1212 and
     * 1250-1262 (machines/tanks/boiler_steam), MultiTileEntityBarrelWood 14 rows
     * (machines/tanks/barrel), MultiTileEntityBarrelMetal 20 rows (machines/tanks/drum),
     * MultiTileEntityBarrelPlastic 32715 (machines/tanks/plasticcan),
     * MultiTileEntityBarrelLogistics 32072 (machines/tanks/logistics),
     * MultiTileEntityThermos 32737 (machines/tanks/thermos), MultiTileEntityCup 32739
     * (machines/tanks/cup), MultiTileEntityJug 32740 (machines/tanks/jug) and
     * MultiTileEntityBarometerGasCylinder 32055-32057/32078
     * (machines/tanks/barometer_gas_cylinder). MultiTileEntityCell rows 32600-32639 keep
     * the existing cell model; the MeasuringPot rows 32738/32077/32743/32744 get their
     * dedicated pot geometry with real tank textures (measuringPotJson below).
     */
    record S5Texture(String dir, String side) {}

    private static boolean isS5Fluid(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.BOILER_TANK || entry.family() == MachineFamily.FLUID_TANK;
    }

    private static S5Texture s5Texture(ResourceLocation id) {
        Integer tail = machineTail(id);
        return tail == null ? null : S5_TEXTURES.get(tail);
    }

    private static final S5Texture TANK_BOILER = new S5Texture("tanks/boiler_steam", "side");
    private static final S5Texture TANK_BARREL = new S5Texture("tanks/barrel", "side");
    private static final S5Texture TANK_DRUM = new S5Texture("tanks/drum", "side");
    private static final S5Texture TANK_BAROMETER = new S5Texture("tanks/barometer_gas_cylinder", "sides");

    private static final Map<Integer, S5Texture> S5_TEXTURES = Map.ofEntries(
        Map.entry(1200, TANK_BOILER), Map.entry(1201, TANK_BOILER), Map.entry(1202, TANK_BOILER),
        Map.entry(1203, TANK_BOILER), Map.entry(1204, TANK_BOILER), Map.entry(1205, TANK_BOILER),
        Map.entry(1206, TANK_BOILER), Map.entry(1207, TANK_BOILER), Map.entry(1208, TANK_BOILER),
        Map.entry(1209, TANK_BOILER), Map.entry(1210, TANK_BOILER), Map.entry(1211, TANK_BOILER),
        Map.entry(1212, TANK_BOILER), Map.entry(1250, TANK_BOILER), Map.entry(1251, TANK_BOILER),
        Map.entry(1252, TANK_BOILER), Map.entry(1253, TANK_BOILER), Map.entry(1254, TANK_BOILER),
        Map.entry(1255, TANK_BOILER), Map.entry(1256, TANK_BOILER), Map.entry(1257, TANK_BOILER),
        Map.entry(1258, TANK_BOILER), Map.entry(1259, TANK_BOILER), Map.entry(1260, TANK_BOILER),
        Map.entry(1261, TANK_BOILER), Map.entry(1262, TANK_BOILER),
        Map.entry(32733, TANK_BARREL), Map.entry(32752, TANK_BARREL), Map.entry(32753, TANK_BARREL),
        Map.entry(32754, TANK_BARREL), Map.entry(32714, TANK_BARREL), Map.entry(32109, TANK_BARREL),
        Map.entry(32019, TANK_BARREL), Map.entry(32008, TANK_BARREL), Map.entry(32010, TANK_BARREL),
        Map.entry(32009, TANK_BARREL), Map.entry(32016, TANK_BARREL), Map.entry(32734, TANK_BARREL),
        Map.entry(32017, TANK_BARREL), Map.entry(32018, TANK_BARREL),
        Map.entry(32715, new S5Texture("tanks/plasticcan", "side")),
        Map.entry(32072, new S5Texture("tanks/logistics", "side")),
        Map.entry(32102, TANK_DRUM), Map.entry(32064, TANK_DRUM), Map.entry(32716, TANK_DRUM),
        Map.entry(32070, TANK_DRUM), Map.entry(32020, TANK_DRUM), Map.entry(32093, TANK_DRUM),
        Map.entry(32022, TANK_DRUM), Map.entry(32023, TANK_DRUM), Map.entry(32090, TANK_DRUM),
        Map.entry(32742, TANK_DRUM), Map.entry(32087, TANK_DRUM), Map.entry(32717, TANK_DRUM),
        Map.entry(32718, TANK_DRUM), Map.entry(32083, TANK_DRUM), Map.entry(32063, TANK_DRUM),
        Map.entry(32024, TANK_DRUM), Map.entry(32719, TANK_DRUM), Map.entry(32021, TANK_DRUM),
        Map.entry(32066, TANK_DRUM), Map.entry(32067, TANK_DRUM),
        Map.entry(32737, new S5Texture("tanks/thermos", "side")),
        Map.entry(32739, new S5Texture("tanks/cup", "sides")),
        Map.entry(32740, new S5Texture("tanks/jug", "sides")),
        Map.entry(32055, TANK_BAROMETER), Map.entry(32056, TANK_BAROMETER),
        Map.entry(32057, TANK_BAROMETER), Map.entry(32078, TANK_BAROMETER)
    );

    /**
     * Legacy tank look (MultiTileEntityBoilerTank / Barrel* / Thermos getTexture2
     * FACES_TBS): bottom/top/side colored base plus the static overlay on every
     * full-cube face. Non-facing; the live fluid fill inside legacy tanks is not ported.
     */
    private static JsonObject s5TankJson(S5Texture t) {
        String base = "gt6modern:block/machine/" + t.dir() + "/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/" + t.side());
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("side", base + "colored/" + t.side());
        textures.addProperty("overlay_bottom", base + "overlay/bottom");
        textures.addProperty("overlay_top", base + "overlay/top");
        textures.addProperty("overlay_side", base + "overlay/" + t.side());
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * H03 S6: power/generation texture families, anchored at the pinned legacy source.
     * Authority is each class's Textures.BlockIcons.CustomIcon call:
     * MultiTileEntityGeneratorBrick 1199 (machines/generators/burning_brick),
     * MultiTileEntityGeneratorMetal 1100-1112/1150-1162 (burning_solid),
     * MultiTileEntityGeneratorLiquid 1402-1412/1452-1462 (burning_liquid),
     * MultiTileEntityGeneratorGas 1602-1612/1652-1662 (burning_gas),
     * MultiTileEntityGeneratorFluidBed 9000-9012/9050-9062 (burning_fluidbed),
     * MultiTileEntityGeneratorHotFluid 9103/9107-9109/9153/9157-9159 (hot_fluid) - all
     * facing six-face sets with overlay and animated overlay_active layers;
     * MultiTileEntityEngineSteam 1300-1313/1350-1363 (machines/engines/kinetic_steam);
     * MultiTileEntitySolarPanelElectric 10050/10051 (both registered with the
     * solarpanel_electric_8eu texture id, machines/solarpanels/) and
     * MultiTileEntityMagicFieldAbsorber 10180 (machines/magicenergyabsorber) - five-name
     * sets side_facing/side/bottom_facing/bottom/top with overlay/overlay_active.
     */
    private static boolean isS6Power(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.STEAM_ENGINE || entry.family() == MachineFamily.BURNING_BOX_GENERATOR;
    }

    /**
     * Generator burning_* / hot_fluid families. MultiTileEntityGeneratorMetal's
     * sColoreds/sOverlays/sOverlaysActive name all six faces (bottom, top, left, front,
     * right, back) and the legacy dirs carry all six files, so unlike the other S4
     * families these use a full six-face shell rather than the front/back/side shape.
     */
    private static final Map<String, String> S6_GENERATOR_FAMILIES = Map.ofEntries(
        Map.entry("burning_brick", "generators/burning_brick"),
        Map.entry("burning_solid", "generators/burning_solid"),
        Map.entry("burning_liquid", "generators/burning_liquid"),
        Map.entry("burning_gas", "generators/burning_gas"),
        Map.entry("burning_fluidbed", "generators/burning_fluidbed"),
        Map.entry("hot_fluid", "generators/hot_fluid")
    );

    private static final Map<Integer, String> S6_GENERATOR_TEXTURES = buildS6Generators();

    private static Map<Integer, String> buildS6Generators() {
        Map<Integer, String> map = new java.util.HashMap<>();
        map.put(1199, "burning_brick");
        for (int i = 1100; i <= 1112; i++) map.put(i, "burning_solid");
        for (int i = 1150; i <= 1162; i++) map.put(i, "burning_solid");
        for (int i = 1402; i <= 1412; i++) map.put(i, "burning_liquid");
        for (int i = 1452; i <= 1462; i++) map.put(i, "burning_liquid");
        for (int i = 1602; i <= 1612; i++) map.put(i, "burning_gas");
        for (int i = 1652; i <= 1662; i++) map.put(i, "burning_gas");
        for (int i = 9000; i <= 9012; i++) map.put(i, "burning_fluidbed");
        for (int i = 9050; i <= 9062; i++) map.put(i, "burning_fluidbed");
        for (int i : new int[]{9103, 9107, 9108, 9109, 9153, 9157, 9158, 9159}) map.put(i, "hot_fluid");
        return Map.copyOf(map);
    }

    /**
     * The generator texture directory for a burning_* / hot_fluid tail, or null for any
     * other id. The null check on the family name is required: S6_GENERATOR_FAMILIES is an
     * immutable map, whose get(null) throws rather than returning null, so every other
     * S6 power id (the steam engines) depends on it.
     */
    static String s6GeneratorDir(ResourceLocation id) {
        Integer tail = machineTail(id);
        if (tail == null) return null;
        String family = S6_GENERATOR_TEXTURES.get(tail);
        return family == null ? null : S6_GENERATOR_FAMILIES.get(family);
    }

    private static JsonObject s6GeneratorJson(String dir, boolean active) {
        return sixFaceMachineJson(dir, active);
    }

    /**
     * Six-face machine shell for the legacy generator families whose icon sets name every
     * face, so the side pair is left/right rather than a single shared side.
     *
     * <p>Up and down are stable: the blockstate only carries the four horizontal facings,
     * so the model is never rotated onto a vertical axis, and legacy's CS.FACING_ROTATIONS
     * maps bottom/top to index 0/1 for every horizontal facing. Left is the east face and
     * right the west face, matching {@link #basicMachineJson}.
     */
    static JsonObject sixFaceMachineJson(String dir, boolean active) {
        String base = "gt6modern:block/machine/" + dir + "/";
        String overSet = active ? "overlay_active" : "overlay";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/front");
        for (String face : List.of("bottom", "top", "front", "back", "left", "right")) {
            textures.addProperty(face, base + "colored/" + face);
            textures.addProperty("overlay_" + face, base + overSet + "/" + face);
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String face : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = face.equals("north") ? "front" : face.equals("south") ? "back"
                    : face.equals("up") ? "top" : face.equals("down") ? "bottom"
                    : face.equals("east") ? "left" : "right";
                JsonObject faceObject = new JsonObject();
                faceObject.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                faceObject.addProperty("cullface", face);
                faces.add(face, faceObject);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    record S6Solar(String dir) {}

    private static S6Solar s6Solar(ResourceLocation id) {
        Integer tail = machineTail(id);
        if (tail == null) return null;
        return switch (tail) {
            case 10050, 10051 -> new S6Solar("solarpanels/solarpanel_electric_8eu");
            case 10180 -> new S6Solar("magicenergyabsorber");
            default -> null;
        };
    }

    /**
     * Legacy solar-panel / magic-absorber look (getTexture2 aIndex set): front is the
     * side_facing texture, every other horizontal face the side texture, top/bottom their
     * own names; active swaps overlay for the animated overlay_active. Legacy uses
     * bottom_facing instead of bottom when the panel faces downward; D145's facing channel
     * is horizontal-only, so bottom_facing is not referenced.
     */
    private static JsonObject s6SolarJson(S6Solar s, boolean active) {
        String base = "gt6modern:block/machine/" + s.dir() + "/";
        String over = active ? "overlay_active" : "overlay";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side_facing");
        // Legacy sColoreds/sOverlays/sOverlaysActive use the same five names in the same
        // order (side_facing, side, bottom_facing, bottom, top) for the base and the
        // overlay layers, so the overlay must reuse the base-layer file names. The old
        // front/back overlay names exist in no layer set and left overlay_front and
        // overlay_back unresolved.
        textures.addProperty("front", base + "colored/side_facing");
        textures.addProperty("back", base + "colored/side");
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("overlay_front", base + over + "/side_facing");
        textures.addProperty("overlay_back", base + over + "/side");
        textures.addProperty("overlay_side", base + over + "/side");
        textures.addProperty("overlay_bottom", base + over + "/bottom");
        textures.addProperty("overlay_top", base + over + "/top");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Legacy steam-engine look (MultiTileEntityEngineSteam getTexture2 passes 1-4): front/
     * back/side colored base plus overlay on the horizontal faces, pipe_side on top and
     * pipe on the bottom. Facing-only (no machine_state channel): legacy shows the running
     * state by tinting the front engine texture with sEngineColors[mState], which D145 has
     * no channel for - intentional difference. The cage/engine_hull textures belong to the
     * legacy along-axis caps and are not referenced by the full-cube shell.
     */
    private static JsonObject s6EngineJson() {
        String base = "gt6modern:block/machine/engines/kinetic_steam/";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/front");
        // Legacy sColoreds/sOverlays list the same eight names in the same order, so the
        // vertical overlay faces are overlay/pipe and overlay/pipe_side, not overlay/bottom
        // and overlay/top (neither of which exists). The old names left two overlay ids
        // unresolved per steam engine.
        textures.addProperty("front", base + "colored/front");
        textures.addProperty("back", base + "colored/back");
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("bottom", base + "colored/pipe");
        textures.addProperty("top", base + "colored/pipe_side");
        textures.addProperty("overlay_front", base + "overlay/front");
        textures.addProperty("overlay_back", base + "overlay/back");
        textures.addProperty("overlay_side", base + "overlay/side");
        textures.addProperty("overlay_bottom", base + "overlay/pipe");
        textures.addProperty("overlay_top", base + "overlay/pipe_side");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom" : "side";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    private static final Map<Integer, String> S4_TEXTURES = Map.ofEntries(
        Map.entry(24777, "kinetic_rotation"), Map.entry(24787, "kinetic_rotation"), Map.entry(24797, "kinetic_rotation"),
        Map.entry(24807, "kinetic_rotation"), Map.entry(24817, "kinetic_rotation"), Map.entry(24827, "kinetic_rotation"),
        Map.entry(24837, "kinetic_rotation"), Map.entry(24847, "kinetic_rotation"), Map.entry(24857, "kinetic_rotation"),
        Map.entry(24867, "kinetic_rotation"), Map.entry(24877, "kinetic_rotation"), Map.entry(24887, "kinetic_rotation"),
        Map.entry(24897, "kinetic_rotation"),
        Map.entry(24778, "transformer_rotation"), Map.entry(24788, "transformer_rotation"), Map.entry(24798, "transformer_rotation"),
        Map.entry(24808, "transformer_rotation"), Map.entry(24818, "transformer_rotation"), Map.entry(24828, "transformer_rotation"),
        Map.entry(24838, "transformer_rotation"), Map.entry(24848, "transformer_rotation"), Map.entry(24858, "transformer_rotation"),
        Map.entry(24868, "transformer_rotation"), Map.entry(24878, "transformer_rotation"), Map.entry(24888, "transformer_rotation"),
        Map.entry(24898, "transformer_rotation"),
        Map.entry(10080, "battery_electric"), Map.entry(10090, "battery_electric_large"),
        // Catalog id-path tails for these two rows are the combined legacy ids
        // 10080/939 and 10090/940 (MultiTileEntityBatteryBox(Large) mid-tier slots).
        Map.entry(10080939, "battery_electric"), Map.entry(10090940, "battery_electric_large"),
        // Issue #359: the unrolled battery box tiers 1-9 (small 10081-10089, large
        // 10091-10099) resolve to the same two S4 texture families as the tier-0
        // representative rows.
        Map.entry(10081, "battery_electric"), Map.entry(10082, "battery_electric"), Map.entry(10083, "battery_electric"),
        Map.entry(10084, "battery_electric"), Map.entry(10085, "battery_electric"), Map.entry(10086, "battery_electric"),
        Map.entry(10087, "battery_electric"), Map.entry(10088, "battery_electric"), Map.entry(10089, "battery_electric"),
        Map.entry(10091, "battery_electric_large"), Map.entry(10092, "battery_electric_large"), Map.entry(10093, "battery_electric_large"),
        Map.entry(10094, "battery_electric_large"), Map.entry(10095, "battery_electric_large"), Map.entry(10096, "battery_electric_large"),
        Map.entry(10097, "battery_electric_large"), Map.entry(10098, "battery_electric_large"), Map.entry(10099, "battery_electric_large"),
        Map.entry(1512, "rotation_steam"), Map.entry(1515, "rotation_steam"), Map.entry(1518, "rotation_steam"),
        Map.entry(1522, "rotation_steam"), Map.entry(1525, "rotation_steam"), Map.entry(1527, "rotation_steam"),
        Map.entry(1528, "rotation_steam"), Map.entry(1529, "rotation_steam"), Map.entry(1530, "rotation_steam"),
        Map.entry(1531, "rotation_steam"), Map.entry(1535, "rotation_steam"), Map.entry(1538, "rotation_steam"),
        Map.entry(1540, "rotation_steam"), Map.entry(1545, "rotation_steam"), Map.entry(1548, "rotation_steam"),
        Map.entry(9145, "motor_liquid"), Map.entry(9146, "motor_liquid"), Map.entry(9147, "motor_liquid"),
        Map.entry(9148, "motor_liquid"), Map.entry(9149, "motor_liquid"), Map.entry(9197, "motor_liquid"),
        Map.entry(9198, "motor_liquid"), Map.entry(9199, "motor_liquid"),
        Map.entry(10001, "heat_electric"), Map.entry(10002, "heat_electric"), Map.entry(10003, "heat_electric"),
        Map.entry(10004, "heat_electric"), Map.entry(10005, "heat_electric"),
        Map.entry(10011, "kinetic_electric"), Map.entry(10012, "kinetic_electric"), Map.entry(10013, "kinetic_electric"),
        Map.entry(10014, "kinetic_electric"), Map.entry(10015, "kinetic_electric"),
        Map.entry(10021, "rotation_electric"), Map.entry(10022, "rotation_electric"), Map.entry(10023, "rotation_electric"),
        Map.entry(10024, "rotation_electric"), Map.entry(10025, "rotation_electric"),
        Map.entry(10040, "transformer_electric"), Map.entry(10041, "transformer_electric"), Map.entry(10042, "transformer_electric"),
        Map.entry(10043, "transformer_electric"), Map.entry(10044, "transformer_electric"), Map.entry(10045, "transformer_electric"),
        Map.entry(10046, "transformer_electric"), Map.entry(10047, "transformer_electric"), Map.entry(10048, "transformer_electric"),
        Map.entry(10064, "longdistancetransformer_electric"), Map.entry(10065, "longdistancetransformer_electric"),
        Map.entry(10066, "longdistancetransformer_electric"), Map.entry(10067, "longdistancetransformer_electric"),
        Map.entry(10068, "longdistancetransformer_electric"),
        Map.entry(10031, "magnet_electric"), Map.entry(10032, "magnet_electric"), Map.entry(10033, "magnet_electric"),
        Map.entry(10034, "magnet_electric"), Map.entry(10035, "magnet_electric"),
        Map.entry(10111, "electric_rotation"), Map.entry(10112, "electric_rotation"), Map.entry(10113, "electric_rotation"),
        Map.entry(10114, "electric_rotation"), Map.entry(10115, "electric_rotation"),
        Map.entry(10161, "cryo_electric"), Map.entry(10162, "cryo_electric"), Map.entry(10163, "cryo_electric"),
        Map.entry(10164, "cryo_electric"), Map.entry(10165, "cryo_electric"),
        // H03 S9 batch 4/5 flux_compat converters and dynamite (38 ids). These register their
        // icons through Textures.BlockIcons.CustomIcon, so (like the *_electric rows above)
        // the per-class directory is the authority and they must NOT go through the
        // basicmachines/ basicMachineJson shape, whose face set needs bottom/top/left/right.
        // (Their dirs carry front/back/side; kinetic_flux adds cage/engine/engine_hull,
        // rotation_flux the overlay_active_{ls,lf,rs,rf} sets, dynamite colored_active.)
        // Families (S4_FAMILIES): heat_flux heaters/heat_flux, cryo_flux cooler/cryo_flux,
        // flux_rotation dynamos/flux_rotation, magnet_flux magnets/magnet_flux,
        // laser_flux lasers/laser_flux, kinetic_flux engines/kinetic_flux,
        // rotation_flux motors/rotation_flux, dynamite tools/dynamite.
        Map.entry(11001, "heat_flux"), Map.entry(11002, "heat_flux"), Map.entry(11003, "heat_flux"),
        Map.entry(11004, "heat_flux"), Map.entry(11005, "heat_flux"),
        Map.entry(11011, "kinetic_flux"), Map.entry(11012, "kinetic_flux"), Map.entry(11013, "kinetic_flux"),
        Map.entry(11014, "kinetic_flux"), Map.entry(11015, "kinetic_flux"),
        Map.entry(11021, "rotation_flux"), Map.entry(11022, "rotation_flux"), Map.entry(11023, "rotation_flux"),
        Map.entry(11024, "rotation_flux"), Map.entry(11025, "rotation_flux"),
        Map.entry(11031, "magnet_flux"), Map.entry(11032, "magnet_flux"), Map.entry(11033, "magnet_flux"),
        Map.entry(11034, "magnet_flux"), Map.entry(11035, "magnet_flux"),
        Map.entry(11101, "laser_flux"), Map.entry(11102, "laser_flux"), Map.entry(11103, "laser_flux"),
        Map.entry(11104, "laser_flux"), Map.entry(11105, "laser_flux"),
        // Redstone sensors (MultiTileEntity*Sensor classes), each with its own directory.
        Map.entry(31000, "thermometer"), Map.entry(31001, "gibblometer"), Map.entry(31002, "luminometer"),
        Map.entry(31003, "chronometer"), Map.entry(31004, "itemometer"), Map.entry(31005, "stackometer"),
        Map.entry(31006, "fluidometer"), Map.entry(31007, "bucketometer"), Map.entry(31010, "lightweightometer"),
        Map.entry(31011, "mediumweightometer"), Map.entry(31012, "heavyweightometer"),
        Map.entry(31013, "superheavyweightometer"), Map.entry(31015, "electrometer"),
        Map.entry(31016, "tpsmeter"), Map.entry(31017, "playercounter"), Map.entry(31018, "progressmeter"),
        Map.entry(31019, "tachometer"), Map.entry(31020, "geigercounter"), Map.entry(31021, "laserometer"),
        Map.entry(31022, "kilobucketometer"), Map.entry(31023, "kilogibblometer"),
        // Crystal chargers: tier 0 uses the composite ids and tiers 1-9 the plain ones.
        Map.entry(101301015, "crystal_laser"), Map.entry(101401016, "crystal_laser_large"),
        Map.entry(11170, "zpm_quantum"), Map.entry(11171, "zpm_electricity"),
        // Tiers 1-9 of both charger sizes; tier 0 above uses the composite ids.
        Map.entry(10131, "crystal_laser"), Map.entry(10132, "crystal_laser"),
        Map.entry(10133, "crystal_laser"), Map.entry(10134, "crystal_laser"),
        Map.entry(10135, "crystal_laser"), Map.entry(10136, "crystal_laser"),
        Map.entry(10137, "crystal_laser"), Map.entry(10138, "crystal_laser"),
        Map.entry(10139, "crystal_laser"),
        Map.entry(10141, "crystal_laser_large"), Map.entry(10142, "crystal_laser_large"),
        Map.entry(10143, "crystal_laser_large"), Map.entry(10144, "crystal_laser_large"),
        Map.entry(10145, "crystal_laser_large"), Map.entry(10146, "crystal_laser_large"),
        Map.entry(10147, "crystal_laser_large"), Map.entry(10148, "crystal_laser_large"),
        Map.entry(10149, "crystal_laser_large"),
        // Quantum energizer lasers (MultiTileEntityQuantumEnergizerLaser).
        Map.entry(10121, "quantum_energizer_laser"), Map.entry(10122, "quantum_energizer_laser"),
        Map.entry(10123, "quantum_energizer_laser"), Map.entry(10124, "quantum_energizer_laser"),
        Map.entry(10125, "quantum_energizer_laser"),
        // Electric laser absorbers (MultiTileEntityLaserAbsorberElectric), whose icons live in
        // machines/laserabsorbers/electric_laser.
        Map.entry(10151, "laser_absorber_electric"), Map.entry(10152, "laser_absorber_electric"),
        Map.entry(10153, "laser_absorber_electric"), Map.entry(10154, "laser_absorber_electric"),
        Map.entry(10155, "laser_absorber_electric"),
        // Electric CO2 lasers (MultiTileEntityLaserElectric): the loader registers 10101-10105
        // as the EU->LU conversion chain, whose icons live in machines/lasers/laser_electric.
        Map.entry(10101, "laser_electric"), Map.entry(10102, "laser_electric"), Map.entry(10103, "laser_electric"),
        Map.entry(10104, "laser_electric"), Map.entry(10105, "laser_electric"),
        Map.entry(11111, "flux_rotation"), Map.entry(11112, "flux_rotation"), Map.entry(11113, "flux_rotation"),
        Map.entry(11114, "flux_rotation"), Map.entry(11115, "flux_rotation"),
        Map.entry(11161, "cryo_flux"), Map.entry(11162, "cryo_flux"), Map.entry(11163, "cryo_flux"),
        Map.entry(11164, "cryo_flux"), Map.entry(11165, "cryo_flux"),
        Map.entry(32104, "dynamite"), Map.entry(32712, "dynamite"), Map.entry(32713, "dynamite")
        ,
        // Auto tools: hammers 15001-15004 and igniters 15010-15015 (machines/autotools).
        Map.entry(15001, "autotool_hammer"), Map.entry(15002, "autotool_hammer"),
        Map.entry(15003, "autotool_hammer"), Map.entry(15004, "autotool_hammer"),
        Map.entry(15010, "autotool_igniter"), Map.entry(15011, "autotool_igniter"),
        Map.entry(15012, "autotool_igniter"), Map.entry(15013, "autotool_igniter"),
        Map.entry(15014, "autotool_igniter"), Map.entry(15015, "autotool_igniter")
    );

    /** Legacy catalog id tail of a machine id path, or null when not numeric. */
    private static Integer machineTail(ResourceLocation id) {
        String path = id.getPath();
        String tail = path.substring(path.lastIndexOf('/') + 1);
        try {
            return Integer.valueOf(tail);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String basicProcessingTexture(ResourceLocation id) {
        Integer tail = machineTail(id);
        return tail == null ? null : BASIC_PROCESSING_TEXTURES.get(tail);
    }

    static S4Family s4Family(ResourceLocation id) {
        Integer tail = machineTail(id);
        if (tail == null) return null;
        String key = S4_TEXTURES.get(tail);
        return key == null ? null : S4_FAMILIES.get(key);
    }

    /**
     * H03 S4 facing machine look (legacy TileEntityBase10EnergyConverter family):
     * front is the facing (north), back opposite, every other face the side texture,
     * colored base plus an overlay layer; active swaps to the active layers.
     */
    static JsonObject s4MachineJson(S4Family family, boolean active) {
        String base = "gt6modern:block/machine/" + family.dir() + "/";
        String baseSet = active && family.baseActive() != null ? family.baseActive() : "colored";
        String overSet = active ? family.overlayActive() : "overlay";
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + baseSet + "/front");
        textures.addProperty("front", base + baseSet + "/front");
        textures.addProperty("back", base + (family.hasBack() ? baseSet + "/back" : baseSet + "/side"));
        textures.addProperty("side", base + baseSet + "/side");
        textures.addProperty("overlay_front", base + overSet + "/front");
        textures.addProperty("overlay_back", base + (family.hasBack() ? overSet + "/back" : overSet + "/side"));
        textures.addProperty("overlay_side", base + overSet + "/side");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String face : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = face.equals("north") ? "front" : face.equals("south") ? "back" : "side";
                JsonObject faceObject = new JsonObject();
                faceObject.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                faceObject.addProperty("cullface", face);
                faces.add(face, faceObject);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    /**
     * Horizontal facing x machine_state variants (D145 channel). The model's north face is
     * the legacy front texture, so horizontal facings rotate with Y. idle -> overlay,
     * active -> overlay_active (animated).
     */
    /**
     * Whether this block's state definition carries the {@code machine_state} property. Only the
     * machine, crusher and bronze steam engine shells do.
     */
    private static boolean blockHasMachineState(ResourceLocation id) {
        net.minecraft.world.level.block.Block block = blockOf(id);
        if (block == null) return false;
        for (net.minecraft.world.level.block.state.properties.Property<?> property
            : block.getStateDefinition().getProperties()) {
            if (property.getName().equals("machine_state")) return true;
        }
        return false;
    }

    /** Whether this block's state definition carries any {@code facing} property. */
    private static boolean blockHasFacing(ResourceLocation id) {
        net.minecraft.world.level.block.Block block = blockOf(id);
        if (block == null) return false;
        for (net.minecraft.world.level.block.state.properties.Property<?> property
            : block.getStateDefinition().getProperties()) {
            if (property.getName().equals("facing")) return true;
        }
        return false;
    }

    /**
     * Whether this block's {@code facing} property admits the vertical directions. The six-valued
     * blocks (the auto tools, the catalog hopper, the pipelines, the energy converter) do; the
     * four-valued {@code HorizontalDirectionalBlock.FACING} blocks (the machine shell, the
     * crusher, the steam engine, the crafting table, the anvil, the sap bag, the tree hole, the
     * bronze fluid pipe) do not, and emitting {@code facing=up}/{@code down} for them is exactly
     * what the block state loader rejects.
     */
    private static boolean blockHasVerticalFacing(ResourceLocation id) {
        net.minecraft.world.level.block.Block block = blockOf(id);
        if (block == null) return false;
        for (net.minecraft.world.level.block.state.properties.Property<?> property
            : block.getStateDefinition().getProperties()) {
            if (!property.getName().equals("facing")) continue;
            for (Object value : property.getPossibleValues()) {
                String name = String.valueOf(value);
                if (name.equals("up") || name.equals("down")) return true;
            }
            return false;
        }
        return false;
    }

    private static net.minecraft.world.level.block.Block blockOf(ResourceLocation id) {
        java.util.function.Supplier<net.minecraft.world.level.block.Block> supplier =
            Gt6Blocks.machineBlocks().get(id);
        return supplier == null ? null : supplier.get();
    }

    /**
     * The facing shell that matches the hosting block: the six-valued blocks (the auto tools,
     * the catalog hopper, the pipelines, the energy converter) keep all six facings, while the
     * four-valued {@code HorizontalDirectionalBlock.FACING} blocks (the machine shell, the
     * crusher, the steam engine, the crafting table, the anvil, the sap bag, the tree hole, the
     * bronze fluid pipe) must not be given {@code up}/{@code down}.
     */
    static JsonObject facingBlockstateJsonForBlock(ResourceLocation id) {
        return blockHasVerticalFacing(id)
            ? verticalFacingBlockstateJson(id)
            : horizontalFacingBlockstateJson(id);
    }
    /** Four horizontal facings and no {@code machine_state}. */
    static JsonObject horizontalFacingBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        for (String side : List.of("north", "south", "west", "east")) {
            JsonObject facing = new JsonObject();
            facing.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
            switch (side) {
                case "south" -> facing.addProperty("y", 180);
                case "west" -> facing.addProperty("y", 270);
                case "east" -> facing.addProperty("y", 90);
                default -> { }
            }
            variants.add("facing=" + side, facing);
        }
        root.add("variants", variants);
        return root;
    }

    /** Six facings and no {@code machine_state}. */
    static JsonObject verticalFacingBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        for (String side : List.of("north", "south", "west", "east", "up", "down")) {
            JsonObject facing = new JsonObject();
            facing.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
            switch (side) {
                case "south" -> facing.addProperty("y", 180);
                case "west" -> facing.addProperty("y", 270);
                case "east" -> facing.addProperty("y", 90);
                case "up" -> facing.addProperty("x", 270);
                case "down" -> facing.addProperty("x", 90);
                default -> { }
            }
            variants.add("facing=" + side, facing);
        }
        root.add("variants", variants);
        return root;
    }

    /** Six facings crossed with idle/active, for a six-valued block that also carries machine_state. */
    static JsonObject verticalFacingMachineStateBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        for (String facing : List.of("north", "south", "west", "east", "up", "down")) {
            for (String state : List.of("idle", "active")) {
                JsonObject variant = new JsonObject();
                variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath()
                    + ("idle".equals(state) ? "" : "_active"));
                switch (facing) {
                    case "south" -> variant.addProperty("y", 180);
                    case "west" -> variant.addProperty("y", 270);
                    case "east" -> variant.addProperty("y", 90);
                    case "up" -> variant.addProperty("x", 270);
                    case "down" -> variant.addProperty("x", 90);
                    default -> { }
                }
                variants.add("facing=" + facing + ",machine_state=" + state, variant);
            }
        }
        root.add("variants", variants);
        return root;
    }

    /**
     * Selects the state definition that matches what the hosting block actually declares, rather
     * than what its branch happens to assume. A block without {@code machine_state} must not be
     * given it, and a four-valued {@code facing} must not be given {@code up}/{@code down};
     * either mistake makes the block state loader throw on every checkout.
     */
    static JsonObject blockDefinedBlockstateJson(ResourceLocation id) {
        if (!blockHasFacing(id)) return blockstateJson(id);
        if (blockHasMachineState(id)) {
            return blockHasVerticalFacing(id)
                ? verticalFacingMachineStateBlockstateJson(id)
                : facingMachineStateBlockstateJson(id);
        }
        return blockHasVerticalFacing(id)
            ? verticalFacingBlockstateJson(id)
            : horizontalFacingBlockstateJson(id);
    }
    static JsonObject facingMachineStateBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        for (String facing : List.of("north", "south", "west", "east")) {
            for (String state : List.of("idle", "active")) {
                JsonObject variant = new JsonObject();
                variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath()
                    + ("idle".equals(state) ? "" : "_active"));
                switch (facing) {
                    case "south" -> variant.addProperty("y", 180);
                    case "west" -> variant.addProperty("y", 270);
                    case "east" -> variant.addProperty("y", 90);
                    default -> { }
                }
                variants.add("facing=" + facing + ",machine_state=" + state, variant);
            }
        }
        root.add("variants", variants);
        return root;
    }

    /**
     * Texture root of the legacy basicmachines family {@code texture}. Every other family
     * lives at {@code machine/basicmachines/<name>/}; the four Crusher catalog shells reuse
     * the already imported {@code machine/crusher/} set, which is byte-identical to the
     * pinned {@code machines/basicmachines/crusher} art (D199; ASSET_PROVENANCE S9).
     */
    static String basicProcessingDirectory(String texture) {
        return "crusher".equals(texture) ? "gt6modern:block/machine/crusher/" : "gt6modern:block/machine/basicmachines/" + texture + "/";
    }

    /**
     * Legacy basic-machine look (MultiTileEntityBasicMachine): colored base layer plus an
     * overlay layer on every face, rooted at {@link #basicProcessingDirectory(String)}.
     * {@code active} swaps the static overlay for the animated overlay_active front/side
     * strip. The legacy third layer overlay_running is not ported: D145 exposes exactly
     * two presentation states.
     */
    private static JsonObject basicMachineJson(String texture, boolean active) {
        String base = basicProcessingDirectory(texture);
        JsonObject root = new JsonObject();
        // The four Crusher shells previously inherited the standard item display transforms
        // from minecraft:block/cube_all. A model made only of `elements` has none of its own,
        // so the BlockItem that parents the idle model would render untransformed in the
        // inventory, hand and on the ground (the gap recorded on s7CubeOverlayJson below).
        // minecraft:block/block supplies the standard display set without contributing an
        // element, so world rendering is unchanged. Scoped to these four rows: the other
        // basic_processing families predate this stage and keep their generated shape.
        if ("crusher".equals(texture)) {
            root.addProperty("parent", "minecraft:block/block");
        }
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/front");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("front", base + "colored/front");
        textures.addProperty("back", base + "colored/back");
        textures.addProperty("left", base + "colored/left");
        textures.addProperty("right", base + "colored/right");
        for (String side : List.of("bottom", "top", "front", "back", "left", "right")) {
            textures.addProperty("overlay_" + side, base + (active ? "overlay_active" : "overlay") + "/" + side);
        }
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(0); to.add(16); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("north", "south", "west", "east", "up", "down")) {
                String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                    : side.equals("up") ? "top" : side.equals("down") ? "bottom"
                    : side.equals("east") ? "left" : "right";
                JsonObject face = new JsonObject();
                face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
                face.addProperty("cullface", side);
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    private static JsonObject cubeAllJson() {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", PLACEHOLDER_TEXTURE);
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_all"));
        root.add("textures", textures);
        return root;
    }

    /**
     * H03 S5: legacy measuring-pot look (MultiTileEntityMeasuringPot): colored bottom/top/
     * sides base plus the static overlay on every face of the small pot geometry. The
     * inner insides render pass is not ported (single-pass JSON geometry).
     */
    private static JsonObject measuringPotJson() {
        String base = "gt6modern:block/machine/tanks/measuring_pot/";
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/sides");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("side", base + "colored/sides");
        textures.addProperty("overlay_bottom", base + "overlay/bottom");
        textures.addProperty("overlay_top", base + "overlay/top");
        textures.addProperty("overlay_side", base + "overlay/sides");
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(); from.add(4); from.add(0); from.add(4);
            JsonArray to = new JsonArray(); to.add(12); to.add(8); to.add(12);
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String face : List.of("down", "up", "north", "south", "west", "east")) {
                JsonObject faceValue = new JsonObject();
                faceValue.addProperty("texture", "#" + (overlay ? "overlay_" : "")
                    + (face.equals("down") ? "bottom" : face.equals("up") ? "top" : "side"));
                faces.add(face, faceValue);
            }
            element.add("faces", faces); elements.add(element);
        }
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        root.add("textures", textures); root.add("elements", elements);
        return root;
    }

    private static JsonObject cellJson() {
        JsonObject root = new JsonObject();
        JsonObject textures = new JsonObject();
        for (String side : List.of("sides", "top", "bottom", "insides")) {
            textures.addProperty(side, "gt6modern:block/machine/cell/colored/" + side);
            textures.addProperty("overlay_" + side, "gt6modern:block/machine/cell/overlay/" + side);
        }
        textures.addProperty("particle", "#sides");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        int[][] bounds = {{5,1,6,11,11,10}, {6,1,5,10,11,11}, {6,0,6,10,12,10}};
        for (int[] box : bounds) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray(), to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) { from.add(box[axis]); to.add(box[axis + 3]); }
            element.add("from", from); element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String side : List.of("down", "up", "north", "south", "west", "east")) {
                JsonObject face = new JsonObject();
                face.addProperty("texture", side.equals("down") ? "#bottom" : side.equals("up") ? "#top" : "#sides");
                faces.add(side, face);
            }
            element.add("faces", faces); elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }

    private static JsonObject itemJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive(
            Gt6ModernCore.MOD_ID + ":block/" + id.getPath()
        ));
        return root;
    }

    static String hopperTextureDirectory(MachineCatalogEntry entry) {
        return org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry)
            .map(variant -> variant.queue() ? "automation/queuehopper" : "automation/hopper")
            .orElse(null);
    }

    static JsonObject hopperBlockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();

        String base = id.getNamespace() + ":block/" + id.getPath();
        JsonObject down = new JsonObject();
        down.addProperty("model", base);
        variants.add("facing=down", down);

        List<String> facings = List.of("up", "north", "south", "west", "east");
        for (String facing : facings) {
            JsonObject variant = new JsonObject();
            variant.addProperty("model", base + "_" + facing);
            variants.add("facing=" + facing, variant);
        }

        root.add("variants", variants);
        return root;
    }

    static JsonObject hopperModelJson(String directory, String facing) {
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");

        String base = "gt6modern:block/machine/" + directory + "/";
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/side");
        textures.addProperty("bottom", base + "colored/bottom");
        textures.addProperty("top", base + "colored/top");
        textures.addProperty("side", base + "colored/side");
        textures.addProperty("overlay_bottom", base + "overlay/bottom");
        textures.addProperty("overlay_top", base + "overlay/top");
        textures.addProperty("overlay_side", base + "overlay/side");
        root.add("textures", textures);

        List<int[]> parts = new ArrayList<int[]>();
        parts.add(new int[]{0, 10, 0, 16, 16, 16});
        parts.add(new int[]{4, 4, 4, 12, 10, 12});
        switch (facing) {
            case "down":
                parts.add(new int[]{6, 0, 6, 10, 4, 10});
                break;
            case "north":
                parts.add(new int[]{6, 4, 0, 10, 8, 4});
                break;
            case "south":
                parts.add(new int[]{6, 4, 12, 10, 8, 16});
                break;
            case "west":
                parts.add(new int[]{0, 4, 6, 4, 8, 10});
                break;
            case "east":
                parts.add(new int[]{12, 4, 6, 16, 8, 10});
                break;
            case "up":
                break;
            default:
                throw new IllegalArgumentException("Invalid facing: " + facing);
        }

        String[] faces = {"down", "up", "north", "south", "west", "east"};
        JsonArray elements = new JsonArray();

        for (int p = 0; p < parts.size(); p++) {
            int[] part = parts.get(p);
            int x0 = part[0], y0 = part[1], z0 = part[2];
            int x1 = part[3], y1 = part[4], z1 = part[5];

            for (int o = 0; o < 2; o++) {
                JsonObject element = new JsonObject();
                JsonArray from = new JsonArray();
                from.add(x0);
                from.add(y0);
                from.add(z0);
                element.add("from", from);
                JsonArray to = new JsonArray();
                to.add(x1);
                to.add(y1);
                to.add(z1);
                element.add("to", to);
                JsonObject facesObj = new JsonObject();
                for (String face : faces) {
                    if (p == 1 && face.equals("up")) continue;
                    String textureName = face.equals("up") ? "top" : face.equals("down") ? "bottom" : "side";
                    JsonObject faceObj = new JsonObject();
                    faceObj.addProperty("texture", "#" + (o == 1 ? "overlay_" : "") + textureName);
                    if (o == 0) faceObj.addProperty("tintindex", 0);
                    boolean cull = false;
                    switch (face) {
                        case "down": cull = y0 == 0; break;
                        case "up": cull = y1 == 16; break;
                        case "north": cull = z0 == 0; break;
                        case "south": cull = z1 == 16; break;
                        case "west": cull = x0 == 0; break;
                        case "east": cull = x1 == 16; break;
                    }
                    if (cull) faceObj.addProperty("cullface", face);
                    facesObj.add(face, faceObj);
                }
                element.add("faces", facesObj);
                elements.add(element);
            }
        }

        root.add("elements", elements);
        return root;
    }
}
