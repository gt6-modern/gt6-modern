// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Minimal placeholder presentation of the Bumblelyzer GUI. The legacy
 * {@code machines/Bumblelyzer.png} background is a provenance follow-up.
 */
public final class BumblelyzerScreen extends AbstractContainerScreen<BumblelyzerMenu> {

    public BumblelyzerScreen(BumblelyzerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        graphics.fill(leftPos + 4, topPos + 4, leftPos + 168, topPos + 74, 0xFF8B8B8B);
        graphics.fill(leftPos + 44, topPos + 45, leftPos + 152, topPos + 51, 0xFF555555);
        int progress = menu.scaledProgress(108);
        if (progress > 0) {
            graphics.fill(leftPos + 44, topPos + 45, leftPos + 44 + progress,
                topPos + 51, 0xFF52A74C);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x404040, false);
        Component batch = Component.translatable(
            "gui.gt6modern.bumblelyzer.batch", menu.parallelCount());
        graphics.drawString(font, batch, imageWidth - 8 - font.width(batch), 6, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.machine.progress", menu.progressTicks(), menu.durationTicks()),
            8, 54, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.basic_processing.energy", menu.storedEnergy(), "EU"),
            8, 64, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumblelyzer.honey", menu.honeyAmount(), menu.honeyCapacity()),
            8, 74, 0x404040, false);
    }
}
