// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;

/** Pinned GT_Tool_* getIcon/getRGBa layers in ToolStats render-pass order. */
public final class StandaloneToolVisuals {
    public enum Channel { PRIMARY, SECONDARY, NONE }

    public record Layer(String shape, Channel channel, boolean hideWhenEmpty) {
        public ResourceLocation texture(String family, boolean overlay) {
            String path = shape.startsWith("icon:")
                ? "item/legacy/tool/iconsets/" + shape.substring(5).toLowerCase(Locale.ROOT)
                : "item/material_family/" + family.toLowerCase(Locale.ROOT) + "/" + shape.toLowerCase(Locale.ROOT);
            return ResourceLocation.fromNamespaceAndPath("gt6modern", path + (overlay ? "_overlay" : ""));
        }
    }

    public record Definition(List<Layer> layers, String primaryDefault, String secondaryDefault) {
        public MaterialId defaultMaterial(Channel channel) {
            String symbol = channel == Channel.SECONDARY ? secondaryDefault : primaryDefault;
            return MATERIALS.resolveLegacySymbol(symbol).orElseThrow(() ->
                new IllegalArgumentException("Unknown pinned tool material: " + symbol)).id();
        }
    }

    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final Layer VOID = new Layer("icon:VOID", Channel.NONE, false);

    private StandaloneToolVisuals() {
    }

