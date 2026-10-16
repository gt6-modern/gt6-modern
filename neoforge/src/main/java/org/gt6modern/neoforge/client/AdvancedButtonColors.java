// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.AdvancedButtonBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Tint only the generated fallback's colored layers. Dynamic quads use tint index -1. */
public final class AdvancedButtonColors {
    private static final ResourceLocation ID = ResourceLocation.parse("gt6modern:machine/placeable/32711");
    private AdvancedButtonColors() { }
    public static void bootstrap(IEventBus bus) {
        bus.addListener(AdvancedButtonColors::blocks);
        bus.addListener(AdvancedButtonColors::items);
    }
    private static void blocks(RegisterColorHandlersEvent.Block event) {
        var holder = Gt6Blocks.machineBlocks().get(ID);
        if (holder != null && holder.get() instanceof AdvancedButtonBlock block) {
            int color = CompleteMaterialAppearance.require(MaterialId.parse(block.entry().materialId())).argb();
            event.register((state, level, pos, tint) -> tint == 0 ? color : -1, block);
        }
    }
    private static void items(RegisterColorHandlersEvent.Item event) {
        var holder = Gt6Blocks.machineBlocks().get(ID);
        if (holder != null && holder.get() instanceof AdvancedButtonBlock block) {
            int color = CompleteMaterialAppearance.require(MaterialId.parse(block.entry().materialId())).argb();
            event.register((stack, tint) -> tint == 0 ? color : -1, block.asItem());
        }
    }
}
