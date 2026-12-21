package dev.cingano.dejarun.arena.editor;

import dev.cingano.dejarun.ChatInput;
import dev.cingano.dejarun.api.flag.FlagPlacer;
import dev.cingano.dejarun.api.ghost.GhostSpawner;
import dev.cingano.dejarun.api.ghost.RunRecorder;
import dev.cingano.dejarun.config.EffectsConfig;
import dev.cingano.dejarun.config.GameConfig;
import dev.cingano.dejarun.message.Messages;

/**
 * What the preparation of every arena needs besides the administrator and the arena: the rules and the look
 * of the game, the texts, the features that place flags, record runs and spawn ghosts for the test run, and
 * the chat, where the name of a new arena can be written.
 */
public record EditorSetup(
        GameConfig config,
        EffectsConfig effects,
        Messages messages,
        FlagPlacer flags,
        RunRecorder recorder,
        GhostSpawner spawner,
        ChatInput chat) {
}
