package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.platform.Player;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class FakePlayers implements Players {

    public final List<Player> online = new ArrayList<>();

    @Override
    public Optional<Player> player(String name) {
        return online.stream().filter(player -> player.name().equals(name)).findFirst();
    }

    @Override
    public List<String> playerNames() {
        return online.stream().map(Player::name).toList();
    }
}
