// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

/** Slot-aligned presentation; no client-owned recipe or inventory mutations. */
public final class ToolCraftingTableScreen extends AbstractContainerScreen<ToolCraftingTableMenu> {
    private Button previousResult;
    private Button nextResult;
    public ToolCraftingTableScreen(ToolCraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = menu.storageView() ? 186 : 176;
        imageWidth = menu.storageView() ? 176 : 224;
        inventoryLabelY = menu.storageView() ? 94 : 84;
    }
    @Override protected void init() {
        super.init();
        if (!menu.storageView()) {
            previousResult = selectionButton("<", "previous", ToolCraftingTableMenu.PREVIOUS_RESULT, 177);
            nextResult = selectionButton(">", "next", ToolCraftingTableMenu.NEXT_RESULT, 201);
            updateSelectionButtons();
        }
    }
    private Button selectionButton(String arrow, String label, int action, int x) {
        Component text = Component.translatable("gui.gt6modern.tool_crafting.result_selection." + label);
        return addRenderableWidget(Button.builder(Component.literal(arrow), button -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menu.resultRequest(action));
        }).bounds(leftPos + x, topPos + 28, 18, 18).tooltip(Tooltip.create(text))
            .createNarration(ignored -> text.copy()).build());
    }
    @Override protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType clickType) {
        if (!menu.storageView() && slotId == 33) {
            if (clickType == ClickType.PICKUP && mouseButton == 0 && minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, clickType);
    }
    private void updateSelectionButtons() {
        if (previousResult != null) previousResult.active = menu.matchingResultCount() > 1;
        if (nextResult != null) nextResult.active = menu.matchingResultCount() > 1;
    }
    @Override protected void containerTick() {
        super.containerTick();
        updateSelectionButtons();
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
        if (!menu.storageView()) {
            int count = menu.matchingResultCount();
            graphics.drawCenteredString(font, Component.translatable(
                "gui.gt6modern.tool_crafting.result_selection.position",
                count == 0 ? 0 : menu.selectedResultIndex() + 1, count), 198, 52, 0x404040);
        }
        // Top source layout uses the first row for tool slots, not a title overlay.
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
}
