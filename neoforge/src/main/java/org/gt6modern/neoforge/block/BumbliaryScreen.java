// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Bumbliary screen using the pinned legacy {@code machines/Bumbliary.png} background.
 * Its 9x4 machine-slot grid and player inventory match the current 36-slot Bumbliary
 * menu; status readouts are placed in a matching extended panel below. The legacy
 * advanced machine used a 20-slot layout and a separate background, which remains
 * pending the Owner layout decision and is deliberately not wired yet.
 */
public final class BumbliaryScreen extends AbstractContainerScreen<BumbliaryMenu> {
    private static final ResourceLocation BASIC_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "textures/gui/machines/bumbliary.png");

    public BumbliaryScreen(BumbliaryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 252;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawExtendedPanel(graphics, BASIC_BACKGROUND, leftPos, topPos, imageWidth, imageHeight);
    }

    private static void drawExtendedPanel(GuiGraphics graphics, ResourceLocation texture,
        int left, int top, int width, int height) {
        graphics.blit(texture, left, top, 0, 0, width, 163);
        int extensionTop = top + 163;
        int bottom = top + height;
        graphics.fill(left, extensionTop, left + width, bottom, 0xFFC6C6C6);
        graphics.fill(left, extensionTop, left + 3, bottom, 0xFFFFFFFF);
        graphics.fill(left + width - 3, extensionTop, left + width, bottom, 0xFF555555);
        graphics.fill(left, bottom - 3, left + width, bottom, 0xFF555555);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 168, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.life", menu.lifeTicks()),
            8, 178, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.breeding", menu.breedingCountDown()),
            8, 188, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.offspring", menu.offspringCount()),
            8, 198, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.temperature", menu.temperatureKelvin()),
            8, 208, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.humidity", menu.humidityPercent()),
            8, 218, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.sky", Component.translatable(menu.skyExposed()
                ? "gui.gt6modern.bumbliary.sky.open"
                : "gui.gt6modern.bumbliary.sky.sheltered")),
            8, 228, 0x404040, false);
        String statusKey = menu.queenActive()
            ? "gui.gt6modern.bumbliary.status.queen"
            : menu.passiveRunning()
                ? "gui.gt6modern.bumbliary.status.breeding"
                : "gui.gt6modern.bumbliary.status.idle";
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.status", Component.translatable(statusKey)),
            8, 238, 0x404040, false);
    }
}
