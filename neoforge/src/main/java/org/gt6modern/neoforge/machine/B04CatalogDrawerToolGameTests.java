// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import com.mojang.authlib.GameProfile;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogDrawerToolGameTests {

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public static void realMonkeyWrenchAndFrontCoverGate(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        ResourceLocation id = ResourceLocation.parse("gt6modern:machine/storage_item/4000185");
        helper.setBlock(rel, Gt6Blocks.machineBlocks().get(id).get().defaultBlockState()
                .setValue(CatalogDrawerBlock.FACING, Direction.NORTH));

        BlockPos abs = helper.absolutePos(rel);
        var level = helper.getLevel();

        List<Component> messages = new ArrayList<>();
        Player player = new Player(level, BlockPos.ZERO, 0,
                new GameProfile(UUID.randomUUID(), "drawer-tools")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }

            @Override
            public boolean isLocalPlayer() {
                return true;
            }

            @Override
            public void displayClientMessage(Component text, boolean actionBar) {
                messages.add(text);
            }
        };
        player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        player.getAbilities().mayBuild = true;

        var host = helper.getBlockEntity(rel);
        if (!(host instanceof org.gt6modern.neoforge.machine.MachineBlockEntity mbe)) {
            throw new GameTestAssertException("expected MachineBlockEntity at drawer");
        }

        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0, -0.5), Direction.NORTH, abs, false);

        ItemStack cover = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        SideAttachmentInteractions.useItemOn(cover, level, abs, player, hit);
        if (cover.getCount() != 1) {
            throw new GameTestAssertException("cover was consumed despite refusal");
        }
        if (!mbe.attachments().attachment(AttachmentSide.NORTH).isEmpty()) {
            throw new GameTestAssertException("front cover installed without wrench");
        }

        mbe.attachments().install(AttachmentSide.NORTH,
                Gt6Attachments.ITEM_FILTER.defaultAttachment());
        player.setShiftKeyDown(true);
        SideAttachmentInteractions.useWithoutItem(level, abs, player, hit);
        player.setShiftKeyDown(false);
        if (!mbe.attachments().attachment(AttachmentSide.NORTH).isEmpty()) {
            throw new GameTestAssertException("preexisting front cover not removed by sneaking");
        }

        ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:standalone_tool_monkey_wrench")));
        ToolItemStateAdapter.write(tool, new ToolItemState(1,
                MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("wood"),
                100000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);

        var result = level.getBlockState(abs).useItemOn(
                tool, level, player, InteractionHand.MAIN_HAND, hit);
        if (!result.consumesAction()) {
            throw new GameTestAssertException("tool use did not consume action");
        }
        if (!mbe.drawer().isSidedAccess()) {
            throw new GameTestAssertException("sided access not enabled");
        }
        if (ToolItemStateAdapter.read(tool).orElseThrow().damage() != 100) {
            throw new GameTestAssertException("expected 100 damage after first use");
        }
        boolean feedback = messages.stream().anyMatch(m ->
                m.getContents() instanceof TranslatableContents t
                        && t.getKey().equals("message.gt6modern.drawer.access_sided"));
        if (!feedback) {
            throw new GameTestAssertException("missing sided access feedback message");
        }

        var result2 = level.getBlockState(abs).useItemOn(
                tool, level, player, InteractionHand.MAIN_HAND, hit);
        if (!result2.consumesAction()) {
            throw new GameTestAssertException("second tool use did not consume action");
        }
        if (mbe.drawer().isSidedAccess()) {
            throw new GameTestAssertException("sided access not toggled back off");
        }
        if (ToolItemStateAdapter.read(tool).orElseThrow().damage() != 200) {
            throw new GameTestAssertException("expected cumulative 200 damage");
        }
        helper.succeed();
    }
}
