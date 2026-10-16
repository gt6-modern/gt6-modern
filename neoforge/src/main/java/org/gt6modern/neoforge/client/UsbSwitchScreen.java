// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.gt6modern.neoforge.machine.UsbSwitchMenu;
/** Source GUI background, ordinary physical slots; selector mode is read-only. */
public final class UsbSwitchScreen extends AbstractContainerScreen<UsbSwitchMenu> {
    public UsbSwitchScreen(UsbSwitchMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        graphics.blit(ResourceLocation.fromNamespaceAndPath("gt6modern", "textures/gui/machines/"+(menu.drive()?"hdd_switch":"usb_switch")+".png"),
            leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        // USB top row starts at y=8: do not paint a title over its physical slots.
        if (menu.drive()) graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
        renderBackground(graphics,x,y,partial); super.render(graphics,x,y,partial); renderTooltip(graphics,x,y);
    }
}
