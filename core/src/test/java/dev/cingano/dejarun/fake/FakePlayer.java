package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.platform.ChatButton;
import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.SavedState;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.api.platform.Tool;
import dev.cingano.dejarun.api.platform.World;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class FakePlayer implements Player {

    public static final World WORLD = new FakeWorld("world");

    public final List<String> received = new ArrayList<>();
    public final List<Title> titles = new ArrayList<>();
    public final List<String> actionBars = new ArrayList<>();
    public final List<Sound> sounds = new ArrayList<>();
    public final List<Sound> music = new ArrayList<>();
    public final List<Particles> particles = new ArrayList<>();
    public final List<Dust> dust = new ArrayList<>();
    public final List<ChatButton> buttons = new ArrayList<>();
    public final Set<String> denied = new HashSet<>();
    public final List<Position> teleports = new ArrayList<>();
    public Position position = new Position(0, 64, 0, 0, 0);
    public Position eyes = new Position(0, 65.5, 0, 0, 0);
    public World world = WORLD;
    public boolean prepared;
    public boolean restored;
    public boolean musicStopped;
    public List<Tool> tools = List.of();
    private final UUID id = UUID.randomUUID();
    private final String name;

    public FakePlayer() {
        this("Runner");
    }

    public FakePlayer(String name) {
        this.name = name;
    }

    @Override
    public UUID id() {
        return id;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public World world() {
        return world;
    }

    @Override
    public Position position() {
        return position;
    }

    @Override
    public Position eyes() {
        return eyes;
    }

    @Override
    public void teleport(World target, Position destination) {
        world = target;
        position = destination;
        teleports.add(destination);
    }

    @Override
    public void send(String text) {
        received.add(text);
    }

    @Override
    public void send(List<ChatPart> parts) {
        var text = new StringBuilder();
        for (ChatPart part : parts) {
            text.append(part.text());
            part.button().ifPresent(buttons::add);
        }
        received.add(text.toString());
    }

    @Override
    public boolean hasPermission(String permission) {
        return !denied.contains(permission);
    }

    @Override
    public void showParticles(Particles shown, double x, double y, double z) {
        particles.add(shown);
    }

    @Override
    public void showDust(DyeColor color, float size, double x, double y, double z) {
        dust.add(new Dust(color, x, y, z));
    }

    @Override
    public void showTitle(Title title) {
        titles.add(title);
    }

    @Override
    public void showActionBar(String text) {
        actionBars.add(text);
    }

    @Override
    public void playSound(Sound sound) {
        sounds.add(sound);
    }

    @Override
    public void playMusic(Sound sound) {
        music.add(sound);
    }

    @Override
    public void stopMusic() {
        musicStopped = true;
    }

    @Override
    public SavedState prepareForMatch() {
        prepared = true;
        return () -> restored = true;
    }

    @Override
    public SavedState holdTools(List<Tool> held) {
        tools = held;
        return () -> tools = List.of();
    }

    public Optional<Tool> tool(String id) {
        for (Tool tool : tools) {
            if (tool.id().equals(id)) {
                return Optional.of(tool);
            }
        }
        return Optional.empty();
    }

    public record Dust(DyeColor color, double x, double y, double z) {
    }
}
