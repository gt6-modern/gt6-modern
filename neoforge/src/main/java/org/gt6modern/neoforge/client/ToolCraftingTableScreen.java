// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

/** Slot-aligned presentation; no client-owned recipe or inventory mutations. */
public final class ToolCraftingTableScreen extends AbstractContainerScreen<ToolCraftingTableMenu> {
    public ToolCraftingTableScreen(ToolCraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = menu.storageView() ? 186 : 176;
        inventoryLabelY = menu.storageView() ? 94 : 84;
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffc6c6c6);
        for (var slot : menu.slots) {
            graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1,
                leftPos + slot.x + 17, topPos + slot.y + 17, 0xff373737);
            graphics.fill(leftPos + slot.x, topPos + slot.y,
                leftPos + slot.x + 16, topPos + slot.y + 16, 0xff8b8b8b);
        }
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Top source layout uses the first row for tool slots, not a title overlay.
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
}
