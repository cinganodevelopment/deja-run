package dev.cingano.dejarun.sidebar;

import dev.cingano.dejarun.config.Message;

/**
 * The moments of a match that have a sidebar of their own, each with its title and lines in
 * {@code messages.yml}.
 */
enum Phase {

    COUNTDOWN(Message.SIDEBAR_COUNTDOWN_TITLE, Message.SIDEBAR_COUNTDOWN_LINES),
    ROUND(Message.SIDEBAR_ROUND_TITLE, Message.SIDEBAR_ROUND_LINES),
    PAUSE(Message.SIDEBAR_PAUSE_TITLE, Message.SIDEBAR_PAUSE_LINES);

    private final Message title;
    private final Message lines;

    Phase(Message title, Message lines) {
        this.title = title;
        this.lines = lines;
    }

    Message title() {
        return title;
    }

    Message lines() {
        return lines;
    }
}
