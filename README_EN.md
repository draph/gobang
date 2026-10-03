# Gobang (五子连珠)

English | [简体中文](README.md)

![Java](https://img.shields.io/badge/Java-21-orange)
![Gradle](https://img.shields.io/badge/Gradle-Wrapper-02303A)
![License](https://img.shields.io/badge/License-MIT-blue)

A 15×15 Gomoku (Five-in-a-Row) desktop game built with Java Swing. It supports local two-player and human-vs-AI games, saving and replaying games, and offers four AI difficulty levels, forbidden-move rules, and background/music settings.

<p align="center">
  <img src="docs/images/main.jpg" width="720" alt="Main window">
</p>

## Features

- **Game modes**: local two-player or human vs. AI, with four difficulty levels (Beginner, Amateur, Professional, Master)
- **Complete rules**: black's forbidden moves (double-three, double-four, overline) can be toggled; white is unrestricted; five in a row wins
- **Game actions**: new game, undo, pause/resume, resign, end; replay the finished game step by step, with auto-play
- **Save & load**: `.save` files with a built-in file browser (directory shortcuts and overwrite confirmation)
- **Move record**: a side panel lists every move, and can be shown together with board coordinates and move numbers
- **Look & sound**: three Chinese-style backgrounds, a background music playlist, move/result sound effects, and result-stamp and winning-line animations
- **Clocks**: each side is timed independently

## Screenshots

| Human vs. AI (AI thinking) | Game over: winning line and stamp |
| :---: | :---: |
| ![AI thinking](docs/images/ai-thinking.jpg) | ![Game over](docs/images/finish.jpg) |

| Replay | Save game |
| :---: | :---: |
| ![Replay](docs/images/replay.jpg) | ![Save dialog](docs/images/save-dialog.jpg) |

| Move record | Settings sidebar |
| :---: | :---: |
| ![Move record](docs/images/record.jpg) | ![Settings](docs/images/settings.jpg) |

## Requirements

- JDK 21
- Windows, macOS, or Linux desktop environment

## Build & Run

Run from the repository root:

```sh
./gradlew build
./gradlew run
./gradlew test
```

On Windows use `gradlew.bat`. The first Gradle Wrapper run downloads Gradle. Always start the game from the repository root so it can find the local music and runtime data directories.

For a distributable build:

```sh
./gradlew installDist   # output: build/install/gobang/bin/gobang
./gradlew distZip       # output: build/distributions/gobang-1.0.0.zip
```

The application reads music, configuration, and saves relative to the working directory it is started from; the distribution scripts will use or create `music/`, `config/`, `save/`, and `logs/` in that directory.

## How to Play

- Click `AI` / `1v1` in the title bar to switch game modes, and click the difficulty label to change the AI level.
- The right panel provides new game, undo, pause/resume, resign, end, and replay; save and load are located below.
- Click the current track name in the title bar to choose music; the icons next to it toggle music and sound effects, and the gear icon opens the settings sidebar.
- The settings sidebar toggles board coordinates, move numbers, forbidden-move rules, and the move-record panel; the bottom shows the version, author, and license information.
- The window has no system title bar: drag anywhere on the game area to move it.

## Rules & AI

The board is 15×15. Players take turns placing stones, and the first to connect five stones in a row wins. When forbidden moves are enabled, black may not play an overline, double-three, or double-four; white is not subject to these restrictions. The game also supports AI difficulty selection, undo/replay, and game records.

The AI offers four levels: Beginner, Amateur, Professional, and Master. Search checks immediate wins and forced defenses, and uses shape evaluation, VCF threat search, and opening knowledge; each level uses different search depths, candidate counts, and budgets. Opening knowledge is integrated, but the production opening book currently contains no theoretical positions.

## Runtime Directories

| Directory / file | Purpose |
| --- | --- |
| `config/application.properties` | User settings (difficulty, forbidden rules, background, music, etc.); created on first run, delete it to restore defaults |
| `save/` | Default directory for game saves (`.save` files) |
| `logs/gobang.log` | Runtime log; rotated logs are kept in `logs/archive/` |
| `music/` | Background music directory, scanned at startup for MP3 files |

All paths are relative to the **working directory used to start the game**, so start it from the directory whose data you want to use—usually the repository root. `config/`, `save/`, and `logs/` are ignored by Git.

## Background Music

Put local MP3 files into the `music/` folder in the project root. The game scans it at startup and adds the tracks to the playlist; files added while the game is running are only recognized after a restart. Click the current track name in the title bar to open the list and switch tracks.

## Music Credit

- 中国风 (Chinese Style): by 崔辉 (Cui Hui), licensed CC-BY, source: [ear0.com](https://www.ear0.com/sound/39420)

## FAQ

- **No background music**: make sure there are readable MP3 files in `music/`; the folder is scanned only at startup, so files added later require a restart.
- **"Cannot load configuration" on startup**: start the game from the repository root (or the directory whose data you want to use); the default configuration is generated automatically on first run.
- **Fonts differ from the screenshots on Linux**: the UI prefers "STXingkai / STKaiti" and falls back to system default fonts when they are missing; this does not affect gameplay.
- **Older save files fail to load**: saves are validated for structure and move-list consistency, so not every historical file is guaranteed to be readable; use saves created by the current version.
- **The game pauses after an AI move failure**: the game pauses and shows a message when AI search fails; check `logs/gobang.log` for details.

## Project Structure

```text
src/main/java/com/efun/gobang/
├── ai/        AI search, evaluation, and opening knowledge
├── control/   Game and replay control
├── record/    Game state and save persistence
├── ui/        Swing UI components
└── app/ config/ params/ media/ util/ constant/   Startup wiring and shared services
src/main/resources/   Images, sounds, default configuration, and opening book
```

## Contributing

Please report issues or suggestions via [Issues](https://github.com/draph/gobang/issues). For pull requests, describe the purpose of the change and list the validation commands and results. Screenshots or a short recording are appreciated for UI changes.

## License

The project's own code is licensed under the [MIT License](LICENSE). Third-party assets keep their respective licenses; see the music credit above.
