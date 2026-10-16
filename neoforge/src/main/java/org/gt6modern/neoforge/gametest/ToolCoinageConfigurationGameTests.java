// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolCoinageBlock;
import org.gt6modern.neoforge.machine.ToolCoinageBlockEntity;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Fixed two-face coinage configuration; source UI explicitly does not edit it in-world. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinageConfigurationGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos FIRST = new BlockPos(3, 1, 3);
    private static final BlockPos SECOND = new BlockPos(5, 1, 3);
    private static final int[] FRONT = java.util.stream.IntStream.range(0, 16).map(row -> 1 << row).toArray();
    private static final int[] BACK = java.util.stream.IntStream.range(0, 16).map(row -> 65535 ^ (1 << row)).toArray();

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void restoredFixedMoldConfigurationPersistsAndImprintsTheActualCoin(GameTestHelper helper) {
        ToolCoinageBlockEntity coinage = place(helper, FIRST);
        coinage.loadWithComponents(configuredSave(coinage, helper), helper.getLevel().registryAccess());
        assertConfiguration(coinage.saveWithoutMetadata(helper.getLevel().registryAccess()),
            "coinage reload discarded its fixed source engraving");

        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(coinage.getBlockPos().getX() + 2, coinage.getBlockPos().getY() + 1,
            coinage.getBlockPos().getZ() + .5);
        player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_tiny", 1));
        use(player, helper, coinage.getBlockPos(), Direction.NORTH);
        ItemStack hammer = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(hammer, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        use(player, helper, coinage.getBlockPos(), Direction.UP);
        ItemStack result = coinage.itemHandler(Direction.DOWN).extractItem(0, 1, false);
        CoinItemState state = CoinItemStateAdapter.read(result).orElseThrow();
        require(state.unique() && state.frontRows().equals(Arrays.stream(FRONT).boxed().toList())
            && state.backRows().equals(Arrays.stream(BACK).boxed().toList()),
            "actual coin did not inherit the mold's fixed unique two-face engraving");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void clonedMoldCarriesOnlyConfigurationAndPlacesItWithoutInventory(GameTestHelper helper) {
        ToolCoinageBlockEntity original = place(helper, FIRST);
        original.loadWithComponents(configuredSave(original, helper), helper.getLevel().registryAccess());
        var state = original.getBlockState();
        ItemStack portable = state.getBlock().getCloneItemStack(helper.getLevel(), original.getBlockPos(), state);
        CompoundTag custom = portable.getOrDefault(DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        require(custom.contains("ToolCoinage"), "cloned source mold omitted its portable engraving configuration");

        ToolCoinageBlockEntity restored = place(helper, SECOND);
        ((ToolCoinageBlock) restored.getBlockState().getBlock()).setPlacedBy(helper.getLevel(), restored.getBlockPos(),
            restored.getBlockState(), org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper), portable);
        assertConfiguration(restored.saveWithoutMetadata(helper.getLevel().registryAccess()),
            "placing the cloned mold did not restore its fixed engraving");
        require(restored.itemHandler(Direction.DOWN).getStackInSlot(0).isEmpty(),
            "portable mold illegally retained the source inventory slot");
        helper.succeed();
    }

    private static ToolCoinageBlockEntity place(GameTestHelper helper, BlockPos relative) {
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32701")));
        return (ToolCoinageBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
    }

    private static CompoundTag configuredSave(ToolCoinageBlockEntity coinage, GameTestHelper helper) {
        CompoundTag saved = coinage.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag data = saved.getCompound("gt6modern_coinage");
        data.putBoolean("unique", true);
        data.putIntArray("front_rows", FRONT);
        data.putIntArray("back_rows", BACK);
        saved.put("gt6modern_coinage", data);
        return saved;
    }

    private static void assertConfiguration(CompoundTag saved, String message) {
        CompoundTag data = saved.getCompound("gt6modern_coinage");
        require(data.getBoolean("unique") && Arrays.equals(FRONT, data.getIntArray("front_rows"))
            && Arrays.equals(BACK, data.getIntArray("back_rows")), message);
    }

    private static void use(net.minecraft.server.level.ServerPlayer player, GameTestHelper helper,
            BlockPos pos, Direction side) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, side == Direction.UP ? .5 : 0, 0), side, pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
