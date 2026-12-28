<img src="src/main/resources/assets/egg-timer/icon.png" width="96" align="right" alt="">

# Egg Timer

Kitchen timers for Minecraft: get a ping when the furnace, the crops or your tea is ready.

![Screenshot](docs/screenshot.png)

## What it does

- `/timer 10m furnace` starts one, `/timer 1h30m`, `/timer 90s` and `/timer 5` (minutes) work too.
- The next ones to ring count down in the corner of the screen.
- When one is done it rings and shows a message, in every world and on every server.
- `/timer list` shows them all, `/timer stop furnace` or `/timer stop all` removes them.
- Timers survive leaving the world and restarting the game.

## Good to know

- Client side only: the server never sees your timers.
- They run in real time, also while the game is paused or closed.
- English and Turkish.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar from [Releases](https://github.com/wKerem-tech/egg-timer/releases) in your `mods` folder.

## Build

`./gradlew build` needs Java 25 for Gradle and Java 21 for the mod, and puts the jar in `build/libs`. `./gradlew runClientGameTest` starts the real game and plays through the mod; the same test runs on every push.

## License

[MIT](LICENSE). The code was written with [Claude Code](https://claude.com/claude-code).
