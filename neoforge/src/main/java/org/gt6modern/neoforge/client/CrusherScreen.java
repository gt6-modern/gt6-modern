// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.gt6modern.neoforge.machine.CrusherMenu;

/** Minimal vanilla-textured presentation of the two slots and synchronized progress. */
public final class CrusherScreen extends AbstractContainerScreen<CrusherMenu> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");

    public CrusherScreen(CrusherMenu menu, Inventory inventory, Component title) {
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
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int progress = menu.scaledProgress(24);
        if (progress > 0) {
            graphics.blit(TEXTURE, leftPos + 79, topPos + 34, 176, 14, progress + 1, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(
            font,
            Component.translatable(
                "gui.gt6modern.machine.progress",
                menu.progressTicks(),
                menu.durationTicks()
            ),
            56,
            60,
            0x404040,
            false
        );
        graphics.drawString(
            font,
            Component.translatable(
                "gui.gt6modern.machine.kinetic_stored",
                menu.storedKineticUnits()
            ),
            56,
            70,
            0x404040,
            false
        );
    }
}
