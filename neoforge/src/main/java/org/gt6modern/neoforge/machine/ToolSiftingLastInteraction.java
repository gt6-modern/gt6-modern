// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Transient modern projection of GT6 PLAYER_LAST_CLICKED; never persisted or raycast. */
public final class ToolSiftingLastInteraction {
    private record Target(Level level, BlockPos pos) { }
    private static final Map<Player, Target> LAST = Collections.synchronizedMap(new WeakHashMap<>());
    private ToolSiftingLastInteraction() { }
    public static void bootstrap() {
        NeoForge.EVENT_BUS.addListener(ToolSiftingLastInteraction::rightClick);
        NeoForge.EVENT_BUS.addListener(ToolSiftingLastInteraction::leftClick);
        NeoForge.EVENT_BUS.addListener(ToolSiftingLastInteraction::rightClickItem);
    }
    private static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide) LAST.put(event.getEntity(), new Target(event.getLevel(), event.getPos().immutable()));
    }
    private static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide) LAST.put(event.getEntity(), new Target(event.getLevel(), event.getPos().immutable()));
    }
    private static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide) LAST.remove(event.getEntity());
    }
    static boolean matches(Player player, Level level, BlockPos pos) {
        return new Target(level, pos).equals(LAST.get(player));
    }
    static void mark(Player player, Level level, BlockPos pos) {
        LAST.put(player, new Target(level, pos.immutable()));
    }
}
