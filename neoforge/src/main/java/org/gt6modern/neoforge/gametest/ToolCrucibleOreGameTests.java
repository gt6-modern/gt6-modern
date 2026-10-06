// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleOreGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualRawIronInputBecomesThreeUnitsOfCrushedHematite(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        // Local solid shelter two blocks above the crucible blocks rain sky access while
        // leaving the crucible mouth at relative.above() open.
        helper.setBlock(relative.above(2), Blocks.STONE);
        BlockPos pos = helper.absolutePos(relative);
        ItemStack raw = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:form_ore_raw")));
        raw.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:iron");
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, raw);
        entity.setNoGravity(true);
        entity.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        helper.startSequence().thenIdle(40).thenExecute(() -> {
            var blockEntity = helper.getLevel().getBlockEntity(pos);
            var state = blockEntity.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery");
            var contents = state.getCompound("thermal").getList("contents", Tag.TAG_COMPOUND);
            if (entity.isAlive() || state.contains("pending_input") || contents.size() != 1
                || !contents.getCompound(0).getString("material").equals("gt6modern:hematite")
                || contents.getCompound(0).getLong("amount") != 1_945_944_000L) {
                throw new GameTestAssertException("actual raw iron conversion: input=" + raw
                    + ", item=" + BuiltInRegistries.ITEM.getKey(raw.getItem()) + ", class=" + raw.getItem().getClass().getName()
                    + ", entityAlive=" + entity.isAlive() + ", stored=" + state);
            }
        }).thenSucceed();
    }
}
