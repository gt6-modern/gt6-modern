// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;

/** Generic layout of the actual modern inventory; source fluid slots remain display-only. */
public final class BasicProcessingScreen extends AbstractContainerScreen<BasicProcessingMenu> {
    public static final int WIDTH=300, HEIGHT=232;
    public BasicProcessingScreen(BasicProcessingMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=WIDTH;imageHeight=HEIGHT;inventoryLabelX=69;inventoryLabelY=140;
    }
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick){
        renderBackground(graphics,mouseX,mouseY,partialTick);super.render(graphics,mouseX,mouseY,partialTick);
        if(hoveredSlot!=null&&BasicProcessingMenu.displaySlot(hoveredSlot.index)){
            var fluid=menu.displayedFluid(hoveredSlot.index-BasicProcessingMenu.ITEMS);
            if(!fluid.isEmpty())graphics.renderComponentTooltip(font,java.util.List.of(fluid.getHoverName(),
                Component.translatable("gui.gt6modern.basic_processing.fluid_amount",fluid.getAmount()),
                Component.translatable("gui.gt6modern.basic_processing.fluid_readonly")),mouseX,mouseY);
        }else renderTooltip(graphics,mouseX,mouseY);
    }
    @Override protected void renderBg(GuiGraphics graphics,float partialTick,int mouseX,int mouseY){
        graphics.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xffc6c6c6);
        for(var slot:menu.slots){graphics.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xff373737);
            graphics.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0xff8b8b8b);}
        graphics.fill(leftPos+204,topPos+108,leftPos+280,topPos+113,0xff555555);
        graphics.fill(leftPos+204,topPos+108,leftPos+204+menu.scaledProgress(76),topPos+113,0xff52a74c);
    }
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){
        super.renderLabels(graphics,mouseX,mouseY);
        label(graphics,"inputs",8,22);label(graphics,"outputs",180,22);
        if(menu.blueprintSlotIndex()>=0)graphics.drawString(font,
            Component.translatable("item.gt6modern.standalone_multi_item_random_tools_7011"),123,22,0x404040,false);
        label(graphics,"fluid_inputs",8,72);label(graphics,"fluid_outputs",120,72);
        graphics.drawString(font,Component.translatable("gui.gt6modern.machine.progress",menu.progressTicks(),menu.durationTicks()),8,106,0x404040,false);
        graphics.drawString(font,Component.translatable("gui.gt6modern.basic_processing.energy",menu.storedEnergy(),menu.energySymbol()),8,117,0x404040,false);
        graphics.drawString(font,Component.translatable("gui.gt6modern.basic_processing.status",
            Component.translatable("gui.gt6modern.basic_processing.phase."+menu.phase().name().toLowerCase(java.util.Locale.ROOT)),menu.recipeSelector()),8,128,0x404040,false);
    }
    private void label(GuiGraphics graphics,String suffix,int x,int y){graphics.drawString(font,Component.translatable("gui.gt6modern.basic_processing."+suffix),x,y,0x404040,false);}
}
