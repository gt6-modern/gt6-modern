// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

public final class ToolBasinBlockEntity extends ToolMoldBlockEntity {
    public ToolBasinBlockEntity(BlockPos pos, BlockState state) { super(Gt6BlockEntities.TOOL_BASIN.get(), pos, state); }
    @Override protected String recipeForm() { return "block_solid"; }
    @Override public long requiredMaterialUnits() { return org.gt6modern.core.recipe.rule.RuleMaterialProfiles.formAmount("block_solid").units(); }
    @Override public boolean isMoldInputSide(Direction side) { return side == Direction.UP; }
}
