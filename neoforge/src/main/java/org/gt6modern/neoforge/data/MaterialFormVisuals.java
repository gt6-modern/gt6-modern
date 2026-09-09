// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.content.FormCatalogEntry;

/** Exact OP texture aliases plus the explicit D141 external-prefix adaptations. */
public final class MaterialFormVisuals {
    private MaterialFormVisuals() {
    }

    public static boolean volume(FormCatalogEntry form, boolean block) {
        String legacy = form.legacyId();
        return block || legacy.startsWith("wireGt") || legacy.startsWith("cableGt")
            || legacy.startsWith("pipe") || legacy.equals("frameGt") || legacy.equals("fence")
            || java.util.Set.of("casingMachine", "casingMachineDouble", "casingMachineQuadruple", "casingMachineDense").contains(legacy);
    }

    public static Map<String, ResourceLocation> textures(FormCatalogEntry form, String family, boolean block) {
        String shape = shape(form);
        Map<String, ResourceLocation> textures = new LinkedHashMap<>();
        if (shape.startsWith("minecraft:")) {
            ResourceLocation texture = ResourceLocation.parse(shape);
            textures.put(block ? "base" : "layer0", texture);
            textures.put("particle", texture);
            if (block && (form.legacyId().equals("log") || form.legacyId().equals("beam")))
                textures.put("end", ResourceLocation.withDefaultNamespace("block/oak_log_top"));
            return textures;
        }
        String kind = block ? "block" : "item";
        String path = kind + "/material_family/" + family.toLowerCase(Locale.ROOT)
            + "/" + shape.toLowerCase(Locale.ROOT);
        if (!exists(path)) {
            // Some actual GT shape families are 3D block templates even when
            // the current catalog container is an item (wire, pipe, frame).
            path = "block/material_family/" + family.toLowerCase(Locale.ROOT)
                + "/" + shape.toLowerCase(Locale.ROOT);
        }
        if (!exists(path)) {
            path = "item/material_family/" + family.toLowerCase(Locale.ROOT)
                + "/" + shape.toLowerCase(Locale.ROOT);
        }
        if (!exists(path)) throw new IllegalArgumentException("Missing material-form texture: " + form.path() + "/" + path);
        ResourceLocation base = ResourceLocation.fromNamespaceAndPath("gt6modern", path);
        textures.put(block ? "base" : "layer0", base);
        if (exists(path + "_overlay")) {
            textures.put(block ? "overlay" : "layer1",
                ResourceLocation.fromNamespaceAndPath("gt6modern", path + "_overlay"));
        }
        textures.put("particle", base);
        if (block && host(form) != null) textures.put("host", host(form));
        if (block && form.legacyId().startsWith("pipe")) {
            String root = "block/material_family/" + family.toLowerCase(Locale.ROOT) + "/";
            textures.put("side", ResourceLocation.fromNamespaceAndPath("gt6modern", root + "pipeside"));
            textures.put("side_overlay", ResourceLocation.fromNamespaceAndPath("gt6modern", root + "pipeside_overlay"));
            if (form.legacyId().startsWith("pipeRestrictive")) textures.put("restrictor",
                ResourceLocation.fromNamespaceAndPath("gt6modern", "block/legacy/standalone/iconsets/pipe_restrictor"));
        }
        if (block && form.legacyId().startsWith("cableGt")) {
            String insulation = switch (form.legacyId()) {
                case "cableGt01" -> "tiny"; case "cableGt02" -> "small";
                case "cableGt04" -> "medium"; case "cableGt08" -> "large";
                default -> "huge";
            };
            textures.put("insulation", ResourceLocation.fromNamespaceAndPath("gt6modern",
                "block/legacy/standalone/iconsets/insulation_full"));
            textures.put("insulation_end", ResourceLocation.fromNamespaceAndPath("gt6modern",
                "block/legacy/standalone/iconsets/insulation_" + insulation));
        }
        return textures;
    }

    public static ResourceLocation host(FormCatalogEntry form) {
        if (form.legacyId().startsWith("crateGt")) return ResourceLocation.parse(
            "gt6modern:block/legacy/standalone/iconsets/crate");
        String shape = shape(form);
        if (!java.util.Set.of("ore", "oreDust", "oreDense", "oreSmall", "oreBedrock").contains(shape)) return null;
        String legacy = form.legacyId();
        String nativeStone = switch (legacy) {
            case "oreBlackgranite" -> "granite.black";
            case "oreRedgranite" -> "granite.red";
            case "oreVanillagranite" -> "granite";
            case "oreLightprismarine" -> "prismarine.light";
            case "oreDarkprismarine" -> "prismarine.dark";
            case "oreAndesite", "oreDiorite", "oreKomatiite", "oreBasalt", "oreMarble", "oreLimestone",
                 "oreShale", "oreSlate", "oreGreenschist", "oreBlueschist", "oreKimberlite", "oreQuartzite"
                -> legacy.substring(3).toLowerCase(Locale.ROOT);
            default -> null;
        };
        if (nativeStone != null) return ResourceLocation.fromNamespaceAndPath("gt6modern",
            "block/legacy/stone_hosts/gt.stone." + nativeStone + "/stone");
        if (legacy.equals("oreMud")) return ResourceLocation.fromNamespaceAndPath("gt6modern",
            "block/legacy/standalone/iconsets/mud");
        String vanilla = switch (legacy) {
            case "oreGravel" -> "gravel";
            case "oreSand", "oreStrangesand" -> "sand";
            case "oreRedSand" -> "red_sand";
            case "oreSandstone" -> "sandstone";
            case "oreNetherrack", "oreNether" -> "netherrack";
            case "oreEndstone", "oreEnd" -> "end_stone";
            case "oreBedrock" -> "bedrock";
            case "oreDeepslate" -> "deepslate";
            case "oreBlackstone" -> "blackstone";
            // D141: external planet/stone hosts have no GT-owned image. The
            // neutral stone host is an explicit adaptation, not an exact import.
            default -> "stone";
        };
        return ResourceLocation.withDefaultNamespace("block/" + vanilla);
    }

