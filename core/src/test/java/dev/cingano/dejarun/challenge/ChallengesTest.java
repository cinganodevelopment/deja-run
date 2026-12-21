package dev.cingano.dejarun.challenge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChallengesTest {

    private static final int EXPIRY = 60;

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final RecordedMatches matches = new RecordedMatches();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final List<FakePlayer> online = new ArrayList<>(List.of(bob, alice));
    private final List<Player> preparing = new ArrayList<>();
    private final FakeMenus menus = new FakeMenus();
    private final Challenges challenges = new Challenges(
            clock,
            events,
            commands,
            TestMessages.create(Map.of(
                    Message.MENU_CHALLENGE_PLAYER, "{player}",
                    Message.MENU_CHALLENGE_BUSY, "{player} busy")),
            matches,
            new Online(),
            menus,
            preparing::contains,
            EXPIRY);

    @BeforeEach
    void start() {
        challenges.start();
    }

    @Test
    void acceptedChallengeStartsAMatchWithTheChallengerFirst() {
        commands.dispatch(alice, List.of("challenge", "Bob"));

        commands.dispatch(bob, List.of("accept"));

        assertEquals(List.of(List.of(alice, bob)), matches.started);
        assertEquals(List.of("CHALLENGE_SENT"), alice.received);
        assertEquals(List.of("CHALLENGE_RECEIVED"), bob.received);
    }

    @Test
    void challengeIsAcceptedOnlyOnce() {
        commands.dispatch(alice, List.of("challenge", "Bob"));
        commands.dispatch(bob, List.of("accept"));

        commands.dispatch(bob, List.of("accept"));

        assertEquals(1, matches.started.size());
        assertEquals("CHALLENGE_NONE", bob.received.getLast());
    }

    @Test
    void challengeExpiresAfterTheTimeLimit() {
        commands.dispatch(alice, List.of("challenge", "Bob"));

        ticks(EXPIRY);
        commands.dispatch(bob, List.of("accept"));

        assertEquals(List.of(), matches.started);
        assertEquals(List.of("CHALLENGE_SENT", "CHALLENGE_EXPIRED"), alice.received);
    }

    @Test
    void challengeCanBeAcceptedUntilItExpires() {
        commands.dispatch(alice, List.of("challenge", "Bob"));

        ticks(EXPIRY - 1);
        commands.dispatch(bob, List.of("accept"));

        assertEquals(1, matches.started.size());
    }

    @Test
    void playerWhoIsNotOnlineCannotBeChallenged() {
        commands.dispatch(alice, List.of("challenge", "Carol"));

        assertEquals(List.of("CHALLENGE_OFFLINE"), alice.received);
    }

    @Test
    void playerCannotChallengeThemselves() {
        commands.dispatch(alice, List.of("challenge", "alice"));

        assertEquals(List.of("CHALLENGE_SELF"), alice.received);
    }

    @Test
    void playerInAMatchCannotBeChallenged() {
        matches.playing.add(bob);

        commands.dispatch(alice, List.of("challenge", "Bob"));

        assertEquals(List.of("CHALLENGE_BUSY"), alice.received);
    }

    @Test
    void playerPreparingAnArenaCannotBeChallenged() {
        preparing.add(bob);

        commands.dispatch(alice, List.of("challenge", "Bob"));

        assertEquals(List.of("CHALLENGE_BUSY"), alice.received);
    }

    @Test
    void playerPreparingAnArenaCannotChallenge() {
        preparing.add(alice);

        commands.dispatch(alice, List.of("challenge", "Bob"));

        assertEquals(List.of("CHALLENGE_PREPARING"), alice.received);
    }

    @Test
    void playerPreparingAnArenaCannotAccept() {
        commands.dispatch(alice, List.of("challenge", "Bob"));
        preparing.add(bob);

        commands.dispatch(bob, List.of("accept"));

        assertEquals(List.of(), matches.started);
        assertEquals("CHALLENGE_PREPARING", bob.received.getLast());
    }

    @Test
    void challengeOfAPlayerWhoLeftCannotBeAccepted() {
        commands.dispatch(alice, List.of("challenge", "Bob"));

        events.publish(new PlayerLeft(alice));
        commands.dispatch(bob, List.of("accept"));

        assertEquals(List.of(), matches.started);
    }

    @Test
    void bothPlayersHearWhenNoArenaIsFree() {
        matches.arenaFree = false;
        commands.dispatch(alice, List.of("challenge", "Bob"));

        commands.dispatch(bob, List.of("accept"));

        assertEquals("CHALLENGE_NO_ARENA", alice.received.getLast());
        assertEquals("CHALLENGE_NO_ARENA", bob.received.getLast());
    }

    @Test
    void challengerIsKnownUntilTheChallengeIsAccepted() {
        commands.dispatch(alice, List.of("challenge", "Bob"));
        assertEquals(Optional.of(alice), challenges.challenger(bob));

        commands.dispatch(bob, List.of("accept"));

        assertEquals(Optional.empty(), challenges.challenger(bob));
    }

    @Test
    void challengeWithoutANameShowsTheOtherPlayersByTheirHeads() {
        online.add(new FakePlayer("carol"));

        commands.dispatch(alice, List.of("challenge"));

        assertEquals(List.of("Bob", "carol"), menus.labels());
        assertEquals(new Icon.Head(bob.id()), menus.last().buttons().getFirst().icon());
    }

    @Test
    void pressingAPlayerChallengesThem() {
        commands.dispatch(alice, List.of("challenge"));

        menus.press("Bob");

        assertEquals(List.of("CHALLENGE_SENT"), alice.received);
        assertEquals(List.of("CHALLENGE_RECEIVED"), bob.received);
    }

    @Test
    void playerWhoCannotPlayIsShownAsSuch() {
        matches.playing.add(bob);

        commands.dispatch(alice, List.of("challenge"));

        assertEquals(List.of("Bob busy"), menus.labels());
    }

    @Test
    void playerAloneOnlineIsToldThereIsNobodyToChallenge() {
        online.remove(bob);

        commands.dispatch(alice, List.of("challenge"));

        assertTrue(menus.opened.isEmpty());
        assertEquals(List.of("MENU_CHALLENGE_NOBODY"), alice.received);
    }

    @Test
    void onlinePlayersAreSuggested() {
        assertEquals(List.of("Bob"), commands.complete(alice, List.of("challenge", "b")));
    }

    private void ticks(int count) {
        for (var tick = 0; tick < count; tick++) {
            clock.tick();
        }
    }

    private final class Online implements Players {

        @Override
        public Optional<Player> player(String name) {
            for (FakePlayer player : online) {
                if (player.name().equalsIgnoreCase(name)) {
                    return Optional.of(player);
                }
            }
            return Optional.empty();
        }

        @Override
        public List<String> playerNames() {
            return online.stream().map(FakePlayer::name).toList();
        }
    }

    private static final class RecordedMatches implements Matches {

        private final List<List<Player>> started = new ArrayList<>();
        private final List<Player> playing = new ArrayList<>();
        private boolean arenaFree = true;

        @Override
        public boolean play(Player first, Player second) {
            if (arenaFree) {
                started.add(List.of(first, second));
            }
            return arenaFree;
        }

        @Override
        public boolean isPlaying(Player player) {
            return playing.contains(player);
        }
    }
}
