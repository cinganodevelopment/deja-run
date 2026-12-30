package dev.cingano.dejarun.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class WaitingLineTest {

    private static final int PARTY_WAIT = 5;

    private final Map<UUID, Set<UUID>> parties = new HashMap<>();
    private final WaitingLine line = new WaitingLine(new PartiesOnly(), PARTY_WAIT);
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");
    private final FakePlayer dave = new FakePlayer("Dave");

    @Test
    void whoCameAlonePlaysInTheOrderOfTheLine() {
        arrive(alice, bob, carol);
        line.addFirst(dave);

        assertEquals(List.of(new Rivals(dave, alice), new Rivals(bob, carol)), line.matches());
    }

    @Test
    void friendsArePairedBeforeStrangers() {
        party(bob, dave);
        arrive(alice, bob, carol, dave);

        assertEquals(List.of(new Rivals(alice, carol), new Rivals(bob, dave)), line.matches());
    }

    @Test
    void biggerPartyIsSplitIntoPairs() {
        party(alice, bob, carol, dave);
        arrive(alice, bob, carol, dave);

        assertEquals(List.of(new Rivals(alice, bob), new Rivals(carol, dave)), line.matches());
    }

    @Test
    void whoIsLeftOverFromTheirPartyPlaysAgainstAnyone() {
        party(alice, bob, carol);
        arrive(alice, bob, carol, dave);

        assertEquals(List.of(new Rivals(alice, bob), new Rivals(carol, dave)), line.matches());
    }

    @Test
    void whoIsLeftOverWaitsWhileSomeoneOfTheirPartyIsOnTheWay() {
        var erin = new FakePlayer("Erin");
        party(alice, bob, carol, erin);
        arrive(alice, bob, carol, dave);
        assertEquals(List.of(new Rivals(alice, bob)), line.matches());
        line.remove(alice);
        line.remove(bob);

        arrive(erin);

        assertEquals(List.of(new Rivals(carol, erin)), line.matches());
    }

    @Test
    void waitForThePartyBeginsWithTheArrivalAndDoesNotStartAgain() {
        party(alice, bob);
        arrive(alice);
        tick(PARTY_WAIT - 1);
        assertTrue(line.isWaitingForParty(alice));

        line.remove(alice);
        line.addFirst(alice);
        tick(1);

        assertFalse(line.isWaitingForParty(alice));
    }

    @Test
    void friendWhoLeftTheServerCanComeBackInTime() {
        party(alice, bob);
        arrive(alice, bob);
        assertFalse(line.isWaitingForParty(alice));

        line.forget(bob);

        assertTrue(line.isWaitingForParty(alice));
        assertEquals(List.of(), line.matches());
    }

    @Test
    void nobodyWaitsForAFriendWhoIsHereButPlaying() {
        party(alice, bob);
        arrive(alice, bob, carol);

        line.remove(bob);

        assertEquals(List.of(new Rivals(alice, carol)), line.matches());
    }

    @Test
    void friendsAreSuchOnlyIfBothSaySo() {
        party(alice, bob);
        parties.put(bob.id(), Set.of(bob.id()));
        arrive(alice, carol, bob);

        assertEquals(List.of(new Rivals(alice, carol)), line.matches());
    }

    private void arrive(FakePlayer... players) {
        for (FakePlayer player : players) {
            line.addLast(player);
        }
    }

    private void party(FakePlayer... players) {
        Set<UUID> members = Stream.of(players).map(FakePlayer::id).collect(Collectors.toSet());
        members.forEach(member -> parties.put(member, members));
    }

    private void tick(int times) {
        for (var count = 0; count < times; count++) {
            line.tick();
        }
    }

    private final class PartiesOnly implements Instance {

        @Override
        public boolean isWorkspace() {
            return false;
        }

        @Override
        public Set<UUID> party(UUID player) {
            return parties.getOrDefault(player, Set.of(player));
        }

        @Override
        public boolean isDraining() {
            return false;
        }

        @Override
        public void report(Map<String, ArenaStatus> arenas) {
        }

        @Override
        public void matchEnded(MatchEnded match) {
        }
    }
}
