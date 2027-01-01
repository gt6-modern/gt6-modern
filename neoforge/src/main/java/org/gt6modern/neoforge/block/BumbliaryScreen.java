// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Minimal placeholder presentation of the 36-slot Bumbliary GUI. The legacy
 * {@code machines/Bumbliary.png} background is a provenance follow-up.
 */
public final class BumbliaryScreen extends AbstractContainerScreen<BumbliaryMenu> {

    public BumbliaryScreen(BumbliaryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 244;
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
        graphics.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 80, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 162, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.life", menu.lifeTicks()),
            8, 172, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.breeding", menu.breedingCountDown()),
            8, 182, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.offspring", menu.offspringCount()),
            8, 192, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.temperature", menu.temperatureKelvin()),
            8, 202, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.humidity", menu.humidityPercent()),
            8, 212, 0x404040, false);
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.sky", Component.translatable(menu.skyExposed()
                ? "gui.gt6modern.bumbliary.sky.open"
                : "gui.gt6modern.bumbliary.sky.sheltered")),
            8, 222, 0x404040, false);
        String statusKey = menu.queenActive()
            ? "gui.gt6modern.bumbliary.status.queen"
            : menu.passiveRunning()
                ? "gui.gt6modern.bumbliary.status.breeding"
                : "gui.gt6modern.bumbliary.status.idle";
        graphics.drawString(font, Component.translatable(
            "gui.gt6modern.bumbliary.status", Component.translatable(statusKey)),
            8, 232, 0x404040, false);
    }
}
