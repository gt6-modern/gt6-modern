// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

class B02LvAutocrafterBlueprintScreenTest {
    @Test @SuppressWarnings("unchecked")
    void dedicatedClientFactoryMatchesSlotLayoutAndExistingGenericScreen(){
        var screens=new HashMap<MenuType<?>,MenuScreens.ScreenConstructor<?,?>>();
        var event=new RegisterMenuScreensEvent(screens);
        try{
            var hook=Gt6Client.class.getDeclaredMethod("registerScreens",event.getClass());
            hook.setAccessible(true);hook.invoke(null,event);
        }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
        var inventory=new Inventory(null);
        var dedicated=Gt6Menus.LV_AUTOCRAFTER.get().create(7,inventory);
        var generic=Gt6Menus.BASIC_PROCESSING.get().create(8,inventory);
        var factory=(MenuScreens.ScreenConstructor<BasicProcessingMenu,BasicProcessingScreen>)screens.get(Gt6Menus.LV_AUTOCRAFTER.get());
        var genericFactory=(MenuScreens.ScreenConstructor<BasicProcessingMenu,BasicProcessingScreen>)screens.get(Gt6Menus.BASIC_PROCESSING.get());
        assertNotNull(factory);assertNotNull(genericFactory);
        var screen=factory.create(dedicated,inventory,Component.literal("admission layout fixture"));
        assertSame(dedicated,screen.getMenu());
        assertSame(generic,genericFactory.create(generic,inventory,Component.literal("generic layout fixture")).getMenu());
        assertEquals(76,dedicated.slots.size());assertEquals(75,generic.slots.size());
        assertEquals(39,dedicated.blueprintSlotIndex());assertEquals(40,dedicated.playerStart());
        assertEquals(-1,generic.blueprintSlotIndex());assertEquals(39,generic.playerStart());
        for(int i=0;i<39;i++){
            assertEquals(generic.getSlot(i).x,dedicated.getSlot(i).x);
            assertEquals(generic.getSlot(i).y,dedicated.getSlot(i).y);
        }
        for(int i=24;i<39;i++)assertTrue(BasicProcessingMenu.displaySlot(i));
        assertFalse(BasicProcessingMenu.displaySlot(39));
        for(var slot:dedicated.slots){
            assertTrue(slot.x>=0&&slot.x+16<=screen.getXSize());
            assertTrue(slot.y>=0&&slot.y+16<=screen.getYSize());
            for(var other:dedicated.slots)if(slot!=other)
                assertTrue(slot.x+16<=other.x||other.x+16<=slot.x||slot.y+16<=other.y||other.y+16<=slot.y,"overlapping slots");
        }
    }
}
