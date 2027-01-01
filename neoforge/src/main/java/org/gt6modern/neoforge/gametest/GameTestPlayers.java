// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;
import net.neoforged.neoforge.network.registration.NetworkChannel;
import net.neoforged.neoforge.network.registration.NetworkPayloadSetup;

/** Connected mock players belong to one test attempt, including its asynchronous work. */
public final class GameTestPlayers {
    private GameTestPlayers() { }

    public static ServerPlayer create(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.testInfo.addListener(new OwnedPlayer(player));
        return player;
    }

    /**
     * Connects a real non-creative ServerPlayer for fixtures that need survival
     * authority (block drops, permission checks). {@link #create(GameTestHelper)}
     * deliberately uses the vanilla mock actor, which is creative.
     */
    public static ServerPlayer realPlayer(GameTestHelper helper) {
        return realPlayerWithChannel(helper).player();
    }

    /**
     * Same connected survival player as {@link #realPlayer(GameTestHelper)}, plus the
     * embedded channel that receives its outbound packets so interaction tests can assert
     * server-to-client chat payloads.
     */
    public static RealPlayer realPlayerWithChannel(GameTestHelper helper) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
            new GameProfile(UUID.randomUUID(), "gt6modern-gametest"), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(),
            helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        // The fake connection skips NeoForge's configuration-phase channel
        // negotiation, so register the built-in play screen payload used by
        // ServerPlayer.openMenu(provider, pos) before placing the player.
        // Version "1" matches NeoForge 21.1.230 NetworkInitialization's
        // built-in registrar version; revisit when upgrading NeoForge.
        ChannelAttributes.setPayloadSetup(connection, new NetworkPayloadSetup(Map.of(
            ConnectionProtocol.PLAY, Map.of(
                AdvancedOpenScreenPayload.TYPE.id(),
                new NetworkChannel(AdvancedOpenScreenPayload.TYPE.id(), "1")))));
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        helper.testInfo.addListener(new OwnedPlayer(player));
        player.setGameMode(GameType.SURVIVAL);
        if (player.isCreative() || player.isSpectator()) {
            throw new IllegalStateException("GameTest real player must be a survival actor");
        }
        return new RealPlayer(player, channel);
    }

    public record RealPlayer(ServerPlayer player, EmbeddedChannel channel) { }

    /** Also usable at the end of a synchronous fixture inside a large parameter loop. */
    public static void release(ServerPlayer player) {
        var players = player.getServer().getPlayerList();
        try {
            // Existing fixtures may already remove or discard their player. Discard alone
            // does not remove PlayerList membership, statistics or advancement listeners.
            if (players.getPlayer(player.getUUID()) == player) players.remove(player);
        } finally {
            if (!player.isRemoved()) player.discard();
        }
    }

    private static final class OwnedPlayer implements GameTestListener {
        private ServerPlayer player;

        private OwnedPlayer(ServerPlayer player) { this.player = player; }

        private void releaseOwned() {
            ServerPlayer owned = player;
            if (owned == null) return;
            player = null; // Completed GameTestInfo objects can retain their listeners.
            release(owned);
        }

        @Override public void testStructureLoaded(GameTestInfo info) { }
        @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { releaseOwned(); }
        @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { releaseOwned(); }
        @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                GameTestRunner runner) { releaseOwned(); }
    }
}
