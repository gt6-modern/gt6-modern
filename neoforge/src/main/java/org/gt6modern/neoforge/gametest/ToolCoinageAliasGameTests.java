// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Coinage accepts a saved raw osmium tiny plate and hammers it to an elemental coin. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinageAliasGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void savedOsmiumAliasTinyPlateHammersToElementalCoin(GameTestHelper helper) {
        helper.setBlock(RELATIVE, Blocks.AIR);
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32701")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (handler == null || handler.getSlots() != 1) {
            throw new GameTestAssertException("coinage mold omitted its single slot");
        }

        ItemStack source = MaterialFormStacks.create(MaterialId.gt6Modern("osmium"), "plate_tiny", 1);
        source.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:osmium");
        net.minecraft.nbt.Tag saved = source.save(registries);
        ItemStack plate = ItemStack.parse(registries, saved).orElseThrow();
        if (!"gt6modern:osmium".equals(plate.get(Gt6DataComponents.MATERIAL_ID.get()))) {
            throw new GameTestAssertException("raw osmium alias lost on reload");
        }

        ItemStack snapshot = plate.copy();
        if (!handler.insertItem(0, plate, true).isEmpty() || !handler.getStackInSlot(0).isEmpty()) {
            throw new GameTestAssertException("coinage simulation mutated or rejected the alias plate");
        }
        if (!ItemStack.matches(snapshot, plate)) {
            throw new GameTestAssertException("coinage simulation mutated the supplied alias plate");
        }
        if (!handler.insertItem(0, plate, false).isEmpty()) {
            throw new GameTestAssertException("coinage rejected saved osmium alias tiny plate");
        }
        ItemStack inserted = handler.getStackInSlot(0);
        if (!"gt6modern:osmium".equals(inserted.get(Gt6DataComponents.MATERIAL_ID.get()))) {
            throw new GameTestAssertException("coinage did not preserve the raw alias input");
        }
        if (!handler.extractItem(0, 1, false).isEmpty()) {
            throw new GameTestAssertException("coinage exposed a valid tiny plate for extraction before hammering");
        }

        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + 2);
        ItemStack hammer = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(hammer, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, level, hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));

        ItemStack coin = handler.extractItem(0, 64, false);
        if (coin.getCount() != 1 || CoinItemStateAdapter.read(coin)
                .filter(state -> state.materialId().equals(MaterialId.gt6Modern("osmium_elemental")))
                .isEmpty() || !handler.getStackInSlot(0).isEmpty()) {
            throw new GameTestAssertException("alias tiny plate did not hammer to osmium_elemental coin");
        }
        if (!handler.extractItem(0, 64, false).isEmpty()) {
            throw new GameTestAssertException("coinage slot was not empty after extracting the coin");
        }
        helper.succeed();
    }
}
