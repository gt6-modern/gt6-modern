// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.neoforge.machine.FilterInteractions;
import org.gt6modern.neoforge.machine.FilterMenu;

/** Pinned source backgrounds with render-only semantic rule and fluid displays. */
public final class FilterScreen extends AbstractContainerScreen<FilterMenu> {
    static final ResourceLocation GRID_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "textures/gui/machines/filter.png");
    static final ResourceLocation PREFIX_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "textures/gui/machines/filter_prefix.png");

    public FilterScreen(FilterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = FilterMenu.WIDTH;
        imageHeight = menu.prefixMenu() ? FilterMenu.PREFIX_HEIGHT : FilterMenu.GRID_HEIGHT;
        inventoryLabelY = imageHeight - 94;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (menu.prefixMenu()) {
            graphics.blit(PREFIX_TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        } else {
            // Exact source 6-row split: top 125px, then texture y=126 for 96px.
            graphics.blit(GRID_TEXTURE, leftPos, topPos, 0, 0, imageWidth, 125);
            graphics.blit(GRID_TEXTURE, leftPos, topPos + 125, 0, 126, imageWidth, 96);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        Component mode = Component.translatable(menu.inverted()
            ? "gui.gt6modern.filter.block_short" : "gui.gt6modern.filter.allow_short");
        graphics.drawString(font, mode, imageWidth - 8 - font.width(mode), 6, 0x404040, false);
    }

    @Override protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (menu.isGhostSlot(slot.index)) {
            Optional<FluidStack> fluid = displayFluid(slot.getItem());
            if (fluid.isPresent()) {
                FluidStack sample = fluid.get();
                IClientFluidTypeExtensions appearance = IClientFluidTypeExtensions.of(sample.getFluid());
                ResourceLocation texture = appearance.getStillTexture(sample);
                if (texture != null) {
                    var sprite = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
                    int tint = appearance.getTintColor(sample);
                    graphics.blit(slot.x, slot.y, 100, 16, 16, sprite,
                        (tint >> 16 & 255) / 255.0F, (tint >> 8 & 255) / 255.0F,
                        (tint & 255) / 255.0F, (tint >>> 24) / 255.0F);
                    return;
                }
            }
        }
        super.renderSlot(graphics, slot);
    }

    @Override protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot != null && menu.isGhostSlot(hoveredSlot.index)) {
            List<Component> lines = new ArrayList<>();
            ItemStack display = hoveredSlot.getItem();
            Optional<FluidStack> fluid = displayFluid(display);
            if (fluid.isPresent()) {
                lines.add(fluid.get().getHoverName());
            } else if (!display.isEmpty()) {
                lines.addAll(getTooltipFromContainerItem(display));
            }
            lines.add(Component.translatable(ruleKey(display)));
            addStatus(lines);
            lines.add(Component.translatable(menu.prefixMenu()
                ? "gui.gt6modern.filter.prefix_hint" : "gui.gt6modern.filter.ghost_hint"));
            graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            return;
        }
        if (mouseX >= leftPos + 6 && mouseX < leftPos + imageWidth - 6
            && mouseY >= topPos + 3 && mouseY < topPos + 16) {
            List<Component> lines = new ArrayList<>();
            addStatus(lines);
            if (!menu.prefixMenu()) lines.add(Component.translatable("gui.gt6modern.filter.shift_hint"));
            FilterInteractions.appendTooltips(lines);
            graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private void addStatus(List<Component> lines) {
        lines.add(FilterInteractions.mode(menu.inverted()));
        lines.add(Component.translatable("gui.gt6modern.filter.profile."
            + menu.profile().name().toLowerCase(Locale.ROOT)));
        lines.add(FilterInteractions.facings(menu.front(), menu.second()));
        if (menu.prefixMenu()) {
            String prefix = marker(menu.getSlot(0).getItem()).getString("prefix");
            lines.add(prefix.isEmpty() ? Component.translatable("gui.gt6modern.filter.prefix_unset")
                : prefixStatus(prefix));
        }
    }

    static Component prefixStatus(String prefix) {
        if (!org.gt6modern.neoforge.machine.FilterPrefixResolver.validPrefix(prefix)) {
            return Component.translatable("gui.gt6modern.filter.prefix_unset");
        }
        return Component.translatable("gui.gt6modern.filter.prefix",
            Component.translatable("form.gt6modern." + prefix,
                Component.translatable("gui.gt6modern.filter.any_material")));
    }

    static CompoundTag marker(ItemStack display) {
        return display.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag().getCompound(FilterMenu.DISPLAY_TAG);
    }

    static Optional<FluidStack> displayFluid(ItemStack display) {
        CompoundTag marker = marker(display);
        if (!marker.getString("mode").equals("FLUID")) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(marker.getString("fluid"));
        if (id == null) return Optional.empty();
        return BuiltInRegistries.FLUID.getOptional(id)
            .map(fluid -> new FluidStack(fluid, 1000)).filter(fluid -> !fluid.isEmpty());
    }

    static String ruleKey(ItemStack display) {
        String mode = marker(display).getString("mode");
        return "gui.gt6modern.filter.rule." + switch (mode) {
            case "EXACT" -> "exact";
            case "RELAXED" -> "relaxed";
            case "WILDCARD" -> "wildcard";
            case "FLUID" -> "fluid";
            case "PREFIX" -> "prefix";
            default -> "empty";
        };
    }
}
