// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialCatalog;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleAcidWorldGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void restoredActualAcidContentDestroysNonAcidProofCrucibleInWorld(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        String id = "gt6modern:machine/tool_machine/1000";
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
        BlockPos pos = helper.absolutePos(relative);
        var entity = helper.getLevel().getBlockEntity(pos);
        // Public persisted state isolates world-event dispatch, not fluid intake or recipe manufacture.
        var data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", id);
        var thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 293);
        thermal.putLong("previous_temperature", 293);
        thermal.putLong("heat", 0);
        thermal.putInt("cooldown", 100);
        thermal.putBoolean("new_content", true);
        thermal.putBoolean("destroyed", false);
        var material = new CompoundTag();
        material.putString("material", MaterialCatalog.loadDefault().resolveLegacySymbol("MT.AlF3").orElseThrow().id().toString());
        material.putLong("amount", 648648000L);
        var contents = new ListTag();
        contents.add(material);
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        var saved = new CompoundTag();
        saved.put("gt6modern_smeltery", data);
        entity.loadWithComponents(saved, helper.getLevel().registryAccess());
        if (entity.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery")
            .getCompound("thermal").getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).size() != 1) {
            throw new GameTestAssertException("acid world prerequisite failed to restore actual source material");
        }
        helper.runAfterDelay(2, () -> {
            if (!helper.getLevel().getBlockState(pos).isAir() || helper.getLevel().getBlockEntity(pos) != null) {
                throw new GameTestAssertException("acid destruction stayed in core state without removing the actual non-acid-proof vessel");
            }
            helper.succeed();
        });
    }
}