    public static String shape(FormCatalogEntry form) {
        String legacy = form.legacyId();
        // OP.java:133: this processing tag is not a hosted-ore texture alias.
        if (legacy.equals("oreRaw")) return "oreRaw";
        // OP.java:55-125 carries explicit texture aliases for hosted ores.
        if (form.legacyTags().contains("STANDARD_ORE")) return "ore";
        if (form.legacyTags().contains("DUST_ORE")) return "oreDust";
        if (form.legacyTags().contains("DENSE_ORE")) return "oreDense";
        if (legacy.startsWith("crateGt64")) return legacy.replace("crateGt64", "crateGt");
        if (legacy.startsWith("wireGt")) return "wire";
        if (legacy.startsWith("cableGt")) return "wire";
        if (legacy.startsWith("pipeRestrictive")) return legacy.replace("pipeRestrictive", "pipe");
        return switch (legacy) {
            case "dustImpure", "dustPure", "dustRefined" -> "dust";
            // D141: external prefixes have no GT materialicon. Keep each
            // identity and material tint, with the closest semantic shape.
            case "chunk", "clump", "cluster", "pebbles", "rubble", "rawOreChunk", "gemOre" -> "oreRaw";
            case "dirtyGravel" -> "crushed";
            case "cleanGravel", "reduced" -> "crushedPurified";
            case "crystal", "crystalPure", "crystalline", "gemPolished", "gemRaw", "gemUncut" -> "gem";
            case "compressed" -> "blockDust";
            case "plateSteamcraft", "sheetGt" -> "plate";
            case "arrow" -> "arrowGtWood";
            case "armorHelmet" -> "minecraft:item/iron_helmet";
            case "armorLeggings" -> "minecraft:item/iron_leggings";
            case "armorBoots" -> "minecraft:item/iron_boots";
            case "armor", "armorChestplate" -> "minecraft:item/iron_chestplate";
            case "toolAxe" -> "minecraft:item/iron_axe";
            case "toolHoe" -> "minecraft:item/iron_hoe";
            case "toolShears" -> "minecraft:item/shears";
            case "toolShovel" -> "minecraft:item/iron_shovel";
            case "toolSword" -> "minecraft:item/iron_sword";
            case "tool", "toolPickaxe", "craftingTool" -> "minecraft:item/iron_pickaxe";
            case "bottle" -> "minecraft:item/glass_bottle";
            case "bucket" -> "minecraft:item/bucket";
            case "capsule", "cell", "capcellcon" -> "minecraft:item/potion";
            case "battery", "batterySingleuse" -> "minecraft:item/redstone";
            case "book" -> "minecraft:item/book";
            case "paper" -> "minecraft:item/paper";
            case "record" -> "minecraft:item/music_disc_13";
            case "dye", "dyeCeramic", "dyeMixable" -> "minecraft:item/white_dye";
            case "blockGlass", "paneGlass", "glass" -> "minecraft:block/glass";
            case "blockWool" -> "minecraft:block/white_wool";
            case "blockBamboo" -> "minecraft:block/bamboo_block";
            case "beam", "log" -> "minecraft:block/oak_log";
            case "plank", "fence" -> "minecraft:block/oak_planks";
            case "tree", "treeSapling" -> "minecraft:block/oak_sapling";
            case "treeLeaves", "oreberry", "orebush" -> "minecraft:block/oak_leaves";
            case "stoneBricks" -> "minecraft:block/stone_bricks";
            case "stoneChiseled" -> "minecraft:block/chiseled_stone_bricks";
            case "stoneCracked" -> "minecraft:block/cracked_stone_bricks";
            case "stoneMossyBricks" -> "minecraft:block/mossy_stone_bricks";
            case "stoneMossy" -> "minecraft:block/mossy_cobblestone";
            case "cobblestone", "stoneCobble", "compressedCobblestone" -> "minecraft:block/cobblestone";
            case "stainedClay" -> "minecraft:block/terracotta";
            case "compressedDirt" -> "minecraft:block/dirt";
            case "compressedGravel" -> "minecraft:block/gravel";
            case "compressedSand" -> "minecraft:block/sand";
            case "stoneSmooth", "stonePolished" -> "minecraft:block/smooth_stone";
            case "stone", "rock", "stair", "slab", "compressedStone" -> "minecraft:block/stone";
            case "block", "block_" -> "blockSolid";
            case "oreNormal" -> "ore";
            case "orePoor" -> "oreSmall";
            case "oreRich" -> "oreDense";
            case "pipe" -> "pipeMedium";
            case "scrap", "scraps", "craft", "crafting", "item", "item_" -> "scrapGt";
            case "circuit", "computer" -> "minecraft:item/comparator";
            default -> legacy;
        };
    }

    private static boolean exists(String texture) {
        return MaterialFormVisuals.class.getResource("/assets/gt6modern/textures/" + texture + ".png") != null;
    }
}
