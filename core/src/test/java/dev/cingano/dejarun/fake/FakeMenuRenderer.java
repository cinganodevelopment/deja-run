package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.menu.ButtonBody;
import dev.cingano.dejarun.api.menu.Hologram;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.MenuRenderer;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import java.util.ArrayList;
import java.util.List;

/**
 * Pieces of menus that only remember what happens to them. A label is a tenth of a block wide for each of its
 * characters.
 */
public final class FakeMenuRenderer implements MenuRenderer {

    public final List<Piece> pieces = new ArrayList<>();

    @Override
    public Hologram text(Player viewer, World world, Position position, String text) {
        return add(new Piece(text, position, 0));
    }

    @Override
    public ButtonBody button(Player viewer, World world, Position position, Icon icon, String label, double width) {
        return add(new Piece(label, position, width));
    }

    @Override
    public double labelWidth(String label) {
        return label.length() * 0.1;
    }

    /**
     * The pieces still in the world, the title of each menu first.
     */
    public List<Piece> shown() {
        return pieces.stream().filter(piece -> !piece.removed).toList();
    }

    public List<String> shownTexts() {
        return shown().stream().map(Piece::text).toList();
    }

    /**
     * The piece still in the world with {@code text}.
     */
    public Piece piece(String text) {
        for (Piece piece : shown()) {
            if (piece.text.equals(text)) {
                return piece;
            }
        }
        throw new AssertionError("No piece " + text + " in " + shownTexts());
    }

    private Piece add(Piece piece) {
        pieces.add(piece);
        return piece;
    }

    public static final class Piece implements ButtonBody {

        public final String text;
        public final Position position;
        public final double width;
        public boolean appeared;
        public boolean highlighted;
        public boolean removed;

        Piece(String text, Position position, double width) {
            this.text = text;
            this.position = position;
            this.width = width;
        }

        public String text() {
            return text;
        }

        @Override
        public void appear() {
            appeared = true;
        }

        @Override
        public void highlight(boolean pointed) {
            highlighted = pointed;
        }

        @Override
        public void remove() {
            removed = true;
        }
    }
}
