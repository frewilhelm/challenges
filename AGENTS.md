# Agent instructions

Android app to track personal challenges. Read these before changing anything:

- [docs/goal.md](docs/goal.md): what the app does
- [docs/architecture.md](docs/architecture.md): how it is built
- [docs/design.md](docs/design.md): how it looks and behaves

If a change contradicts one of them, change the document in the same pull
request.

## Commands

| Command | What it does |
| :- | :- |
| `./gradlew build` | Everything the CI runs: builds the app, all tests, lint |
| `./gradlew :core:test` | Only the tests of the logic, takes seconds |
| `./gradlew :app:installDebug` | Installs the app on the connected phone |

Gradle needs JDK 21 and the Android SDK. Its folder is in `local.properties`
(`sdk.dir=...`), which is not in the repository, or in `ANDROID_HOME`.

## Rules

- No new libraries without asking. The app should need little maintenance.
- All versions are pinned in `gradle/libs.versions.toml`. Actions in workflows
  are pinned to a commit.
- `core` contains no Android code and no texts.
- The key that signs the app never goes into the repository.
