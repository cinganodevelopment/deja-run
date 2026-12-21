package dev.cingano.dejarun.command;

import dev.cingano.dejarun.config.Message;

/**
 * The permissions of the subcommands. Each one has its part of the help, with the subcommands it allows.
 */
public enum Permission {

    PLAY("dejarun.play", Message.HELP_PLAY),
    ADMIN("dejarun.admin", Message.HELP_ADMIN);

    private final String node;
    private final Message help;

    Permission(String node, Message help) {
        this.node = node;
        this.help = help;
    }

    public String node() {
        return node;
    }

    Message help() {
        return help;
    }
}
