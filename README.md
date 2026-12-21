<p align="center">
  <img src="docs/images/banner.png" alt="Déjà Run" width="100%">
</p>

Déjà Run is a capture the flag minigame for Minecraft, made for two players and a single narrow corridor. You run to
the other end, grab your opponent's flag and bring it home. First to five points wins.

From the second round on, every run your opponent has made comes back as a ghost, on the same path and with the same
timing. Touch one and you're sent back to your base. In round one the corridor is empty, by round six you're dodging
five ghosts at once, and every run you make ends up in your opponent's way for the rest of the match.

A round takes 10 to 15 seconds and a whole match two or three minutes. There's no combat: players can't hurt each
other, they just race.

<p align="center">
  <img src="docs/images/how-it-plays.png" alt="How it plays" width="100%">
</p>

The corridor is about 9 by 30 blocks, with a base and its flag at each end. After a three second countdown both
players start together, run to the other base, take the flag and carry it back. Whoever delivers it first scores,
and the next round begins.

From round two, all of the opponent's past runs replay together from the start of the round. Touching a ghost sends
you home, and if you had the flag it goes back to its base.

<p align="center">
  <img src="docs/images/rounds.png" alt="The corridor seen from above in round 1 and in round 6" width="100%">
</p>

The game gets harder by itself. Nobody can stand still and wait for the ghosts to pass, because it's still a race,
and the corridor fills up round after round. Each run is also a move against your opponent: run straight and you
might score now, run down the lane they always take and your ghost will be standing there from the next round on.
Ghosts pile up at the same rate on both sides, so whoever is losing never has more of them to deal with.

<p align="center">
  <img src="docs/images/screenshots.png" alt="Screenshots" width="100%">
</p>

<p align="center">
  <img src="docs/images/screenshot-flag.jpg" alt="The challenger carrying the flag home between the other player's ghosts" width="100%">
</p>

The challenger is carrying the orange flag home. The figures in white armor, outlined in orange, are the other
player's earlier runs.

<p align="center">
  <img src="docs/images/screenshot-menu.jpg" alt="The main menu" width="32%">
  <img src="docs/images/screenshot-arena.jpg" alt="An arena being set up" width="32%">
  <img src="docs/images/screenshot-leaderboard.jpg" alt="The leaderboard" width="32%">
</p>

From the left: the menu that `/dejarun` opens, an arena being set up, with dust lines between the two bases and the
tools in the hotbar, and the leaderboard.

<p align="center">
  <img src="docs/images/features.png" alt="Features" width="100%">
</p>

What's in the plugin:

- Ghosts are invisible bodies in ice-white leather armor, which only the player who has to avoid them sees, with a
  glowing outline in the color of whoever ran them: light blue for the challenger, orange for the other player. They
  leave a smoke trail, thicker for recent runs, and a ghost that was carrying the flag still shows it.
- `/dejarun` opens a holographic menu right in front of you, visible only to you. Look at a button and click it.
  From there you can challenge someone, accept a challenge, check stats and the leaderboard, and manage arenas if
  you're an admin.
- Arenas are set up in game. Build the corridor, run `/dejarun arena create` and you get a set of tools in your
  hotbar: place the two bases, look at the preview, time a test run and watch it again as a ghost. Then save.
- During a match there are titles for the countdown and the points, an action bar with score and time left, a
  sidebar that changes between countdown, round and pause, and a sound for everything that happens.
- Players start matches on their own with `/dejarun challenge <player>`. The match goes to the first free arena, and
  several can run at the same time. Inventory, game mode and position come back when it's over.
- Matches played, matches won and points scored are saved for every player, and there's a leaderboard.
- Rules, timings, texts, colors, sounds, particles and menus are all in YAML files, and `/dejarun reload` picks up
  the changes. Every text the players see is in `messages.yml`, so the game can be translated.
- It runs on both Spigot and Paper.

<p align="center">
  <img src="docs/images/installation.png" alt="Installation" width="100%">
</p>

You'll need a Spigot or Paper server on Minecraft 26.3 and Java 25.

Put `DejaRun-<version>.jar` in the `plugins` folder and restart the server. On first start the plugin creates
`plugins/DejaRun/` with its config files.

Before anyone can play you need an arena. Build a narrow corridor, about 9 by 30 blocks, stand in it and run
`/dejarun arena create <name>`. Use the hotbar tools to place base 1 at one end and base 2 at the other, try a test run
if you like, and save. Players can now challenge each other with `/dejarun challenge <player>`.

<p align="center">
  <img src="docs/images/commands.png" alt="Commands and permissions" width="100%">
