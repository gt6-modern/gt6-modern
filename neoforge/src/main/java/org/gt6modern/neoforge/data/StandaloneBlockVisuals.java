// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.material.MaterialCatalog;

/** Pinned BlockIcons tables; source variants do not imply an unowned runtime state. */
public final class StandaloneBlockVisuals {
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    public enum Shape { CUBE, AXIS, CROSS, LEAVES, LILYPAD, PATH, RAIL, BARS, SPIKES, FLUID, SLAB }
    public record Variant(ResourceLocation side, ResourceLocation top, ResourceLocation bottom, int argb, int sourceMeta) {
        public Variant(ResourceLocation side, ResourceLocation top, ResourceLocation bottom, int argb) {
            this(side, top, bottom, argb, 0);
        }
    }
    public record Definition(Shape shape, List<Variant> variants) { }
    private static final Map<String, List<String>> ARRAYS = Map.ofEntries(
        Map.entry("BALES_GRASS", List.of("GRASS_TOP", "GRASS_SIDE", "GRASS_TOP_DRY", "GRASS_SIDE_DRY", "GRASS_TOP_MOLDY", "GRASS_SIDE_MOLDY", "GRASS_TOP_ROTTEN", "GRASS_SIDE_ROTTEN")),
        Map.entry("BALES_CROP", List.of("RYE_TOP", "RYE_SIDE", "OAT_TOP", "OAT_SIDE", "BARLEY_TOP", "BARLEY_SIDE", "RICE_TOP", "RICE_SIDE")),
        Map.entry("LOGS_1", List.of("LOG_TOP_DRY", "LOG_SIDE_DRY", "LOG_TOP_ROTTEN", "LOG_SIDE_ROTTEN", "LOG_TOP_MOSSY", "LOG_SIDE_MOSSY", "LOG_TOP_FROZEN", "LOG_SIDE_FROZEN")),
        Map.entry("LOGS_A", List.of("LOG_TOP_RUBBER", "LOG_SIDE_RUBBER", "LOG_TOP_MAPLE", "LOG_SIDE_MAPLE", "LOG_TOP_WILLOW", "LOG_SIDE_WILLOW", "LOG_TOP_BLUEMAHOE", "LOG_SIDE_BLUEMAHOE")),
        Map.entry("LOGS_B", List.of("LOG_TOP_HAZEL", "LOG_SIDE_HAZEL", "LOG_TOP_CINNAMON", "LOG_SIDE_CINNAMON", "LOG_TOP_COCONUT", "LOG_SIDE_COCONUT", "LOG_TOP_RAINBOWOOD", "LOG_SIDE_RAINBOWOOD")),
        Map.entry("LOGS_C", List.of("LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE")),
        Map.entry("LOGS_D", List.of("LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE", "LOG_TOP_BLUESPRUCE", "LOG_SIDE_BLUESPRUCE")),
        Map.entry("BEAMS_1", List.of("BEAM_TOP_OAK", "BEAM_SIDE_OAK", "BEAM_TOP_SPRUCE", "BEAM_SIDE_SPRUCE", "BEAM_TOP_BIRCH", "BEAM_SIDE_BIRCH", "BEAM_TOP_JUNGLE", "BEAM_SIDE_JUNGLE")),
        Map.entry("BEAMS_2", List.of("BEAM_TOP_ACACIA", "BEAM_SIDE_ACACIA", "BEAM_TOP_DARKOAK", "BEAM_SIDE_DARKOAK", "BEAM_TOP_RUBBERWOOD", "BEAM_SIDE_RUBBERWOOD", "BEAM_TOP_WOOD", "BEAM_SIDE_WOOD")),
        Map.entry("BEAMS_3", List.of("BEAM_TOP_GREATWOOD", "BEAM_SIDE_GREATWOOD", "BEAM_TOP_SILVERWOOD", "BEAM_SIDE_SILVERWOOD", "BEAM_TOP_SKYROOT", "BEAM_SIDE_SKYROOT", "BEAM_TOP_DARKWOOD", "BEAM_SIDE_DARKWOOD")),
        Map.entry("BEAMS_A", List.of("BEAM_TOP_RUBBER", "BEAM_SIDE_RUBBER", "BEAM_TOP_MAPLE", "BEAM_SIDE_MAPLE", "BEAM_TOP_WILLOW", "BEAM_SIDE_WILLOW", "BEAM_TOP_BLUEMAHOE", "BEAM_SIDE_BLUEMAHOE")),
        Map.entry("BEAMS_B", List.of("BEAM_TOP_HAZEL", "BEAM_SIDE_HAZEL", "BEAM_TOP_CINNAMON", "BEAM_SIDE_CINNAMON", "BEAM_TOP_COCONUT", "BEAM_SIDE_COCONUT", "BEAM_TOP_RAINBOWOOD", "BEAM_SIDE_RAINBOWOOD")),
        Map.entry("BEAMS_C", List.of("BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE")),
        Map.entry("BEAMS_D", List.of("BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE", "BEAM_TOP_BLUESPRUCE", "BEAM_SIDE_BLUESPRUCE")),
        Map.entry("PLANKS", List.of("PLANKS_RUBBER", "PLANKS_MAPLE", "PLANKS_WILLOW", "PLANKS_BLUEMAHOE", "PLANKS_HAZEL", "PLANKS_CINNAMON", "PLANKS_COCONUT", "PLANKS_RAINBOWOOD", "PLANKS_COMPRESSED", "PLANKS_WOOD", "PLANKS_TREATED", "CRATE", "PLANKS_DRY", "PLANKS_ROTTEN", "PLANKS_MOSSY", "PLANKS_FROZEN")),
        Map.entry("PLANKS_2", List.of("PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE", "PLANKS_BLUESPRUCE")),
        Map.entry("LEAVES_AB", List.of("LEAVES_RUBBER", "LEAVES_MAPLE", "LEAVES_WILLOW", "LEAVES_BLUEMAHOE", "LEAVES_HAZEL", "LEAVES_CINNAMON", "LEAVES_COCONUT", "LEAVES_RAINBOWOOD", "LEAVES_OPAQUE_RUBBER", "LEAVES_OPAQUE_MAPLE", "LEAVES_OPAQUE_WILLOW", "LEAVES_OPAQUE_BLUEMAHOE", "LEAVES_OPAQUE_HAZEL", "LEAVES_OPAQUE_CINNAMON", "LEAVES_OPAQUE_COCONUT", "LEAVES_OPAQUE_RAINBOWOOD")),
        Map.entry("LEAVES_CD", List.of("LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE", "LEAVES_OPAQUE_BLUESPRUCE")),
        Map.entry("SAPLINGS_AB", List.of("SAPLING_SMALL_RUBBER", "SAPLING_SMALL_MAPLE", "SAPLING_SMALL_WILLOW", "SAPLING_SMALL_BLUEMAHOE", "SAPLING_SMALL_HAZEL", "SAPLING_SMALL_CINNAMON", "SAPLING_SMALL_COCONUT", "SAPLING_SMALL_RAINBOWOOD", "SAPLING_LARGE_RUBBER", "SAPLING_LARGE_MAPLE", "SAPLING_LARGE_WILLOW", "SAPLING_LARGE_BLUEMAHOE", "SAPLING_LARGE_HAZEL", "SAPLING_LARGE_CINNAMON", "SAPLING_LARGE_COCONUT", "SAPLING_LARGE_RAINBOWOOD")),
        Map.entry("SAPLINGS_CD", List.of("SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_SMALL_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE", "SAPLING_LARGE_BLUESPRUCE")),
        Map.entry("FLOWERS_A", List.of("FLOWER_ALTERED_ANDESITE_BUCKWHEAT", "FLOWER_CROSBY_BUCKWHEAT", "FLOWER_ALPINE_CATCHFLY", "FLOWER_VIOLA_CALAMINARIA", "FLOWER_THLASPI_LERESCHIANUM", "FLOWER_TUFTED_EVENING_PRIMROSE", "FLOWER_NARCISSUS_SHELDONIA", "FLOWER_ORECHID", "FLOWER_HEXALILY", "FLOWER_VINDICATOR_FLOWER", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID")),
        Map.entry("FLOWERS_B", List.of("FLOWER_SAGEBRUSH", "FLOWER_FOUR_WING_SALTBUSH", "FLOWER_DESERT_TRUMPET", "FLOWER_COPPER_PLANT", "FLOWER_PRINCE_S_PLUME", "FLOWER_THOMPSONS_LOCOWEED", "FLOWER_PANDANUS_CANDELABRUM", "FLOWER_TUNGSTUS", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID", "FLOWER_ORECHID")),
        Map.entry("GLOWTUS", List.of("GLOWTUS_BLACK", "GLOWTUS_RED", "GLOWTUS_GREEN", "GLOWTUS_BROWN", "GLOWTUS_BLUE", "GLOWTUS_PURPLE", "GLOWTUS_CYAN", "GLOWTUS_LIGHT_GRAY", "GLOWTUS_GRAY", "GLOWTUS_PINK", "GLOWTUS_LIME", "GLOWTUS_YELLOW", "GLOWTUS_LIGHT_BLUE", "GLOWTUS_MAGENTA", "GLOWTUS_ORANGE", "GLOWTUS_WHITE")),
        Map.entry("SANDS", List.of("SAND_MAGNETITE", "SAND_BASALT_MAGNETITE", "SAND_GRANITE_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE", "SAND_MAGNETITE")),
        Map.entry("DIGGABLES", List.of("MUD", "CLAY_BROWN", "TURF", "CLAY_RED", "CLAY_YELLOW", "CLAY_BLUE", "CLAY_WHITE", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN", "CLAY_BROWN")),
        Map.entry("GRASSES_TOP", List.of("GRASSBLOCK_TOP_MEDIUM", "GRASSBLOCK_TOP_LIGHT", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_NORMAL", "GRASSBLOCK_TOP_YELLOW", "GRASSBLOCK_TOP_BROWN", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK", "GRASSBLOCK_TOP_DARK")),
        Map.entry("GRASSES_SIDE", List.of("GRASSBLOCK_SIDE_MEDIUM", "GRASSBLOCK_SIDE_LIGHT", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_NORMAL", "GRASSBLOCK_SIDE_YELLOW", "GRASSBLOCK_SIDE_BROWN", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK", "GRASSBLOCK_SIDE_DARK")),
        Map.entry("VANILLA_ORES_A", List.of("ORE_SULFUR", "ORE_APATITE", "ORE_RUBY", "ORE_AMBER", "ORE_AMETHYST", "ORE_GALENA", "ORE_TETRAHEDRITE", "ORE_CASSITERITE", "ORE_SHELDONITE", "ORE_PENTLANDITE", "ORE_SCHEELITE", "ORE_RUTILE", "ORE_BASTNASITE", "ORE_GRAPHITE", "ORE_PITCHBLENDE", "ORE_BORAX")),
        Map.entry("ROCK_ORES", List.of("ORE_ANTHRACITE", "ORE_LIGNITE", "ORE_SALT", "ORE_ROCKSALT", "ORE_BAUXITE", "ORE_OIL", "ORE_GYPSUM", "ORE_MILKYQUARTZ", "ORE_NETHERQUARTZ", "ORE_ANTHRACITE", "ORE_ANTHRACITE", "ORE_ANTHRACITE", "ORE_ANTHRACITE", "ORE_ANTHRACITE", "ORE_ANTHRACITE", "ORE_ANTHRACITE")),
        Map.entry("CRYSTAL_ORES", List.of("CRYSTAL_ORE_ARSENOPYRITE", "CRYSTAL_ORE_CHALCOPYRITE", "CRYSTAL_ORE_CINNABAR", "CRYSTAL_ORE_COBALTITE", "CRYSTAL_ORE_GALENA", "CRYSTAL_ORE_KESTERITE", "CRYSTAL_ORE_MOLYBDENITE", "CRYSTAL_ORE_PYRITE", "CRYSTAL_ORE_SPHALERITE", "CRYSTAL_ORE_STANNITE", "CRYSTAL_ORE_STIBNITE", "CRYSTAL_ORE_TETRAHEDRITE", "CRYSTAL_ORE_ARSENOPYRITE", "CRYSTAL_ORE_ARSENOPYRITE", "CRYSTAL_ORE_ARSENOPYRITE", "CRYSTAL_ORE_ARSENOPYRITE")),
        Map.entry("LONG_DIST_WIRES_01", List.of("LONG_DIST_WIRE_EV", "LONG_DIST_WIRE_EV", "LONG_DIST_WIRE_IV", "LONG_DIST_WIRE_LuV", "LONG_DIST_WIRE_LuV", "LONG_DIST_WIRE_LuV", "LONG_DIST_WIRE_LuV", "LONG_DIST_WIRE_LuV", "LONG_DIST_WIRE_ZPM", "LONG_DIST_WIRE_ZPM", "LONG_DIST_WIRE_ZPM", "LONG_DIST_WIRE_ZPM", "LONG_DIST_WIRE_UV", "LONG_DIST_WIRE_UV", "LONG_DIST_WIRE_UV", "LONG_DIST_WIRE_UV")),
        Map.entry("LONG_DIST_PIPES_01", List.of("LONG_DIST_PIPE_ITEM", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID", "LONG_DIST_PIPE_FLUID"))
    );
    private StandaloneBlockVisuals() { }

    public static Definition require(String path) {
        if (path.endsWith("_slab")) return new Definition(Shape.SLAB,
            require(path.substring(0, path.length() - 5)).variants());
        String wood = path.replace("_fireproof", "");
        if (wood.startsWith("beam_")) return paired("BEAMS_" + wood.substring(5).toUpperCase(Locale.ROOT));
        if (wood.startsWith("log_")) return paired("LOGS_" + wood.substring(4).toUpperCase(Locale.ROOT));
        if (wood.equals("planks")) return array(Shape.CUBE, "PLANKS");
        if (wood.equals("planks2")) return new Definition(Shape.CUBE, List.of(icon("PLANKS_BLUESPRUCE")));
        if (path.startsWith("bale_")) return paired(path.equals("bale_crop") ? "BALES_CROP" : "BALES_GRASS");
        if (path.startsWith("bars_")) {
            String symbol = switch (path.substring(5)) {
                case "wood" -> "Wood"; case "brass" -> "Brass"; case "steel" -> "Steel";
                case "titanium" -> "Ti"; case "tungstensteel" -> "TungstenSteel"; case "adamantium" -> "Ad";
                default -> throw new IllegalArgumentException(path);
            };
            return new Definition(Shape.BARS, List.of(material(symbol)));
        }
        if (path.startsWith("spikes_")) {
            List<String> symbols = switch (path.substring(7)) {
                case "fancy" -> List.of("Au", "Ag"); case "metal" -> List.of("Cu", "Pb");
                case "sharp" -> List.of("Steel", "Ti"); case "steel" -> List.of("BlueSteel", "RedSteel");
                case "super" -> List.of("TungstenSteel", "Ad"); default -> throw new IllegalArgumentException(path);
            };
            List<Variant> variants = new ArrayList<>();
            for (int meta = 0; meta < 16; meta++) {
                Variant base = material(symbols.get(meta / 8));
                variants.add(new Variant(base.side(), base.top(), base.bottom(), base.argb(), meta));
            }
            return new Definition(Shape.SPIKES, List.copyOf(variants));
        }
        if (path.startsWith("rail_")) {
            String suffix = path.substring(5).toUpperCase(Locale.ROOT);
            if (path.equals("rail_road")) return rails("RAIL_ROAD_STRIPE", "RAIL_ROAD_REFLECTOR", true);
            if (suffix.startsWith("BOOSTER_") || suffix.startsWith("DETECTOR_")) {
                String prefix = suffix.substring(0, suffix.indexOf('_'));
                String material = suffix.substring(suffix.indexOf('_') + 1);
                return rails("RAIL_" + suffix, "RAIL_" + prefix + "_ACTIVE_" + material, true);
            }
            return rails("RAIL_STRAIGHT_" + suffix, "RAIL_TURNED_" + suffix, false);
        }
        if (path.startsWith("fluid_")) {
            String fluid = switch (path) {
                case "fluid_gas_natural" -> "gas_natural_gas";
                case "fluid_oil_extraheavy" -> "liquid_extra_heavy_oil";
                case "fluid_oil_heavy" -> "liquid_heavy_oil";
                case "fluid_oil_medium" -> "liquid_medium_oil";
                case "fluid_oil_light" -> "liquid_light_oil";
                case "fluid_water_geothermal" -> "watergeothermal";
                default -> throw new IllegalArgumentException(path);
            };
            var texture = ResourceLocation.fromNamespaceAndPath("gt6modern", "block/legacy/standalone/fluids/" + fluid);
            return new Definition(Shape.FLUID, List.of(new Variant(texture, texture, texture, -1)));
        }
        return switch (path) {
            case "asphalt", "concrete", "concrete_reinforced" -> single(Shape.CUBE, path.toUpperCase(Locale.ROOT));
            case "cfoam" -> single(Shape.CUBE, "CFOAM_HARDENED");
            case "cfoam_fresh" -> single(Shape.CUBE, "CFOAM_FRESH");
            case "glass", "glass_glow" -> single(Shape.CUBE, "GLASS_CLEAR");
            case "crystalores" -> array(Shape.CUBE, "CRYSTAL_ORES");
            case "rockores" -> array(Shape.CUBE, "ROCK_ORES");
            case "vanillaores_a" -> array(Shape.CUBE, "VANILLA_ORES_A");
            case "diggable" -> array(Shape.CUBE, "DIGGABLES");
            case "sands" -> array(Shape.CUBE, "SANDS");
            case "flower_a" -> array(Shape.CROSS, "FLOWERS_A");
            case "flower_b" -> array(Shape.CROSS, "FLOWERS_B");
            case "leaves" -> array(Shape.LEAVES, "LEAVES_AB");
            case "leaves_cd" -> array(Shape.LEAVES, "LEAVES_CD");
            case "sapling" -> array(Shape.CROSS, "SAPLINGS_AB");
            case "sapling_cd" -> array(Shape.CROSS, "SAPLINGS_CD");
            case "lilypad_glowtus" -> array(Shape.LILYPAD, "GLOWTUS");
            case "longdistpipe_01" -> array(Shape.CUBE, "LONG_DIST_PIPES_01");
            case "longdistwire_01" -> array(Shape.CUBE, "LONG_DIST_WIRES_01");
            case "grass" -> grass();
            case "paths" -> paths();
            case "ocean", "river", "river_adv", "swamp" -> new Definition(Shape.FLUID,
                List.of(new Variant(ResourceLocation.withDefaultNamespace("block/water_flow"),
                    ResourceLocation.withDefaultNamespace("block/water_still"),
                    ResourceLocation.withDefaultNamespace("block/water_still"), -1)));
            default -> throw new IllegalArgumentException("Unmapped standalone block source: " + path);
        };
    }

    private static Definition rails(String primary, String secondary, boolean powered) {
        List<Variant> variants = new ArrayList<>();
        for (int meta = 0; meta < (powered ? 14 : 10); meta++) {
            if (powered && (meta == 6 || meta == 7)) continue;
            ResourceLocation texture = texture((powered ? (meta & 8) != 0 : meta >= 6) ? secondary : primary);
            variants.add(new Variant(texture, texture, texture, -1, meta));
        }
        return new Definition(Shape.RAIL, List.copyOf(variants));
    }

    private static Definition paths() {
        List<Variant> variants = new ArrayList<>();
        for (int meta = 0; meta < 12; meta++) {
            // Textures.DIRTS defaults to PATH_TOP without the optional Aether/BoP/EB mods.
            ResourceLocation soil = meta == 0 ? ResourceLocation.withDefaultNamespace("block/dirt") : texture("PATH_TOP");
            variants.add(new Variant(soil, texture("PATH_TOP"), soil, -1, meta));
        }
        return new Definition(Shape.PATH, List.copyOf(variants));
    }

    private static Definition grass() {
        List<Variant> variants = new ArrayList<>();
        for (int i = 0; i < 16; i++) variants.add(new Variant(texture(ARRAYS.get("GRASSES_SIDE").get(i)),
            texture(ARRAYS.get("GRASSES_TOP").get(i)), ResourceLocation.withDefaultNamespace("block/dirt"), -1));
        return new Definition(Shape.CUBE, List.copyOf(variants));
    }

    private static Definition paired(String name) {
        List<String> values = ARRAYS.get(name);
        List<Variant> variants = new ArrayList<>();
        for (int i = 0; i < values.size(); i += 2)
            variants.add(new Variant(texture(values.get(i + 1)), texture(values.get(i)), texture(values.get(i)), -1));
        return new Definition(Shape.AXIS, List.copyOf(variants));
    }

    private static Definition array(Shape shape, String name) {
        return new Definition(shape, ARRAYS.get(name).stream().map(StandaloneBlockVisuals::icon).toList());
    }

    private static Definition single(Shape shape, String name) {
        return new Definition(shape, List.of(icon(name)));
    }

    private static Variant icon(String name) {
        ResourceLocation texture = texture(name);
        return new Variant(texture, texture, texture, -1);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", "block/legacy/standalone/iconsets/" + name.toLowerCase(Locale.ROOT));
    }

    private static Variant material(String symbol) {
        var id = MATERIALS.resolveLegacySymbol("MT." + symbol).orElseThrow(() ->
            new IllegalArgumentException("Unknown standalone source material: MT." + symbol));
        var appearance = CompleteMaterialAppearance.require(id.id());
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("gt6modern",
            "block/material_family/" + appearance.textureSet().toLowerCase(Locale.ROOT) + "/blocksolid");
        return new Variant(texture, texture, texture, appearance.argb());
    }
}
