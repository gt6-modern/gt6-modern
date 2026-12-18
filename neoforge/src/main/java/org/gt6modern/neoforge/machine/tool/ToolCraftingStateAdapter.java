// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Source crafting tags and copy-only container damage, not machine callback work. */
public final class ToolCraftingStateAdapter {
    private ToolCraftingStateAdapter() { }

    public static boolean matchesCraftingTool(ItemStack stack, String legacyToolName) {
        String form = craftingForm(stack);
        return switch (form) {
            case "hardhammer" -> "craftingToolHardHammer".equals(legacyToolName);
            case "file" -> "craftingToolFile".equals(legacyToolName);
            case "wirecutter" -> "craftingToolWireCutter".equals(legacyToolName);
            case "saw" -> "craftingToolSaw".equals(legacyToolName) || "craftingToolSawAxe".equals(legacyToolName);
            case "axe" -> "craftingToolAxe".equals(legacyToolName) || "craftingToolSawAxe".equals(legacyToolName);
            case "knife" -> "craftingToolKnife".equals(legacyToolName) || "craftingToolBlade".equals(legacyToolName);
            case "screwdriver" -> "craftingToolScrewdriver".equals(legacyToolName);
            case "wrench" -> "craftingToolWrench".equals(legacyToolName);
            case "softhammer" -> "craftingToolSoftHammer".equals(legacyToolName);
            case "scissors" -> "craftingToolScissors".equals(legacyToolName);
            case "chisel" -> "craftingToolChisel".equals(legacyToolName);
            case "bending_cylinder" -> "craftingToolBendingCylinder".equals(legacyToolName);
            case "rolling_pin" -> "craftingToolRollingPin".equals(legacyToolName);
            default -> false;
        };
    }

    public static Optional<ItemStack> prepareCraftingRemainder(ItemStack stack, RandomSource random) {
        String form = craftingForm(stack);
        if (!isCraftingForm(form)) return Optional.empty();
        var state = ToolItemStateAdapter.read(stack).orElseThrow();
        long cost = switch (form) {
            case "hardhammer", "file", "wirecutter", "chisel" -> 400;
            case "screwdriver" -> 400;
            case "rolling_pin" -> 50;
            case "wrench", "softhammer" -> 800;
            default -> 100;
        };
        var next = state.use(cost, true);
        if (next.isEmpty()) return Optional.empty();
        if (next.get().broken()) {
            int bound = switch (form) {
                case "hardhammer", "softhammer", "bending_cylinder" -> 25;
                case "file" -> 7;
                case "saw" -> 8;
                case "axe" -> 12;
                case "knife", "screwdriver" -> 5;
                case "wrench" -> 17;
                case "scissors" -> 11;
                case "rolling_pin" -> 9;
                // Source chisel head mass is 3U/2 - U/9, giving floor(4 * mass/U) + 1.
                case "chisel" -> 6;
                default -> 17;
            };
            ItemStack scrap = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.parse("gt6modern:form_scrap_gt")),
                1 + random.nextInt(bound));
            scrap.set(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get(),
                state.primaryMaterialId().toString());
            return Optional.of(scrap);
        }
        ItemStack copy = stack.copyWithCount(1);
        ToolItemStateAdapter.write(copy, next.get());
        return Optional.of(copy);
    }

    private static boolean isCraftingForm(String form) {
        return switch (form) {
            case "hardhammer", "file", "wirecutter", "saw", "axe", "knife",
                "screwdriver", "wrench", "softhammer", "scissors", "chisel", "bending_cylinder", "rolling_pin" -> true;
            default -> false;
        };
    }

    private static String craftingForm(ItemStack stack) {
        var state = ToolItemStateAdapter.read(stack);
        if (state.isEmpty() || state.get().broken() || state.get().electric()) return "";
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("gt6modern") || !id.getPath().startsWith("standalone_tool_")) return "";
        String form = id.getPath().substring("standalone_tool_".length());
        if (!state.get().mode().equals("default") && !state.get().mode().equals(form)) return "";
        try {
            org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(state.get().primaryMaterialId());
        } catch (IllegalArgumentException unresolvedPrimary) {
            return "";
        }
        return form;
    }
}