</p>

| Command | What it does | Permission |
|---|---|---|
| `/dejarun` | Opens the main menu. From the console it shows the help | everyone |
| `/dejarun help` | Lists the commands you can use, clickable in chat | `dejarun.play` |
| `/dejarun challenge [player]` | Challenges a player. Without a name it opens a menu with who's online | `dejarun.play` |
| `/dejarun accept` | Accepts the challenge you received | `dejarun.play` |
| `/dejarun leave` | Leaves the match and gives the win to your opponent | `dejarun.play` |
| `/dejarun stats [player]` | Matches played, won and points, yours or someone else's | `dejarun.play` |
| `/dejarun top` | Top players by wins, then by points | `dejarun.play` |
| `/dejarun arena` | The arenas and their state, and a button to make a new one | `dejarun.admin` |
| `/dejarun arena create [name]` | Sets up a new arena. Without a name it asks for one in chat | `dejarun.admin` |
| `/dejarun arena edit [name]` | Moves the bases of an arena | `dejarun.admin` |
| `/dejarun arena tp [name]` | Takes you to base 1 of an arena | `dejarun.admin` |
| `/dejarun arena delete [name]` | Deletes an arena, after asking you to confirm | `dejarun.admin` |
| `/dejarun reload` | Reloads the config files, as long as no match is running | `dejarun.admin` |

Everyone has `dejarun.play` by default, operators have `dejarun.admin`. All commands tab-complete, and if you leave
out an argument, like a player or an arena, a menu opens to pick it.

<p align="center">
  <img src="docs/images/configuration.png" alt="Configuration" width="100%">
</p>

Everything is in `plugins/DejaRun/`, and each setting has a comment that explains it.

| File | What's in it |
|---|---|
| `config.yml` | Points to win, countdown, round length, pause between rounds, base radius, contact hitbox, flag colors, time to accept a challenge, leaderboard size, sidebar, menus and arena setup tools |
| `messages.yml` | All the texts, with their colors, clickable chat buttons and sidebar lines |
| `ghosts.yml` | Outline color of each player's ghosts, glow, names hidden during a match, armor and its color |
| `effects.yml` | Ghost trail, arena preview, look of the holographic menus, sounds |
| `arenas/` | One file per arena, with its world and both bases. Written by the plugin |
| `stats.yml` | Player statistics. Written by the plugin |

This is how `config.yml` starts:

```yaml
# Points needed to win a match.
points-to-win: 5

round:
  # Countdown before each round, with the players held in their base.
  countdown-seconds: 3
  # Longest a round can last. When time runs out nobody scores, and both runs still become ghosts.
  max-seconds: 30
  # Pause after a point or a draw, before the countdown of the next round.
  pause-seconds: 2
```

The files are checked when they load, and a bad value gives an error with the file, the key and what was found. If
that happens on `/dejarun reload`, the old settings stay. Changes take effect from the next match. After an update,
keys missing from your files are taken from the defaults in the jar.

<p align="center">
  <img src="docs/images/development.png" alt="Development" width="100%">
</p>

You need JDK 25 and Maven to build it:

```sh
mvn package
```

The jar ends up in `bukkit/target/DejaRun-<version>.jar`. The build also runs the tests, a bit over 300 of them with
JUnit 5, and Checkstyle with the rules in `checkstyle.xml`. If either fails, so does the build.

The project has three Maven modules:

| Module | What's in it |
|---|---|
| `api` | Public interfaces for ghosts, contact, flags, arenas, matches, sidebar, menus and the platform. No Bukkit types |
| `core` | The game itself: rules, commands, configuration and texts. It doesn't depend on Spigot, so it's tested without a server |
| `bukkit` | The Spigot and Paper side: players and worlds, ghosts as `Mannequin` entities, flags, scoreboards and menus made of display entities. It builds the jar |

The game never talks to Bukkit directly. It goes through its own platform interfaces, which the `bukkit` module
implements, and features talk to each other through internal events. A single game clock, ticked by the adapter on
every server tick, runs everything.

Parts that could be swapped out sit behind an interface. Ghosts, for example, are drawn by a `GhostRenderer`. The
current one uses `Mannequin` entities, and a different one, with packets or an NPC plugin, would be a new
implementation chosen with `implementation` in `ghosts.yml`.

---

Copyright (C) 2026 Lorenzo Cingano. Déjà Run is released under the GNU General Public License v3.0: you can use it,
change it and share it, as long as what you share stays under the same license. The full text is in [LICENSE](LICENSE).
