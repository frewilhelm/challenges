# Goal

Challenges is an Android app for tracking personal challenges. It targets
Android 17.

## What a challenge is

A challenge is something to reach by a date. It has a name, a target number, a
start date and an end date:

- Read 5 books in 2027.
- Do 52 workouts in 2027.
- Knit a scarf in 2027. The target is 1, so it is either done or not done.

You make progress by logging entries. An entry has a date and counts as 1 unless
you enter another amount, so "run 500 km" works too. It can have a note, such as
the title of a book.

A challenge can have milestones. A milestone is a smaller target on the way,
with its own date: "26 workouts by 30 June".

## Version 1

- Create, edit, archive and delete challenges.
- Log an entry with one tap, and correct or delete it later.
- See the progress: what is done, what is left, and whether you are on pace.
- Add milestones to a challenge.
- Export all data to a file and import it again.
- Get a reminder as a notification when you fall behind. This is built last; the
  app is useful without it.

## Low maintenance

The app should keep working when nobody touches the repository for a year or
more.

- No server, no account and no network access. Data leaves the device only as an
  export, or in Android's backup, encrypted so that Google cannot read it.
- As few dependencies as possible. Use what Android ships first; anything else
  needs a reason.
- Versions are pinned and updated only when there is a reason to.

## Out of scope

- iOS and the browser. The challenge logic stays separate from Android code, so
  that both remain possible.
- Home screen widget.
- Accounts, sync and sharing.
- The Play Store, which requires regular updates.
