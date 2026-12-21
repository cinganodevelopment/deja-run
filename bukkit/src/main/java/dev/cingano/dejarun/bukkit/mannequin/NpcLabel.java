package dev.cingano.dejarun.bukkit.mannequin;

import org.bukkit.entity.Mannequin;

/**
 * The "NPC" label that Minecraft shows under every mannequin. Spigot hides it with
 * {@code setHideDescription(true)}. Paper does not have that method: there the label goes away with
 * {@code setDescription(null)}, whose parameter is a text component that the Spigot API does not know.
 */
final class NpcLabel {

    private static final String PAPER_SETTER = "setDescription";
    private static final String PAPER_TEXT = "net.kyori.adventure.text.Component";

    private NpcLabel() {
    }

    static void hide(Mannequin mannequin) {
        try {
            mannequin.setHideDescription(true);
        } catch (NoSuchMethodError paper) {
            clear(mannequin);
        }
    }

    private static void clear(Mannequin mannequin) {
        try {
            Mannequin.class.getMethod(PAPER_SETTER, Class.forName(PAPER_TEXT)).invoke(mannequin, (Object) null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot hide the label of a mannequin", e);
        }
    }
}
