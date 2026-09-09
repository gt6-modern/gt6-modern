// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** BlockTreeLeavesAB position rainbow and inventory ten-tick rainbow, CS.RAINBOW_ARRAY. */
public final class TreePlantColors {
    private static final int[] RAINBOW = {
        0xff0000, 0xff4000, 0xff8000, 0xffc000, 0xffff00, 0xc0ff00,
        0x80ff00, 0x40ff00, 0x00ff00, 0x00ff40, 0x00ff80, 0x00ffc0,
        0x00ffff, 0x00c0ff, 0x0080ff, 0x0040ff, 0x0000ff, 0x4000ff,
        0x8000ff, 0xc000ff, 0xff00ff, 0xff00c0, 0xff0080, 0xff0040
    };
    private TreePlantColors() { }
    public static void bootstrap(IEventBus bus) {
        bus.addListener(TreePlantColors::blocks); bus.addListener(TreePlantColors::items);
    }
    private static void blocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> 0xff000000 | RAINBOW[pos == null ? 0
            : (int) ((Math.abs((long) pos.getX()) + Math.abs((long) pos.getY()) + Math.abs((long) pos.getZ())) % RAINBOW.length)],
            Gt6Blocks.decorBlock(OverworldTrees.Species.RAINBOWOOD.leavesBlock()));
    }
    private static void items(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> 0xff000000 | RAINBOW[(int) ((net.minecraft.Util.getMillis() / 500) % RAINBOW.length)],
            Gt6Blocks.decorBlock(OverworldTrees.Species.RAINBOWOOD.leavesBlock()));
    }
}