    public static Definition require(String tool) {
        return switch (tool) {
            case "axe" -> handled("toolHeadAxe");
            case "double_axe" -> handled("toolHeadAxeDouble");
            case "pickaxe" -> handled("toolHeadPickaxe");
            case "construction_pick" -> handled("toolHeadConstructionPickaxe");
            case "gem_pick" -> defaults(handled("toolHeadPickaxeGem"), "MT.Diamond", "MT.WOODS.Spruce");
            case "shovel" -> handled("toolHeadShovel");
            case "spade" -> handled("toolHeadSpade");
            case "hoe" -> handled("toolHeadHoe");
            case "hardhammer" -> handled("toolHeadHammer");
            case "softhammer" -> defaults(handled("toolHeadHammer"), "MT.Rubber", "MT.WOODS.Spruce");
            case "sense" -> handled("toolHeadSense");
            case "plow" -> handled("toolHeadPlow");
            case "universalspade" -> defaults(handled("toolHeadUniversalSpade"), "MT.Steel", "MT.Steel");
            case "builderwand" -> defaults(handled("toolHeadBuilderwand"), "MT.Heliodor", "MT.WOODS.Scorched");
            case "saw" -> definition(layer("icon:HANDLE_SAW", Channel.SECONDARY), layer("toolHeadSaw", Channel.PRIMARY));
            case "sword" -> reversed("toolHeadSword", "HANDLE_SWORD");
            case "file" -> reversed("toolHeadFile", "HANDLE_FILE");
            case "chisel" -> reversed("toolHeadChisel", "HANDLE_CHISEL");
            case "screwdriver" -> reversed("toolHeadScrewdriver", "HANDLE_SCREWDRIVER");
            case "butcheryknife" -> definition(layer("icon:BUTCHERYKNIFE", Channel.PRIMARY), VOID);
            case "knife" -> definition(layer("icon:KNIFE", Channel.PRIMARY), VOID);
            case "club" -> definition(layer("icon:CLUB", Channel.PRIMARY), VOID);
            case "wrench" -> single("WRENCH");
            case "monkey_wrench" -> single("MONKEYWRENCH");
            case "crowbar" -> single("CROWBAR");
            case "wirecutter" -> single("WIRE_CUTTER");
            case "scoop" -> single("SCOOP");
            case "branchcutter" -> single("GRAFTER");
            case "plunger" -> single("PLUNGER");
            case "rolling_pin" -> single("ROLLING_PIN");
            case "bending_cylinder" -> single("BENDING_CYLINDER");
            case "bending_cylinder_small" -> single("BENDING_CYLINDER_SMALL");
            case "flint_and_tinder" -> single("FLINT_TINDER");
            case "hand_drill" -> single("HAND_DRILL");
            case "scissors" -> single("SCISSORS");
            case "pincers" -> single("PINCERS");
            case "magnifying_glass" -> defaults(single("MAGNIFYING_GLASS"), "MT.Glass", "MT.WOODS.Spruce");
            case "miningdrill_lv", "miningdrill_mv", "miningdrill_hv" -> electric("toolHeadDrill", powerUnit(tool));
            case "chainsaw_lv", "chainsaw_mv", "chainsaw_hv" -> electric("toolHeadChainsaw", powerUnit(tool));
            case "wrench_lv", "wrench_mv", "wrench_hv", "monkey_wrench_lv", "monkey_wrench_mv", "monkey_wrench_hv" -> electric("toolHeadWrench", powerUnit(tool));
            case "buzzsaw_lv" -> electric("toolHeadBuzzSaw", "HANDLE_BUZZSAW");
            case "screwdriver_lv" -> electric("toolHeadScrewdriver", "HANDLE_ELECTRIC_SCREWDRIVER");
            case "drill_lv" -> electric("icon:TIP_ELECTRIC_DRILL", "HANDLE_ELECTRIC_DRILL");
            case "mixer_lv" -> electric("icon:TIP_ELECTRIC_MIXER", "HANDLE_ELECTRIC_MIXER");
            case "trimmer_lv" -> electric("icon:TIP_ELECTRIC_TRIMMER", "HANDLE_ELECTRIC_TRIMMER");
            case "jackhammer_hv_normal", "jackhammer_hv_no_ores" -> defaults(
                definition(layer("icon:JACKHAMMER", Channel.PRIMARY), VOID), "MT.Steel", "MT.StainlessSteel");
            case "pocket_multitool" -> single("POCKET_MULTITOOL_CLOSED");
            case "pocket_knife" -> single("POCKET_MULTITOOL_KNIFE");
            case "pocket_saw" -> single("POCKET_MULTITOOL_SAW");
            case "pocket_file" -> single("POCKET_MULTITOOL_FILE");
            case "pocket_screwdriver" -> single("POCKET_MULTITOOL_SCREWDRIVER");
            case "pocket_wirecutter" -> single("POCKET_MULTITOOL_CUTTER");
            case "pocket_scissors" -> single("POCKET_MULTITOOL_SCISSORS");
            case "pocket_chisel" -> single("POCKET_MULTITOOL_CHISEL");
            case "pistol", "carbine", "rifle" -> reversed("icon:" + tool.toUpperCase(Locale.ROOT), "HANDLE_" + tool.toUpperCase(Locale.ROOT));
            default -> throw new IllegalArgumentException("Unknown pinned standalone tool: " + tool);
        };
    }

    private static String powerUnit(String tool) {
        return "POWER_UNIT_" + tool.substring(tool.lastIndexOf('_') + 1).toUpperCase(Locale.ROOT);
    }

    private static Definition handled(String head) {
        return definition(layer("stick", Channel.SECONDARY), layer(head, Channel.PRIMARY));
    }

    private static Definition reversed(String head, String handle) {
        return definition(layer(head, Channel.PRIMARY), layer("icon:" + handle, Channel.SECONDARY));
    }

    private static Definition single(String icon) {
        return definition(VOID, layer("icon:" + icon, Channel.PRIMARY));
    }

    private static Definition electric(String head, String body) {
        return defaults(definition(new Layer(head, Channel.PRIMARY, true), layer("icon:" + body, Channel.SECONDARY)),
            "MT.Steel", "MT.StainlessSteel");
    }

    private static Layer layer(String shape, Channel channel) {
        return new Layer(shape, channel, false);
    }

    private static Definition definition(Layer first, Layer second) {
        return new Definition(List.of(first, second), "MT.Steel", "MT.WOODS.Spruce");
    }

    private static Definition defaults(Definition definition, String primary, String secondary) {
        return new Definition(definition.layers(), primary, secondary);
    }
}
