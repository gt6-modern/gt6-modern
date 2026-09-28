// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.StoneLayerOreHosts;
import org.gt6modern.neoforge.item.ProspectorItem;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.slf4j.Logger;

/**
 * G03 gap 1(c): the Prospector's <em>platform</em> behavior. The pure-core
 * {@code ProspectorProbeTest} locks the two probe algorithms; this test locks
 * the NeoForge item that has to invoke them on a real server level, announce
 * the finding on the action bar and pay the legacy 10-damage-per-use.
 *
 * <p>{@link RecordingProspectorPlayer} is a real {@link Player} on the gametest
 * {@link ServerLevel}; the base {@code Player} drops client messages, so the
 * subclass records both the translated announcement and the action-bar flag.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ProspectorItemGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    /**
     * Gametests write no per-case report file, so every case logs this marker
     * once it reaches its assertions: the marker is the positive evidence that
     * the case actually executed (and not merely "absent from the failures").
     */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ANNOUNCEMENT_PREFIX = "item.gt6modern.prospector.";
    /** Legacy {@code Behavior_Tool} prospector damage per use. */
    private static final int DAMAGE_PER_USE = 10;
    private static final int LEGACY_DURABILITY = 256;

    @GameTest(template = TEMPLATE)
    public void registeredProspectorIsTheConfiguredTool(GameTestHelper helper) {
        var registered = BuiltInRegistries.ITEM.get(Gt6Items.PROSPECTOR_ID);
        require(registered instanceof ProspectorItem,
            "gt6modern:prospector registered as " + registered.getClass().getName());
        require(new ItemStack(registered).getMaxDamage() == LEGACY_DURABILITY,
            "registered prospector durability is " + new ItemStack(registered).getMaxDamage());
        LOGGER.info("PROSPECTOR-GAMETEST-OK registeredProspectorIsTheConfiguredTool type={} durability={}",
            registered.getClass().getSimpleName(), new ItemStack(registered).getMaxDamage());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void oreTargetIsAnnouncedAndCostsTenDurability(GameTestHelper helper) {
        var carrier = firstRegisteredStoneLayerCarrier();
        var pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, stoneLayerBlock(carrier));
        var player = new RecordingProspectorPlayer(helper.getLevel());
        var stack = new ItemStack(Gt6Items.PROSPECTOR.get());

        var result = use(helper, pos, Direction.NORTH, player, stack);

        require(result == InteractionResult.CONSUME, "ore probe result was " + result);
        require(player.actionBar.size() == 1,
            "expected exactly one action-bar announcement, got " + player.actionBar);
        require(player.chat.isEmpty(), "prospector announcements must not use the chat channel");
        var announcement = contents(player, 0);
        require(announcement.getKey().equals(ANNOUNCEMENT_PREFIX + "found_ore"),
            "ore target announced " + announcement.getKey());
        require(announcement.getArgs().length == 1
                && announcement.getArgs()[0] instanceof Component oreName
                && oreName.getContents() instanceof TranslatableContents oreKey
                && oreKey.getKey().equals(
                    "item.gt6modern." + carrier.material().value().path() + "_ore"),
            "ore target announced args " + Arrays.toString(announcement.getArgs()));
        require(stack.getDamageValue() == DAMAGE_PER_USE,
            "ore probe cost " + stack.getDamageValue() + " durability");
        LOGGER.info("PROSPECTOR-GAMETEST-OK oreTargetIsAnnouncedAndCostsTenDurability key={} damage={}",
            announcement.getKey(), stack.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void frontScanReportsLavaBehindTheRock(GameTestHelper helper) {
        var pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(pos.below(), Blocks.LAVA);
        var player = new RecordingProspectorPlayer(helper.getLevel());
        var stack = new ItemStack(Gt6Items.PROSPECTOR.get());

        var result = use(helper, pos, Direction.UP, player, stack);

        require(result == InteractionResult.CONSUME, "stone probe result was " + result);
        require(announcementKey(player, 0).equals(ANNOUNCEMENT_PREFIX + "lava"),
            "lava behind the rock announced " + announcementKey(player, 0));
        require(stack.getDamageValue() == DAMAGE_PER_USE,
            "stone probe cost " + stack.getDamageValue() + " durability");
        LOGGER.info("PROSPECTOR-GAMETEST-OK frontScanReportsLavaBehindTheRock key={} damage={}",
            announcementKey(player, 0), stack.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void plainRockFallsThroughToTheTraceScan(GameTestHelper helper) {
        var pos = new BlockPos(2, 4, 2);
        helper.setBlock(pos, Blocks.STONE);
        for (int step = 1; step <= 4; step++) {
            helper.setBlock(pos.below(step), Blocks.STONE);
        }
        var player = new RecordingProspectorPlayer(helper.getLevel());
        var stack = new ItemStack(Gt6Items.PROSPECTOR.get());

        use(helper, pos, Direction.UP, player, stack);

        require(announcementKey(player, 0).equals(ANNOUNCEMENT_PREFIX + "no_traces"),
            "plain rock announced " + announcementKey(player, 0));
        require(stack.getDamageValue() == DAMAGE_PER_USE,
            "plain rock probe cost " + stack.getDamageValue() + " durability");
        LOGGER.info("PROSPECTOR-GAMETEST-OK plainRockFallsThroughToTheTraceScan key={} damage={}",
            announcementKey(player, 0), stack.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void exhaustedProspectorBreaksOnItsFinalUse(GameTestHelper helper) {
        var pos = new BlockPos(3, 3, 3);
        helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(pos.below(), Blocks.LAVA);
        var player = new RecordingProspectorPlayer(helper.getLevel());
        var stack = new ItemStack(Gt6Items.PROSPECTOR.get());
        stack.setDamageValue(LEGACY_DURABILITY - DAMAGE_PER_USE);
        require(stack.getMaxDamage() == LEGACY_DURABILITY,
            "prospector durability is " + stack.getMaxDamage());

        use(helper, pos, Direction.UP, player, stack);

        require(announcementKey(player, 0).equals(ANNOUNCEMENT_PREFIX + "lava"),
            "final use announced " + announcementKey(player, 0));
        require(stack.isEmpty(),
            "a 10-damage use at " + (LEGACY_DURABILITY - DAMAGE_PER_USE)
                + "/" + LEGACY_DURABILITY + " must break the tool, damage="
                + stack.getDamageValue() + " count=" + stack.getCount());
        LOGGER.info("PROSPECTOR-GAMETEST-OK exhaustedProspectorBreaksOnItsFinalUse key={} count={}",
            announcementKey(player, 0), stack.getCount());
        helper.succeed();
    }

    private static InteractionResult use(
        GameTestHelper helper,
        BlockPos pos,
        Direction face,
        RecordingProspectorPlayer player,
        ItemStack stack
    ) {
        var absolute = helper.absolutePos(pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.useOn(new UseOnContext(
            helper.getLevel(),
            player,
            InteractionHand.MAIN_HAND,
            stack,
            new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false)));
    }

    private static StoneLayerOreHosts.Entry firstRegisteredStoneLayerCarrier() {
        for (StoneLayerOreHosts.Entry entry : StoneLayerOreHosts.entries()) {
            if (stoneLayerBlockOrNull(entry) != null) {
                return entry;
            }
        }
        throw new GameTestAssertException("no registered stone-layer ore carrier to prospect");
    }

    private static net.minecraft.world.level.block.Block stoneLayerBlock(
        StoneLayerOreHosts.Entry entry
    ) {
        var block = stoneLayerBlockOrNull(entry);
        if (block == null) {
            throw new GameTestAssertException("stone-layer carrier not registered: " + entry.id());
        }
        return block;
    }

    private static net.minecraft.world.level.block.Block stoneLayerBlockOrNull(
        StoneLayerOreHosts.Entry entry
    ) {
        var registered = Gt6Blocks.stoneLayerOreBlocks().get(ResourceLocation.fromNamespaceAndPath(
            entry.id().namespace(), entry.id().path()));
        return registered == null ? null : registered.get();
    }

    private static String announcementKey(RecordingProspectorPlayer player, int index) {
        return contents(player, index).getKey();
    }

    private static TranslatableContents contents(RecordingProspectorPlayer player, int index) {
        require(player.actionBar.size() > index,
            "no action-bar announcement at index " + index + ": " + player.actionBar);
        var message = player.actionBar.get(index);
        require(message.getContents() instanceof TranslatableContents,
            "announcement is not translatable: " + message);
        return (TranslatableContents) message.getContents();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /**
     * Real {@link Player} on the gametest {@link ServerLevel} that records what
     * the item announces. {@code Player#displayClientMessage} is a no-op on the
     * base class (only {@code ServerPlayer} sends it), so recording here is the
     * only way to observe the prospector's action-bar output on a server.
     */
    private static final class RecordingProspectorPlayer extends Player {
        private final List<Component> actionBar = new ArrayList<>();
        private final List<Component> chat = new ArrayList<>();

        private RecordingProspectorPlayer(ServerLevel level) {
            super(level, BlockPos.ZERO, 0.0F,
                new GameProfile(UUID.randomUUID(), "prospector-gametest"));
        }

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
        public void displayClientMessage(Component message, boolean actionBar) {
            (actionBar ? this.actionBar : this.chat).add(message);
        }
    }
}
