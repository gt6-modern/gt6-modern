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

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleCompoundGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualThirtySixBronzeCompoundsConserveFourBronzeUnits(GameTestHelper h) { compound(h, 0, "bronze"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualThirtySixBrassCompoundsConserveFourBrassUnits(GameTestHelper h) { compound(h, 1, "brass"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualThirtySixBismuthBronzeCompoundsConserveFourUnits(GameTestHelper h) { compound(h, 2, "bismuth_bronze"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualThirtySixArsenicCopperCompoundsConserveFourUnits(GameTestHelper h) { compound(h, 3, "arsenic_copper"); }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void actualThirtySixArsenicBronzeCompoundsConserveFourUnits(GameTestHelper h) { compound(h, 4, "arsenic_bronze"); }
    private static void compound(GameTestHelper helper, int legacyId, String material) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        // Local solid roof two blocks up: keeps the mouth (above 1) open for capture
        // but blocks sky-visible rain leaking in from other tests.
        helper.setBlock(relative.above(2), Blocks.STONE);
        BlockPos pos = helper.absolutePos(relative);
        var id = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_" + legacyId);
        ItemStack input = new ItemStack(BuiltInRegistries.ITEM.get(id), 36);
        if (input.isEmpty() || input.getMaxStackSize() < 36) {
            throw new GameTestAssertException("source Compound prerequisite: actual registered stack must hold thirty-six items");
        }
        var entity = new ItemEntity(helper.getLevel(), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, input);
        entity.setNoGravity(true);
        entity.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        helper.startSequence().thenIdle(40).thenExecute(() -> {
            var saved = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_smeltery");
            var contents = saved.getCompound("thermal").getList("contents", Tag.TAG_COMPOUND);
            if (entity.isAlive() || saved.contains("pending_input") || contents.size() != 1
                || !contents.getCompound(0).getString("material").equals("gt6modern:" + material)
                || contents.getCompound(0).getLong("amount") != 2_594_592_000L) {
                throw new GameTestAssertException("actual Compound36 material=" + material
                    + " expected=gt6modern:" + material + " entityAlive=" + entity.isAlive()
                    + " pending_input=" + saved.get("pending_input")
                    + " contents=" + contents);
            }
        }).thenSucceed();
    }
}
