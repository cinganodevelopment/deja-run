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

This is the version for the EBLCraft network, where servers are instances that open and close as needed. Whoever joins
one waits in a small lobby until an opponent comes in, the match starts after a countdown, and once it's over both
players go back to the hub.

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
  <img src="docs/images/screenshot-flag.jpg" alt="A player carrying the flag home between the other player's ghosts" width="100%">
</p>

One of the players is carrying the orange flag home. The figures in white armor, outlined in orange, are the
opponent's earlier runs.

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
  glowing outline in the color of whoever ran them: light blue for who was already waiting in the lobby, orange for
  who came in second. They leave a smoke trail, thicker for recent runs, and a ghost that was carrying the flag still
  shows it.
- `/dejarun` opens a holographic menu right in front of you, visible only to you. Look at a button and click it.
  From there you can go back to the hub, check stats and the leaderboard, and manage arenas if you're an admin.
- Arenas are set up in game. Build the corridor, run `/dejarun arena create` and you get a set of tools in your
  hotbar: place the two bases, look at the preview, time a test run and watch it again as a ghost. Then save.
- During a match there are titles for the countdown and the points, an action bar with score and time left, a
  sidebar that changes between countdown, round and pause, a sound for everything that happens, and a quiet song of
  note block sounds in the background.
- Matches start on their own. The first two players in the lobby are paired and play in a free arena picked at random,
  and there can be as many matches at once as there are arenas. The lobby has its own sidebar, which says what you're
  waiting for and then counts down to the match, and its own music, made of note block sounds. Whoever arrives reads in
  the chat how to play.
- Whoever comes with a party plays against someone of that party. The first to arrive waits a few seconds for the
  others before playing against anyone else.
- Every match is reported to EBLInstanceAPI, so the network knows which servers have room. When a server is about to
  be closed, the matches already started are played to the end and whoever is still waiting goes back to the hub. An
  instance that gets close to the 10,000 matches EBLInstanceAPI allows asks to be replaced on its own.
- When a match is over and both players have left, EBLInstanceAPI gets its result: who won, the score, the arena and
  how long it lasted. VelocityChatManager can then announce it in the lobbies. Whoever wins because the opponent left
  counts as the winner there too.
- The server console tells every match live: who plays against whom and where, flags taken, ghosts touched, points and
  the winner.
- Matches played, matches won and points scored go to the database of the network through EBLStatsAPI, so every
  instance shows the same stats and the same leaderboard.
- Rules, timings, texts, colors, sounds, particles and menus are all in YAML files, and `/dejarun reload` picks up
  the changes. Every text the players see is in `messages.yml`, so the game can be translated.
- It runs on Paper, together with EBLInstanceAPI and EBLStatsAPI.

<p align="center">
  <img src="docs/images/installation.png" alt="Installation" width="100%">
</p>

You'll need a Paper server on Minecraft 26.3 or later with Java 25, behind a Velocity or BungeeCord proxy, and
EBLInstanceAPI 0.3.0 and EBLStatsAPI 1.0.0 installed on it.

1. In the `config.yml` of EBLInstanceAPI leave `multi-arena: auto`. If the file has `true`, that works too.
2. Put `DejaRun-EBLCraft-<version>.jar` in the `plugins` folder and restart the server. On first start the plugin
   creates `plugins/DejaRun/` with its config files.
3. In `plugins/DejaRun/config.yml`, write under `lobby.hub.server` the name the hub has in the configuration of the
   proxy.
4. Stand where players should arrive and run `/dejarun lobby set`. Until you do, they arrive at the spawn of the world.
5. Build as many corridors as the matches you want to run at once, about 9 by 30 blocks each. Stand in one, run
   `/dejarun arena create <name>`, use the hotbar tools to place base 1 at one end and base 2 at the other, try a test
   run if you like, and save.
