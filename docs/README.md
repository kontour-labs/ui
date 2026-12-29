# kui

One design system in two libraries that are kept the same: Compose Multiplatform
in [`compose/`](../compose), and SvelteKit in [`svelte/`](../svelte), new in
0.6.0. [`building/parity.md`](building/parity.md) is the rule
that links them, and [`building/svelte-port.md`](building/svelte-port.md) is how the
second came to be.

This page is about the Compose library, in [`compose/ui/`](../compose/ui): a custom
component library built directly on Compose Foundation.

## Why it exists

Kontour's apps share one look, with its own colours, type, motion and shapes. The
library keeps those in one place. An app can change the theme, and the conventions
are written down for whoever adds the next component.

## The mental model

Four layers. Each one only knows about the layers below it.

```
  components/  nav/  overlay/  sheet/     what you call
  ─────────────────────────────────────
  foundation/                            Text, Icon, Surface, Divider
  ─────────────────────────────────────
  interaction/  input/  a11y/  motion/   how it responds and who can use it
  ─────────────────────────────────────
  theme/                                 what it looks like
```

Three rules follow from that shape, and they are the whole system:

**1. Components read tokens, never literals.** No component contains a `Color`,
a `Dp` radius, or a duration. It reads `Theme.colours.surface`,
`Theme.shapes.medium`, `Theme.motion.default`. That indirection is what makes a
theme swappable, a contrast tier possible, and reduced motion automatic.

**2. Components describe intent, not mechanism.** A switch asks for
`FeedbackIntent.ToggleOn`, not a haptic constant. A sheet asks for
`Theme.motion.springGentle`, not a stiffness of 300. The platform-specific and
preference-specific translation happens once, in one place.

**3. Accessibility is structural, not a review checklist.** Contrast is asserted
by a test over every token pairing. Touch targets are enforced by a modifier
every interactive component applies. Focus rings appear based on tracked input
modality rather than a guess. None of these are things a contributor has to
remember — they are things the code does.

## Using it

```kotlin
import io.kontour.ui.theme.KontourTheme

KontourTheme {
    // everything in io.kontour.ui works in here, and only in here
}
```

Once, at the root. It follows the operating system's dark mode, contrast tier
and reduced-motion settings, and components outside it throw rather than falling
back to a default palette — [Theming](https://docs.kontour.io/ui/compose/theming)
says why, and how to override any of it.

## Where the documentation is

Two halves, split by who is reading.

### Using it — you are building a screen

**[docs.kontour.io/ui](https://docs.kontour.io/ui/)** has a page for every component, with a demo to
operate, compiled examples and a table of its parameters, and the guides. It is a
repository of its own, [`kontour-labs/docs`](https://github.com/kontour-labs/docs), which reads both libraries'
source and the two files in [`content/`](content): the
[changelog](content/changelog.md) and the [migration guide](content/migrating.md).

### Building it — you are adding to the system

That is what the rest of this directory is.

| | |
|---|---|
| [`building/parity.md`](building/parity.md) | Keeping the Compose and Svelte libraries the same: the rule and its exceptions |
| [`building/svelte-port.md`](building/svelte-port.md) | The plan for the Svelte library, and what was decided |
| [`building/contributing.md`](building/contributing.md) | The shape of a component, the naming rules, the checklist |
| [`building/haptics-policy.md`](building/haptics-policy.md) | What each control may play, and why |
| [`building/testing.md`](building/testing.md) | Every gate, what each one asks, and what they have caught |
| [`building/releasing.md`](building/releasing.md) | How a version reaches `maven.kontour.io`, and the one-time bucket, domain and token set-up |
| [`check-links.py`](checks/check-links.py) | Every link in the repository resolves |
| [`check-components.py`](checks/check-components.py) | What the Compose library's source has to be and no compiler says: haptics, cursors, focus traps, tokens, and a demo for every choice |
| [`pull-device-corners.py`](checks/pull-device-corners.py) | The per-device corner table, the check that it matches the data it was generated from, and the check that every codename it names is a device Google lists |

`pull-device-corners.py` is the one script with a network mode, and it is split
so that only the refresh needs one:

```sh
python3 docs/checks/pull-device-corners.py          # compare the table to the JSON
python3 docs/checks/pull-device-corners.py --write  # regenerate the Kotlin from the JSON
python3 docs/checks/pull-device-corners.py --pull   # re-fetch from LineageOS
```

`device-corners.json` is checked in and is what the table is built from, so the
default mode gates a contributor's tree with no token and no rate limit. Re-run
`--pull` when a new phone should be in it.

## Status

| Phase | | Status |
|---|---|---|
| 0 | Module scaffolding, all six targets | done |
| 1 | Tokens and theme | done |
| 2 | Foundation primitives and mechanisms | done |
| 3 | Actions — buttons, FABs, links | done |
| 4 | Selection controls | core built |
| 5 | Date and time | core built |
| 6 | Text editing | core built |
| 7 | Display and content | core built |
| 8 | Collections | done — `TreeList` deliberately skipped |
| 9 | Overlays | done, with `Select`, `Combobox`, `MultiSelect` and the text toolbar |
| 10 | Sheets | done |
| 11 | Navigation | done |
| 12 | Adaptive layout and motion | done |
| 13 | Contract suite, catalog, screenshot goldens, CI | done |
| 14 | Selection indicator, navigation rework | done |
| 15 | API consistency sweep | done |
| 16 | Slot APIs and the `+` vocabulary | done |
| 17 | Interaction defects, one nav bar, every catalog control live | done |
| 18 | Per-component renders, documentation split by audience | done |
| 19 | API consistency, the move to its own repository, neutral defaults | done |
| 20 | Render states, compiled examples, the API reference | in progress |
| 21 | New components — see [`svelte-port.md`](building/svelte-port.md) | not started |

## Verifying

```sh
compose/gradlew -p compose :ui:jvmTest :ui:checkNoMaterial :ui:checkApiConventions \
          :ui:checkKdocSamples :ui-catalog:jvmTest \
          :ui:compileIosMainKotlinMetadata \
          :ui-catalog:compileIosMainKotlinMetadata \
          :ui:dokkaGenerateHtml
python3 docs/checks/check-links.py
python3 docs/checks/check-components.py
```

All on the JVM without an emulator or a simulator — the contract suite,
`checkNoMaterial`, `checkApiConventions`, `EverythingRespondsTest`, the
screenshot goldens, every link in the repository, and every cross-reference in the KDoc. What each one asks,
and what each has caught, is in [`building/testing.md`](building/testing.md).

## The catalog

`Catalog()` in `:ui-catalog` is the showcase app: **kui**, running on all five
targets from one source. It has four places. **Components** has a page for each
one, in the documentation's groups, with a live example and a control for every
parameter worth turning; a control that would do nothing says what it needs.
**Apps** has the small apps, where the components have to work together.
**Theme** has the colours, type, shapes, spacing and motion, and **Tools** has
the readouts for a real device. The mark in the corner opens **About**, which is
written entirely with shipped components, and so is the
one place the system has to work as a document rather than as a form.

`ComponentPagesTest` fails when a public component has no page or a parameter
has no control, and `DemoRenderTest` when a control changes nothing.

The display settings, one press away on every page, are the switches that are hardest to check
by eye and easiest to get wrong — dark, high contrast, text size to 200%,
right-to-left, reduced motion, and a forced input modality — so a component can
be seen under each without changing a system setting.

The modality switch matters more than it looks: focus rings, hover, scrollbar
visibility and tooltip triggers all branch on it, and on a desktop host you
would otherwise only ever see the pointer branch.
