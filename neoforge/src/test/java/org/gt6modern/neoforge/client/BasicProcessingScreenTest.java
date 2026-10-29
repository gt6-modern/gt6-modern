// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.junit.jupiter.api.Test;
class BasicProcessingScreenTest {
    @Test void genericScreenContainsEverySlotWithoutOverlappingStorageRoles(){
        var inventory=new Inventory(null);
        var menu=new BasicProcessingMenu(1,inventory);
        var screen=new BasicProcessingScreen(menu,inventory,Component.literal("layout fixture"));
        assertSame(menu,screen.getMenu());
        assertTrue(screen.getXSize()<=320&&screen.getYSize()<=240,"minimum scaled window fits screen");
        assertEquals(BasicProcessingScreen.WIDTH,screen.getXSize());
        assertEquals(BasicProcessingScreen.HEIGHT,screen.getYSize());
        for(var slot:menu.slots){
            assertTrue(slot.x>=0&&slot.x+16<=screen.getXSize());
            assertTrue(slot.y>=0&&slot.y+16<=screen.getYSize());
            for(var other:menu.slots)if(slot!=other)
                assertTrue(slot.x+16<=other.x||other.x+16<=slot.x||slot.y+16<=other.y||other.y+16<=slot.y,"overlapping slots");
        }
    }
    @Test @SuppressWarnings("unchecked")
    void clientRegistrationCreatesTheGenericScreenForTheRegisteredMenu() throws Exception {
        var screens=new java.util.HashMap<net.minecraft.world.inventory.MenuType<?>,net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?,?>>();
        var event=new net.neoforged.neoforge.client.event.RegisterMenuScreensEvent(screens);
        var hook=Gt6Client.class.getDeclaredMethod("registerScreens",event.getClass());hook.setAccessible(true);hook.invoke(null,event);
        var factory=(net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<BasicProcessingMenu,BasicProcessingScreen>)screens.get(org.gt6modern.neoforge.registration.Gt6Menus.BASIC_PROCESSING.get());
        assertNotNull(factory);
        var inventory=new Inventory(null);var menu=org.gt6modern.neoforge.registration.Gt6Menus.BASIC_PROCESSING.get().create(7,inventory);
        assertSame(menu,factory.create(menu,inventory,Component.literal("registered screen fixture")).getMenu());
    }
}