6. Players see an arena by the name you gave it, until you choose another with `/dejarun arena rename <name> <display
   name>`. It can have spaces and colors, like `&cRed Canyon`.
7. Set `max-players` in `server.properties` to two players per arena. With fewer some arenas stay empty, with more
   somebody waits for an arena to be free.

Parties come from Instance Manager, together with the reservation of each player. Where there isn't one everyone
counts as having come alone.

Every instance needs the same worlds and the same `plugins/DejaRun/`. Prepare them in a workspace, a server with
`kind: WORKSPACE` in the `config.yml` of EBLInstanceAPI: matches never start there, and whoever joins keeps their
inventory and game mode and stays where they are. To play a match before going live use a staging instance or, on a
server of your own that nobody else can reach, `kind: GAME` with `local-development-only: true`.

On any other server no match starts while someone is setting up an arena. Countdowns stop and players wait for the
setup to end, while the matches already started go on.

Stats need nothing else on the instances opened by Instance Manager, which configures EBLStatsAPI by itself. They're
only saved where EBLStatsAPI has the role `MINIGAME`: on a staging server you can play, but the results don't count,
and the console says so when the server starts.

The game has three stats: `games_played`, `wins` and `points`. Wherever EBLStatsAPI and PlaceholderAPI are installed
you can show them with a placeholder, like `%eblstats_<game>_wins_top_1_name%` for the first of the leaderboard.
`<game>` is the `mode` of EBLInstanceAPI.

When a match ends its arena stays closed until the database has the results, so an instance is never closed with some
still to save. If the database doesn't answer the plugin keeps trying, and writes in the console which match it's
waiting for.

Instance Manager keeps an instance where somebody played until it's told that the results are saved. The plugin tells
it once the last match is over, if you give it a credential:

1. In the panel open Instance Manager, then Credentials, and issue one with the scope "Result exporter". It asks for the
   UUID of the mode, which is the `mode_id` you find when you inspect one of its instances.
2. Write the token under `instance-manager.token` in the `plugins/DejaRun/config.yml` of the template and publish it.

The token works like a password, but all it can do is confirm results of that mode. Without it, or if some results may
not have been saved, the instance stays in draining until someone confirms them from the panel. The console says so.

Outside a workspace, joining the server empties the inventory and puts players in adventure mode, admins included.
Admins get paired like everyone else.

Only players with the permission `dejarun.build` can break and place blocks, whatever their game mode, and this goes for
workspaces too. Give it to your builders if they aren't operators.

<p align="center">
  <img src="docs/images/commands.png" alt="Commands and permissions" width="100%">
</p>

| Command | What it does | Permission |
|---|---|---|
| `/dejarun` | Opens the main menu. From the console it shows the help | everyone |
| `/dejarun help` | Lists the commands you can use, clickable in chat | `dejarun.play` |
| `/dejarun leave` | Goes back to the hub from the lobby. During a match, gives the win to your opponent first | `dejarun.play` |
| `/dejarun stats [player]` | Matches played, won and points, yours or those of someone on the same server | `dejarun.play` |
| `/dejarun top` | Top players by wins | `dejarun.play` |
| `/dejarun lobby set` | Makes players arrive where you're standing | `dejarun.admin` |
| `/dejarun arena` | The arenas and their state, and a button to make a new one | `dejarun.admin` |
| `/dejarun arena create [name]` | Sets up a new arena. Without a name it asks for one in chat | `dejarun.admin` |
| `/dejarun arena edit [name]` | Moves the bases of an arena | `dejarun.admin` |
| `/dejarun arena rename [name] [display name]` | Changes the name players see. Without the new one it shows the current one | `dejarun.admin` |
| `/dejarun arena tp [name]` | Takes you to base 1 of an arena | `dejarun.admin` |
| `/dejarun arena delete [name]` | Deletes an arena, after asking you to confirm | `dejarun.admin` |
| `/dejarun reload` | Reloads the config files, as long as no match is running and all the results are saved | `dejarun.admin` |

