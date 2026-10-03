// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Narrow native regression: saved raw alias pending input converts to canonical dust cold. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSmelteryAliasGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void savedCalciumCarbonateConvertsToCalcite(GameTestHelper helper) {
        assertAliasConverts(helper, "calcium_carbonate", "calcite");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void savedManganeseDioxideConvertsToPyrolusite(GameTestHelper helper) {
        assertAliasConverts(helper, "manganese_dioxide", "pyrolusite");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void savedOsmiumConvertsToOsmiumElemental(GameTestHelper helper) {
        assertAliasConverts(helper, "osmium", "osmium_elemental");
    }

    private static void assertAliasConverts(GameTestHelper helper, String runtimeAlias, String canonical) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        helper.setBlock(RELATIVE.above(2), Blocks.STONE);
        BlockPos pos = helper.absolutePos(RELATIVE);
        var level = helper.getLevel();
        var registries = level.registryAccess();

        String runtimeAliasId = MaterialId.gt6Modern(runtimeAlias).toString();

        ItemStack raw = MaterialFormStacks.create(MaterialId.gt6Modern(runtimeAlias), "dust", 1);
        raw.set(Gt6DataComponents.MATERIAL_ID.get(), runtimeAliasId);
        net.minecraft.nbt.Tag savedRaw = raw.save(registries);
        ItemStack reloaded = ItemStack.parse(registries, savedRaw).orElseThrow();
        assertEqualsAlias(reloaded, runtimeAliasId);

        var blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ToolSmelteryBlockEntity smeltery)) {
            throw new GameTestAssertException("smeltery block entity missing at " + pos);
        }
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString());
        data.put("pending_input", reloaded.save(registries));
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_smeltery", data);
        smeltery.loadWithComponents(root, registries);

        CompoundTag afterLoad = smeltery.saveWithoutMetadata(registries).getCompound("gt6modern_smeltery");
        ItemStack stillPending = ItemStack.parse(registries, afterLoad.getCompound("pending_input")).orElseThrow();
        assertEqualsAlias(stillPending, runtimeAliasId);

        ToolSmelteryBlockEntity.serverTick(level, pos, level.getBlockState(pos), smeltery);

        CompoundTag thermal = smeltery.saveWithoutMetadata(registries)
            .getCompound("gt6modern_smeltery").getCompound("thermal");
        var contents = thermal.getList("contents", Tag.TAG_COMPOUND);
        long canonicalUnits = RuleMaterialProfiles.formAmount("dust").units();
        long canonicalCount = 0;
        for (int i = 0; i < contents.size(); i++) {
            CompoundTag entry = contents.getCompound(i);
            if (entry.getString("material").equals("gt6modern:" + canonical)) {
                if (entry.getLong("amount") != canonicalUnits) {
                    throw new GameTestAssertException("canonical amount mismatch: " + thermal);
                }
                canonicalCount++;
            } else if (entry.getString("material").equals(runtimeAliasId)) {
                throw new GameTestAssertException("raw alias survived: " + thermal);
            }
        }
        if (contents.size() != 1) {
            throw new GameTestAssertException("expected exactly one thermal entry: " + thermal);
        }
        if (canonicalCount != 1) {
            throw new GameTestAssertException("expected exactly one canonical entry: " + thermal);
        }
        CompoundTag afterTick = smeltery.saveWithoutMetadata(registries).getCompound("gt6modern_smeltery");
        if (afterTick.contains("pending_input", Tag.TAG_COMPOUND)) {
            throw new GameTestAssertException("pending input not consumed: " + afterTick);
        }
        helper.succeed();
    }

    private static void assertEqualsAlias(ItemStack stack, String runtimeAliasId) {
        if (!runtimeAliasId.equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()))) {
            throw new GameTestAssertException("raw alias not preserved: " + stack.getComponents());
        }
    }
}
