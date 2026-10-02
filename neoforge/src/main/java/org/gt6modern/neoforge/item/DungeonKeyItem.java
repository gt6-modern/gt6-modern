// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;

/**
 * A dungeon key (P12-G08 S7, GAP-11 lock half, D-5; legacy
 * {@code Behavior_Key}): the binding key id lives in the item's namespaced
 * {@code gt.key} custom data ({@link DataComponents#CUSTOM_DATA}), mirroring
 * the legacy {@code NBT_KEY = "gt.key"} tag. A blank key has no id until it
 * first binds to (or mints into) a lock.
 */
public class DungeonKeyItem extends Item {
    /** Legacy {@code NBT_KEY}; 0 / absent is the blank state. */
    public static final String TAG_KEY = "gt.key";

    public DungeonKeyItem(Properties properties) {
        super(properties);
    }

    public static long getKeyId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        CompoundTag tag = data.copyTag();
        return tag.contains(TAG_KEY) ? tag.getLong(TAG_KEY) : 0;
    }

    public static void setKeyId(ItemStack stack, long id) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag();
        tag.putLong(TAG_KEY, id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Legacy {@code IL.KEYS[...].getWithNameAndNBT(1, "Key #N", NBT_KEY, id)}. */
    public static ItemStack createStack(Item item, long keyId, String name) {
        ItemStack stack = new ItemStack(item);
        setKeyId(stack, keyId);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
        List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Can open certain regular Locks")
            .withStyle(ChatFormatting.GRAY));
        long id = getKeyId(stack);
        tooltip.add(Component.literal(id != 0 ? "Key ID: " + id : "*BLANK*")
            .withStyle(ChatFormatting.GRAY));
    }
}
