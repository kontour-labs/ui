# Design

What both libraries are made from, belonging to neither:

| | |
|---|---|
| `tokens/` | Colours, type, spacing, shapes, elevation, motion, sizing, and the geometry a brand adjusts |
| `strings/` | The English a component says on its own, and a chart |
| `icons.json` | The glyphs a component draws on its own |
| `fixtures/` | Test cases that both libraries run |
| `parity/` | The mapping between the two APIs, and the written exemptions |

## Changing something

**Change it here, not in either library**, and then run

```sh
python3 docs/checks/design-tokens.py --write
```

It writes the value into the Kotlin where it is used, leaving the comments round
it alone, and writes `tokens.css`, `tokens.ts`, `strings.ts` and `glyphs.ts` for
Svelte whole. Without `--write` it only compares, and fails if anything is out of
step: a value changed on one side, or a token that one side has and the other
does not. A new token is added to the Kotlin class and here, and the check says
if either was forgotten.

- **A reference is `{another.token}`.** `focusRing` in the high contrast schemes
  is `{accent.solid}`, so it follows the accent when an app changes it. Write a
  reference only where that is meant: two tokens that happen to be the same
  colour today are two values.
- **Colours are `#rrggbb` or `#rrggbbaa`**, the alpha last as CSS has it. Kotlin
  has it first, and the script turns it round.
- **A phrase names its places**, `Page {page} of {count}`. A translator's file
  numbers them, and `docs/checks/export-strings.py` does that. The phrases are
  lambdas in Kotlin, which a script can't write: change the lambda as well, and
  `DesignStringsTest` compares the two.
- **An icon is a Tabler icon's style and name**, or paths of its own. Changing one
  changes an import in `SystemIcons.kt`, so that is by hand, and the check says
  what it should be.
- **`tokens/shapes.json`'s `web` is measured, not chosen.** It is the CSS curve
  closest to the corner the Compose library draws, from
  `docs/checks/fit-corners.py`.
- **`fixtures/` are run by both libraries' tests**, so a case added there is a
  case for both. `contrast.json` is how contrast is measured, and `locale.json`
  how numbers, dates, times, lists, plurals and text are written: a case in it
  has to be one that every release of CLDR answers alike. `anchoring.json`
  is where a menu, a popover or a tooltip goes beside its anchor, as the Compose
  library places it. `dates.json` is the arithmetic a calendar counts in.
  `activity-grid.json` is which day each cell of an activity calendar is, where
  its months' names go, and which shade a count gets. `timelines.json` is which
  lane each branch of a history is in, what a journey has reached, and how a
  leg's dots and dashes fit the length it has.

[`parity.md`](../docs/building/parity.md) has the rule this folder is for.
