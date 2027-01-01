// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Bumblelyzer screen using the pinned legacy {@code machines/Bumblelyzer.png} background.
 * The legacy panel is 176x166 with machine slots at 35/53/107,25; the status readouts
 * are placed in a matching extended panel below the player inventory. The progress
 * overlay is the legacy strip at texture U=176 (20x18, drawn at 78,24 for 20px).
 */
public final class BumblelyzerScreen extends AbstractContainerScreen<BumblelyzerMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "textures/gui/machines/bumblelyzer.png");
    private static final int LEGACY_PANEL_ROWS = 163;

    public BumblelyzerScreen(BumblelyzerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 204;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawExtendedPanel(graphics, BACKGROUND, leftPos, topPos, imageWidth, imageHeight);
        int progress = menu.scaledProgress(20);
        if (progress > 0) {
            graphics.blit(BACKGROUND, leftPos + 78, topPos + 24, 176, 0, progress, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 4, 0x404040, false);
        Component batch = Component.translatable(
            "gui.gt6modern.bumblelyzer.batch", menu.parallelCount());
        graphics.drawString(font, batch, imageWidth - 8 - font.width(batch), 4, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.machine.progress", menu.progressTicks(), menu.durationTicks()),
            8, 168, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.basic_processing.energy", menu.storedEnergy(), "EU"),
            8, 178, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumblelyzer.honey", menu.honeyAmount(), menu.honeyCapacity()),
            8, 188, 0x404040, false);
    }

    static void drawExtendedPanel(GuiGraphics graphics, ResourceLocation texture,
        int left, int top, int width, int height) {
        graphics.blit(texture, left, top, 0, 0, width, LEGACY_PANEL_ROWS);
        int extensionTop = top + LEGACY_PANEL_ROWS;
        int bottom = top + height;
        graphics.fill(left, extensionTop, left + width, bottom, 0xFFC6C6C6);
        graphics.fill(left, extensionTop, left + 3, bottom, 0xFFFFFFFF);
        graphics.fill(left + width - 3, extensionTop, left + width, bottom, 0xFF555555);
        graphics.fill(left, bottom - 3, left + width, bottom, 0xFF555555);
    }
}
