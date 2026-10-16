// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerPlayer;

/** Connected mock players belong to one test attempt, including its asynchronous work. */
public final class GameTestPlayers {
    private GameTestPlayers() { }

    public static ServerPlayer create(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.testInfo.addListener(new OwnedPlayer(player));
        return player;
    }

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
