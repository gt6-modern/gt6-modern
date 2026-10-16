// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.machine.ExtenderSignalAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Preserve the source's sided universal relay analog output at the vanilla consumer. */
@Mixin(ComparatorBlock.class)
public abstract class ComparatorExtenderSignalMixin {
    @Redirect(method = "getInputSignal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getAnalogOutputSignal(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"),
        require = 2, allow = 2)
    private int gt6modern$sidedUniversalAnalog(BlockState sourceState, Level level, BlockPos sourcePos,
            Level consumerLevel, BlockPos consumerPos, BlockState consumerState) {
        // FACING points from comparator toward the source, also when one solid intervenes.
        // Preserve vanilla's surrounding item-frame maximum and all non-universal calls.
        return ExtenderSignalAccess.comparatorForConsumer(sourceState, level, sourcePos,
            consumerState.getValue(DiodeBlock.FACING));
    }
}
