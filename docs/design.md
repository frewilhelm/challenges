# Design

How the app looks and behaves, and why. The [goal](goal.md) says what it does,
the [architecture](architecture.md) how it is built.

## Principles

- **Logging comes first.** It happens every week, everything else a few times a
  year. So logging gets the big buttons, and the rest stays out of the way.
- **Words before colors.** Whether you are on track is always written out.
  Color and the bar only make it faster to see.
- **Standard components.** The app uses Google's Material 3 wherever it can. It
  looks at home on the phone, supports dark mode and large text, and is less to
  build. Only the progress bar is drawn by hand, because Google's has no marks.

## Start screen

One card per challenge, in the order they were created. The picture shows the
mockup with sample data: the start screen, one challenge, and the start screen
in dark mode.

![Start screen with five challenges, the screen of one challenge, and the start screen in dark mode](images/screens.png)

- **Bar:** the tick shows where you should be by now, the ring is a milestone.
  If you are behind, the part up to the tick has its own color.
- **Plain words:** the card says "2 behind, should be 23 by now", "1 ahead" or
  "On track". The architecture calls this number the pace, but the app does not,
  because the word needs an explanation.
- **Bars instead of rings or big numbers:** we tried all three. The tick is
  harder to read on a ring, and cards with big numbers need a lot of scrolling.
- **Last entry instead of the days left:** it answers "did I already log this?".
  The days left are on the screen of the challenge.
- **Archive on finished cards:** a challenge that is done or has ended shows
  "Archive" there instead. This is how the start screen gets cleared in January.
  It is not in the place of the log button, where a double tap would archive by
  accident. Nothing is archived automatically, because you may want to go on
  after reaching the target.
- **New challenge is a "+" at the top.** A floating button, as many apps have
  it, would cover the log buttons of the cards below it.

## Logging

One tap logs 1 for today. What the button does depends on the challenge:

| Challenge | Button |
| :- | :- |
| Counted, such as books | "+1" |
| Measured in km, hours or pages | "+", asks for the amount |
| Target of 1, such as a scarf | Empty box, filled with a tick when done |
| Target reached | Stays, but less prominent |
| Not started or already ended | None |

- **The unit decides.** "+1" makes no sense for a run of 5.2 km. Choosing the
  unit from a short list avoids an extra setting. Everything else is counted and
  can have any word as its unit.
- **Late entries:** after the end, the screen of the challenge still offers to
  add one, dated within the challenge. Otherwise the last workout of December
  would be lost in January.
- **Undo:** every change can be undone for about ten seconds, because a single
  tap is easily a mistake. That is why logging needs no confirmation.

## Colors

- The colors come from the wallpaper of the phone, light or dark as the phone is
  set.
- All challenges share one color. In an early version each had its own, and red
  and green cards looked like bad and good by accident.
- A second color means "behind" and is used for nothing else. It is not the red
  for errors: being one workout behind is normal and not a mistake.

## Forms

- An error is shown at the field it belongs to, because a message at the top can
  be out of sight.
- The amount is selected when the form opens. Typing replaces it, so 5.2 does
  not become 15.2. Comma and point both work.
- Closing a form with unsaved changes asks first.
- An import asks first and says how many challenges will be replaced, and by how
  many.
- Deleting a challenge asks first and says how many entries it has. Archive and
  Delete are in the menu of the challenge, away from the form.

## Large text and screen readers

- Everything must work with text at twice the normal size. Fields next to each
  other move below each other then.
- A card is read as one piece: name, progress and whether you are on
  track. Its button says what it does, for example "Log 1: Work out".
- Buttons are at least 48 dp high and wide, as Android recommends.

## Languages

English and German. The phone decides which one is used, and also how dates and
numbers look.

## Left out of version 1

- **A chart of the progress:** the bar already shows whether you are on track,
  and a chart would be the largest piece drawn by hand.
- **Sorting, filters and a color per challenge:** not needed for a handful of
  challenges.