Everyone has `dejarun.play` by default, operators have `dejarun.admin` and `dejarun.build`. All commands tab-complete,
and if you leave out an argument, like a player or an arena, a menu opens to pick it.

<p align="center">
  <img src="docs/images/configuration.png" alt="Configuration" width="100%">
</p>

Everything is in `plugins/DejaRun/`, and each setting has a comment that explains it.

| File | What's in it |
|---|---|
| `config.yml` | Points to win, countdown, round length, pause between rounds, base radius, contact hitbox, flag colors, countdown in the lobby, wait for the party, hub, leaderboard size, names of the stats, credential for Instance Manager, sidebar, match log in the console, menus and arena setup tools |
| `messages.yml` | All the texts, with their colors, clickable chat buttons, sidebar lines and what the console says of the matches |
| `ghosts.yml` | Outline color of each player's ghosts, glow, names hidden during a match, armor and its color |
| `effects.yml` | Ghost trail, arena preview, look of the holographic menus, music of the lobby and of the matches, sounds |
| `lobby.yml` | Where players arrive. Written by the plugin |
| `arenas/` | One file per arena, with its world, both bases and `display-name`, the name players see. Written by the plugin |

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

You can also write `display-name` in the file of an arena by hand, between quotes if it starts with a color, and then
run `/dejarun reload`:

```yaml
world: world
display-name: "&cRed Canyon"
```

The files are checked when they load, and a bad value gives an error with the file, the key and what was found. If
that happens on `/dejarun reload`, the old settings stay. Changes take effect from the next match. After an update,
keys missing from your files are taken from the defaults in the jar.

<p align="center">
  <img src="docs/images/development.png" alt="Development" width="100%">
</p>

You need JDK 25 and Maven to build it, with the API of EBLInstanceAPI and EBLStatsAPI in your local Maven repository. To
put them there, run this in a clone of EBLInstanceAPI:

```sh
mvn -pl api -am clean install
```

and this in a clone of EBLStatsAPI:

```sh
mvn clean install
```

Then, here:

```sh
mvn package
```

The jar ends up in `bukkit/target/DejaRun-EBLCraft-<version>.jar`. The build also runs the tests, over 350 of them with
JUnit 5, and Checkstyle with the rules in `checkstyle.xml`. If either fails, so does the build.

The project has three Maven modules:

| Module | What's in it |
|---|---|
| `api` | Public interfaces for ghosts, contact, flags, arenas, matches, sidebar, menus and the platform. No Bukkit types |
| `core` | The game itself: rules, commands, configuration and texts. It doesn't depend on Spigot, so it's tested without a server |
| `bukkit` | The Spigot and Paper side: players and worlds, ghosts as `Mannequin` entities, flags, scoreboards and menus made of display entities, and the link with EBLInstanceAPI, EBLStatsAPI and the proxy. It builds the jar |

The game never talks to Bukkit directly. It goes through its own platform interfaces, which the `bukkit` module
implements, and features talk to each other through internal events. A single game clock, ticked by the adapter on
every server tick, runs everything.

Parts that could be swapped out sit behind an interface. Ghosts, for example, are drawn by a `GhostRenderer`. The
current one uses `Mannequin` entities, and a different one, with packets or an NPC plugin, would be a new
implementation chosen with `implementation` in `ghosts.yml`.

Songs are written in code, one class per song in the `music.song` package of `core`. Each has a track per instrument,
where `F#4*2 A4+C#5 -` is a note held for two steps, two notes together and a rest. To add one, implement `SongFile`, put
it in the list in `Game` and write its id under `lobby-music.song` or `match-music.song` in `effects.yml`.

---

Copyright (C) 2026 Lorenzo Cingano. Déjà Run is released under the GNU General Public License v3.0: you can use it,
change it and share it, as long as what you share stays under the same license. The full text is in [LICENSE](LICENSE).
