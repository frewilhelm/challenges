# Architecture

How the app is built, and why. The [goal](goal.md) says what it does, the
[design](design.md) how it looks and behaves.

## Overview

| Part | Choice |
| :- | :- |
| Android version | Android 17 (API level 37), as both minimum and target |
| Language | Kotlin |
| UI | Jetpack Compose with its Material 3 components |
| Storage | One JSON file in the app's private folder |
| Reminders | Android's own alarms and notifications |

The code has two modules:

```text
core/         challenges, progress, pace, what to remind of
app/
  ui/         screens
  storage/    reading and writing the file, export, import
  reminders/  alarm and notification
```

`app` uses `core`, never the other way round. `core` is plain Kotlin without
Android code, so it can be tested on a computer.

## Data

```text
Challenge     id, name, target, unit, start, end, archived
  Milestone   target, date
  Entry       id, date, amount, note
```

- `unit` is `km`, `hours`, `pages` or the user's own word, which can be empty.
  For the first three, the app asks for the amount instead of logging 1.
- `note` is optional.
- Dates are calendar days without a time, so time zones do not matter.
- Amounts are whole numbers of hundredths: 1 workout is 100, 5.2 km is 520.
  Adding up decimal numbers would cause rounding errors.
- Milestones lie between start and end. A later one has a higher target, and all
  are below the target of the challenge.
- An entry is dated between the start and end of its challenge, and not in the
  future. This is checked only when the date is new or changed.
- Start and end can be changed at any time. Existing entries still count, and a
  milestone outside the new dates has to be changed first.
- Names, units and notes have a maximum length and numbers a maximum size, far
  above normal use. This keeps the calculations safe from broken imports.
- Archiving hides a challenge and stops its reminders. Deleting removes it with
  all its entries, after a confirmation.

Progress, pace and state are never stored, only calculated. Correcting an old
entry therefore corrects everything that depends on it.

- **Progress:** the sum of all entries, compared to the target.
- **Pace:** where the progress should be by now. It rises evenly from the start
  to the first milestone, from there to the next one, and finally to the target
  at the end. It is rounded down to a whole number. Only days that are over
  count, so a new challenge starts at 0. For 52 workouts in 2027 without
  milestones, the pace on 30 June is 25. A target of 1 has no pace.
- **Behind:** the progress is lower than the pace.
- **Milestone:** reached when the progress is at least its target, overdue when
  its date has passed before that.
- **Challenge:** running from its start, done when the progress is at least its
  target, and not reached when its end has passed before that. It stays on the
  start screen until it is archived. Moving the end to a later date makes it run
  again.

## Storage

All data is in one JSON file. The app reads it at the start, keeps the data in
memory and writes the whole file after every change. This is fast enough for the
few thousand entries to expect, and simpler than a database.

```json
{
  "formatVersion": 1,
  "challenges": [
    {
      "id": 1, "name": "Work out", "target": 5200, "unit": "workouts",
      "start": "2027-01-01", "end": "2027-12-31", "archived": false,
      "milestones": [{ "target": 3000, "date": "2027-06-30" }],
      "entries": [{ "id": 1, "date": "2027-01-04", "amount": 100, "note": "" }]
    }
  ]
}
```

- A save writes a new file and then replaces the old one (Android's
  `AtomicFile`), so a crash does not leave half a file.
- The app reads all older format versions and refuses newer ones.
- If the file is broken, the app says so and offers an import. It does not
  overwrite the file on its own.

**Export and import:** an export is an unencrypted copy of this file, saved with
Android's file picker. An import checks the whole file first, asks for
confirmation and then replaces all data.

**Backup:** Android's automatic backup to the user's Google account is on, but
only if it can be encrypted so that Google cannot read it
(`disableIfNoEncryptionCapabilities`). This needs a screen lock. Android keeps
only the newest copy, so a mistake reaches the backup too. An older export is
the way back.

## Screens

- **Challenges:** the start screen. Shows each challenge with its progress and
  pace, and a button to log progress while it is running. Archived challenges,
  export and import are reached from here. If notifications are off, it says so
  and lets the user turn them on.
