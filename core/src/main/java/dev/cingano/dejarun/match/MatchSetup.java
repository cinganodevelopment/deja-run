package dev.cingano.dejarun.match;

import dev.cingano.dejarun.api.contact.GhostContact;
import dev.cingano.dejarun.api.flag.FlagPlacer;
import dev.cingano.dejarun.api.ghost.GhostSpawner;
import dev.cingano.dejarun.api.ghost.RunRecorder;
import dev.cingano.dejarun.config.GameConfig;
import dev.cingano.dejarun.event.Events;

/**
 * What every match needs besides its arena and its players: the rules, where to publish what happens, and
 * the features that record runs, spawn ghosts, tell contacts and place flags.
 */
public record MatchSetup(
        GameConfig config,
        Events events,
        RunRecorder recorder,
        GhostSpawner spawner,
        GhostContact contact,
        FlagPlacer flags) {
}
