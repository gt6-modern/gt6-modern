// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.gt6modern.neoforge.machine.CrusherMenu;

/**
 * GT6-style presentation of the two slots and synchronized progress, using the
 * imported legacy Crusher GUI background (CC0, see ASSET_PROVENANCE.md). The
 * layout mirrors gregapi ContainerClientBasicMachine: 176x166 background,
 * 1-in/1-out slots at (53,25)/(107,25), rightward 20x18 progress bar at
 * (78,24) sourced from (176,0).
 */
public final class CrusherScreen extends AbstractContainerScreen<CrusherMenu> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "textures/gui/machines/crusher.png");
    private static final int PROGRESS_X = 78;
    private static final int PROGRESS_Y = 24;
    private static final int PROGRESS_SRC_X = 176;
    private static final int PROGRESS_SRC_Y = 0;
    private static final int PROGRESS_HEIGHT = 18;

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
        int progress = menu.scaledProgress(20);
        if (progress > 0) {
            graphics.blit(
                TEXTURE,
                leftPos + PROGRESS_X,
                topPos + PROGRESS_Y,
                PROGRESS_SRC_X,
                PROGRESS_SRC_Y,
                progress,
                PROGRESS_HEIGHT
            );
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