- **Challenge:** progress, milestones and entries of one challenge. Entries can
  be added with another amount, date or note, corrected and deleted. The
  challenge can be archived or deleted.
- **Edit challenge:** create or change a challenge and its milestones.

One object, the store, holds all data. Screens show what is in the store and
call it to make changes, and the store saves the file. With three screens, this
needs no navigation or dependency injection library.

- **Undo:** the store keeps the data as it was before the last change, also
  before an import, and can go back to it.
- **Today:** the app reads the date again when it comes back to the screen and
  when something is logged, so it is right even if it stayed open overnight.
- **Texts:** they are in Android's text files, one per language. `core` contains
  none. It returns a state such as "behind by 2", and `app` puts it into words.

## Reminders

Every Monday at 9:00, the app checks all running challenges and shows one
notification with those that need attention:

- A challenge is listed if it is behind and its pace has gone up since the last
  check. 52 workouts can come up every week, 5 books only about every ten weeks.
- Every challenge that is not done is listed once more one month before its end.
  Without this, the last of 5 books would never come up, because the pace only
  reaches 5 when the year is over.
- A challenge with a target of 1 is also listed halfway through.

How it works:

- The app does not have to be open. It gives Android an alarm for the next
  Monday, and Android starts the app in the background for the check.
- `core` decides which challenges to list. `app` sets the alarm and shows the
  notification.
- Android cancels alarms when the phone shuts down. The app sets the alarm again
  after a restart and whenever it is opened.
- Two things stop the reminders until the app is opened again. One is a "force
  stop" in Android's settings. The other is not using the app for a few months:
  Android then pauses it and takes back the permission for notifications. The
  user can turn off this pausing for the app in Android's settings.
- The date of the last check is stored apart from the data. A check that was
  missed while the phone was off is made up afterwards.
- The alarm may come a little late. Exact alarms need an extra permission.
- Notifications are off until the user allows them. The app asks when the first
  challenge is created. Everything else works without them.

## Security

The app has no server, no account and no network access. What remains is the
import and the phone itself.

- **Import:** the file is not trusted. Files over 10 MB are refused, and
  the content goes through the same checks as typed input. A single error
  rejects the whole file, and the existing data stays as it is. Only the limits
  for the dates of entries do not apply. Otherwise the app could reject its own
  export, for example after the end of a challenge was moved.
- **Release build:** this is the one for daily use. A development build lets a
  computer connected for debugging read the data. It has its own ID
  (`io.github.frewilhelm.challenges.dev`), so both can be installed and never
  share data.

Two risks are accepted. Pinned libraries get no automatic security fixes, which
matters little without network access. And there is no extra lock in the app,
because the screen lock of the phone protects the data.

## Build

Gradle builds the app. All versions are pinned: libraries and plugins in
`gradle/libs.versions.toml`, Gradle itself in its wrapper.

- **In the app:** only Kotlin and Compose. JSON, alarms and notifications are
  part of Android.
- **In tests only:** JUnit, and the `org.json` library, because Android's own
  version of it does not run on a computer.
- **CI:** GitHub Actions runs `./gradlew build` for every pull request and after
  every merge to `main`. This builds the app, runs all tests and lint, Android's
  own code check. The workflow has read access only and no secrets, because the
  signed release is not built there.
- **Release:** `release.sh` builds it on a computer and signs it. It asks for the
  password of the key, so neither is stored in the repository. Android only
  installs an update that is signed with the same key. If the key is lost, the
  app has to be uninstalled first, which deletes its data. An export saves it.

## Tests

- `core`: unit tests for progress, pace, states and the Monday check.
- `storage`: unit tests for saving and reading back, importing an export, older
  format versions, and broken or manipulated files.
- Screens and notifications are checked by hand on a phone.

## iOS and browser

Nothing is prepared for them beyond the separate `core`. Kotlin and Compose
support both, so `core` and most of the screens could be reused. Storage and
reminders would be new for each platform, and `core` would need a replacement
for Java's date classes, which it uses to avoid a dependency.
