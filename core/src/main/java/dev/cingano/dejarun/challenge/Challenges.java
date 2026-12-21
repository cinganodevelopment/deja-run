package dev.cingano.dejarun.challenge;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;
import static dev.cingano.dejarun.command.Completion.firstArgument;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.message.Messages;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * How two players start a match on their own: one challenges the other, who accepts within a time limit.
 * {@code /dejarun challenge} without a name shows the players online in a menu, to pick one.
 */
public final class Challenges implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Commands commands;
    private final Messages messages;
    private final Matches matches;
    private final Players players;
    private final Menus menus;
    private final Predicate<Player> preparing;
    private final int expiryTicks;
    private final Map<UUID, Challenge> pending = new HashMap<>();
    private Subscription ticking;
    private int now;

    /**
     * {@code preparing} tells who is preparing an arena: they cannot play until they are done. A challenge
     * not accepted within {@code expiryTicks} is dropped.
     */
    public Challenges(
            GameClock clock,
            Events events,
            Commands commands,
            Messages messages,
            Matches matches,
            Players players,
            Menus menus,
            Predicate<Player> preparing,
            int expiryTicks) {
        this.clock = clock;
        this.events = events;
        this.commands = commands;
        this.messages = messages;
        this.matches = matches;
        this.players = players;
        this.menus = menus;
        this.preparing = preparing;
        this.expiryTicks = expiryTicks;
    }

    @Override
    public void start() {
        commands.registerForPlayers("challenge", Permission.PLAY, this::challenge, firstArgument(players::playerNames));
        commands.registerForPlayers("accept", Permission.PLAY, (player, args) -> accept(player));
        events.subscribe(PlayerLeft.class, event -> forget(event.player()));
        ticking = clock.onTick(this::expire);
    }

    @Override
    public void stop() {
        ticking.cancel();
        pending.clear();
    }

    /**
     * Who challenged {@code challenged}, if the challenge is still waiting to be accepted.
     */
    public Optional<Player> challenger(Player challenged) {
        return Optional.ofNullable(pending.get(challenged.id())).map(Challenge::challenger);
    }

    private void challenge(Player challenger, List<String> args) {
        if (args.isEmpty()) {
            pickOpponent(challenger);
            return;
        }
        if (args.size() != 1) {
            messages.send(challenger, Message.CHALLENGE_USAGE);
            return;
        }
        Optional<Player> found = players.player(args.getFirst());
        if (found.isEmpty()) {
            messages.send(challenger, Message.CHALLENGE_OFFLINE, Map.of("player", args.getFirst()));
        } else if (found.get().id().equals(challenger.id())) {
            messages.send(challenger, Message.CHALLENGE_SELF);
        } else if (matches.isPlaying(challenger)) {
            messages.send(challenger, Message.CHALLENGE_PLAYING);
        } else if (preparing.test(challenger)) {
            messages.send(challenger, Message.CHALLENGE_PREPARING);
        } else if (isBusy(found.get())) {
            messages.send(challenger, Message.CHALLENGE_BUSY, Map.of("player", found.get().name()));
        } else {
            send(challenger, found.get());
        }
    }

    private void pickOpponent(Player challenger) {
        var buttons = new ArrayList<Button>();
        for (String name : players.playerNames().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList()) {
            players.player(name)
                    .filter(player -> !player.id().equals(challenger.id()))
                    .ifPresent(player -> buttons.add(opponent(challenger, player)));
        }
        if (buttons.isEmpty()) {
            messages.send(challenger, Message.MENU_CHALLENGE_NOBODY);
        } else {
            menus.open(challenger, new Menu(messages.format(Message.MENU_CHALLENGE_TITLE, Map.of()), buttons));
        }
    }

    private Button opponent(Player challenger, Player opponent) {
        Message label = isBusy(opponent) ? Message.MENU_CHALLENGE_BUSY : Message.MENU_CHALLENGE_PLAYER;
        return new Button(
                new Icon.Head(opponent.id()),
                messages.format(label, Map.of("player", opponent.name())),
                () -> challenge(challenger, List.of(opponent.name())));
    }

    private void send(Player challenger, Player challenged) {
        pending.put(challenged.id(), new Challenge(challenger, challenged, now + expiryTicks));
        int seconds = expiryTicks / TICKS_PER_SECOND;
        messages.send(challenger, Message.CHALLENGE_SENT, Map.of("player", challenged.name(), "seconds", seconds));
        messages.send(challenged, Message.CHALLENGE_RECEIVED, Map.of("player", challenger.name(), "seconds", seconds));
    }

    private void accept(Player player) {
        Challenge challenge = pending.remove(player.id());
        if (challenge == null) {
            messages.send(player, Message.CHALLENGE_NONE);
        } else if (matches.isPlaying(player)) {
            messages.send(player, Message.CHALLENGE_PLAYING);
        } else if (preparing.test(player)) {
            messages.send(player, Message.CHALLENGE_PREPARING);
        } else if (isBusy(challenge.challenger())) {
            messages.send(player, Message.CHALLENGE_BUSY, Map.of("player", challenge.challenger().name()));
        } else if (!matches.play(challenge.challenger(), player)) {
            messages.send(player, Message.CHALLENGE_NO_ARENA);
            messages.send(challenge.challenger(), Message.CHALLENGE_NO_ARENA);
        }
    }

    private boolean isBusy(Player player) {
        return matches.isPlaying(player) || preparing.test(player);
    }

    private void expire() {
        now++;
        Iterator<Challenge> challenges = pending.values().iterator();
        while (challenges.hasNext()) {
            Challenge challenge = challenges.next();
            if (challenge.expiresAt() <= now) {
                challenges.remove();
                messages.send(
                        challenge.challenger(),
                        Message.CHALLENGE_EXPIRED,
                        Map.of("player", challenge.challenged().name()));
            }
        }
    }

    private void forget(Player leaver) {
        pending.remove(leaver.id());
        pending.values().removeIf(challenge -> challenge.challenger().id().equals(leaver.id()));
    }

    private record Challenge(Player challenger, Player challenged, int expiresAt) {
    }
}
