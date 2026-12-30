// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.junit.jupiter.api.Test;

class ConstructionFoamSprayItemTest {
    @Test void remainingUsesAndSingleStackRestrictionStayClientTranslatable() {
        ItemStack stack=new ItemStack(BuiltInRegistries.ITEM.get(ConstructionFoamSprayState.id(1100)));
        var lines=new ArrayList<Component>();
        stack.getItem().appendHoverText(stack,Item.TooltipContext.EMPTY,lines,TooltipFlag.NORMAL);
        assertEquals(2,lines.size());
        var uses=assertInstanceOf(TranslatableContents.class,lines.get(0).getContents());
        assertEquals("tooltip.gt6modern.foam_spray.uses",uses.getKey());assertArrayEquals(new Object[]{256},uses.getArgs());
        assertEquals("tooltip.gt6modern.foam_spray.single",assertInstanceOf(TranslatableContents.class,lines.get(1).getContents()).getKey());
        lines.clear();var used=ConstructionFoamSprayState.afterUse(stack);
        used.getItem().appendHoverText(used,Item.TooltipContext.EMPTY,lines,TooltipFlag.NORMAL);
        assertArrayEquals(new Object[]{255},assertInstanceOf(TranslatableContents.class,lines.get(0).getContents()).getArgs());
    }
}
