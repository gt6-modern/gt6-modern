// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestTimeoutException;
import net.minecraft.gametest.framework.RetryOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Real connected players; controlled terminal callbacks avoid intentional failed suite rows. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class GameTestPlayersGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void ownedMockSurvivesAsyncWorkAndSuccessReleasesOnlyItsOwner(GameTestHelper helper) {
        var owned = attempt(helper);
        var other = attempt(helper);
        var player = GameTestPlayers.create(new GameTestHelper(owned));
        var concurrent = GameTestPlayers.create(new GameTestHelper(other));
        // The outer test owns emergency cleanup if an assertion interrupts this test.
        cleanupWithOuter(helper, owned, other);
        helper.runAfterDelay(5, () -> {
            require(registered(player) && registered(concurrent), "async player removed too early");
            owned.getListeners().forEach(listener -> listener.testPassed(owned, null));
            require(!registered(player) && player.isRemoved(), "success retained owned player");
            require(registered(concurrent), "success removed another attempt's player");
            owned.getListeners().forEach(listener -> listener.testPassed(owned, null));
            GameTestPlayers.release(player);
            require(registered(concurrent), "idempotent cleanup affected another owner");
            other.getListeners().forEach(listener -> listener.testPassed(other, null));
            require(!registered(concurrent), "second owner retained its player");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public void failureAndTimeoutCallbacksReleaseOwnedMockPlayers(GameTestHelper helper) {
        var failed = attempt(helper);
        var timedOut = attempt(helper);
        cleanupWithOuter(helper, failed, timedOut);
        var first = GameTestPlayers.create(new GameTestHelper(failed));
        var second = GameTestPlayers.create(new GameTestHelper(timedOut));
        failed.fail(new GameTestAssertException("controlled fixture failure"));
        failed.getListeners().forEach(listener -> listener.testFailed(failed, null));
        require(!registered(first) && first.isRemoved(), "failure retained mock player");
        require(registered(second), "failure removed another attempt's player");
        timedOut.fail(new GameTestTimeoutException("controlled fixture timeout"));
        timedOut.getListeners().forEach(listener -> listener.testFailed(timedOut, null));
        require(!registered(second) && second.isRemoved(), "timeout callback retained mock player");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void rerunCleanupAndExistingManualRemovalAreIdempotent(GameTestHelper helper) {
        var oldAttempt = attempt(helper);
        var newAttempt = oldAttempt.copyReset();
        cleanupWithOuter(helper, oldAttempt, newAttempt);
        var oldPlayer = GameTestPlayers.create(new GameTestHelper(oldAttempt));
        var newPlayer = GameTestPlayers.create(new GameTestHelper(newAttempt));
        oldAttempt.getListeners().forEach(listener ->
            listener.testAddedForRerun(oldAttempt, newAttempt, null));
        require(!registered(oldPlayer), "rerun retained old player");
        require(registered(newPlayer), "old attempt removed new attempt player");
        oldAttempt.getListeners().forEach(listener -> listener.testFailed(oldAttempt, null));
        require(registered(newPlayer), "late old failure removed new attempt player");
        newPlayer.getServer().getPlayerList().remove(newPlayer);
        newPlayer.discard();
        newAttempt.getListeners().forEach(listener -> listener.testPassed(newAttempt, null));
        require(!registered(newPlayer), "manual removal was reversed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void earlyDiscardStillRemovesConnectedPlayerMembership(GameTestHelper helper) {
        var owned = attempt(helper);
        cleanupWithOuter(helper, owned);
        var player = GameTestPlayers.create(new GameTestHelper(owned));
        player.discard();
        owned.getListeners().forEach(listener -> listener.testPassed(owned, null));
        require(!registered(player), "discarded mock retained PlayerList membership");
        helper.succeed();
    }

    private static GameTestInfo attempt(GameTestHelper helper) {
        return new GameTestInfo(helper.testInfo.getTestFunction(), Rotation.NONE,
            helper.getLevel(), RetryOptions.noRetries());
    }

    private static boolean registered(ServerPlayer player) {
        return player.getServer().getPlayerList().getPlayer(player.getUUID()) == player;
    }

    private static void cleanupWithOuter(GameTestHelper helper, GameTestInfo... attempts) {
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            private void cleanup() {
                for (var attempt : attempts) attempt.getListeners().forEach(listener ->
                    listener.testFailed(attempt, null));
            }
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { cleanup(); }
            @Override public void testFailed(GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) { cleanup(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                    net.minecraft.gametest.framework.GameTestRunner runner) { cleanup(); }
        });
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }
}
