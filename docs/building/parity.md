# Keeping the two libraries the same

Kontour UI is one design system in two libraries: Compose Multiplatform in
[`compose/`](../../compose/CLAUDE.md), and SvelteKit in
[`svelte/`](../../svelte/CLAUDE.md). An app on one and a website on the other
should look and behave like the same product, and someone who knows one library
should be able to guess the other.

That only lasts if it is kept up with every change, so it is a rule.

## The rule

**Nothing is added to one library without the other.** A component, parameter,
variant, state, token, string or default goes into both in the same pull
request, or it doesn't go in. Changing one or removing one is the same.

There are three exceptions, and no others:

| | For example |
|---|---|
| A fix for a fault only one framework has | Compose's web canvas dropping a touch, or a Svelte effect that runs twice |
| A change a framework's own upgrade forces | Compose 1.13 renaming a type, or a SvelteKit major replacing a function |
| Something that can't exist on the other side | Android's predictive back, or a form that works before JavaScript loads |

"Only one app needs it" and "the other side can follow later" are not
exceptions. If a feature is worth having it is worth having twice, and if it
isn't worth writing twice, that is a reason to doubt it.

### A fix

Most faults are in the design rather than in a framework: a menu that opens off
the screen, a slider whose last step can't be reached. **Look for the fault in
the other library before calling it one-sided.** If it is there, fix both. If it
isn't, say so in the commit message, so that the next person knows it was
checked.

## What has to match

| Has to match | May differ |
|---|---|
| Which components exist, and what they are for | How a component is built inside |
| Parameter names and what they do | The idiom they are written in, as below |
| Variants, sizes, styles and tones | |
| Tokens, and a component's own measurements and defaults | A size the platform sets, such as the minimum touch target |
| The words a component says on its own | |
| States: disabled, loading, error, empty, high contrast, reduced motion | How a state is detected |
| Roles, names and announcements | The mechanism, semantics or ARIA |
| Gestures, detents and springs | Anything the browser already does: scrolling, selecting text, following links |
| The demos, and a documentation page covering both | |

## The same thing in each idiom

Both libraries should read as though written by someone at home in that
framework. These differences are expected, and aren't exceptions. The rows
marked *proposed* are settled when the first components are reviewed.

| Compose | Svelte | |
|---|---|---|
| `onClick` | `onclick` | DOM events are lowercase attributes |
| `value` and `onValueChange` | `bind:value`, and `onValueChange` | *Proposed* |
| `rememberSheetState(…)` | `new SheetState({…})` | *Proposed*. The same members and verbs |
| `ButtonVariant.Primary` | `variant="primary"` | *Proposed* |
| `modifier` | `class` and `style` | On the outermost element in both. Other attributes go on the control inside, `<input>` for a `TextField` |
| `Modifier.pressable()` | `{@attach pressable()}` | |
| `Modifier.selectionIndicatorItem(…)` | `{...selectionIndicatorItem(…)}` | Where the server has to write it, attributes to spread |
| `enabled = false` | `disabled` | *Proposed*. HTML's word |
| `contentDescription` | `aria-label` | *Proposed* |
| `ButtonVariant.DestructiveGhost`, `ButtonSize.XSmall` | `destructiveGhost`, `xSmall` | *Proposed*. The entry's name with a small first letter |
| `Text("…", style = …)` | `<Text textStyle="…">…</Text>` | *Proposed*. HTML owns the word `style` |
| `colour: Color` | A token's name, `"accent.solid"`, or any CSS colour | *Proposed*. Shapes and shadows are the same |
| `ListItem(onClick) { +"…"; supporting { } }` | `label`, `supporting`, `leading` and `trailing` as props | *Proposed*. Each a string or a snippet |
| `colours = ButtonDefaults.colours(container = …)` | `colours={{ container: … }}` | *Proposed*. Whatever is left out is the variant's |
| A slot, and `+"text"` in it | A snippet, or a string | |
| A builder's calls, `item { }` | Child components, `<MenuItem>` | |
| `Modifier.atFullHeight(Top)`, `part { }` in a sheet | `<FloatingControl atFullHeight="top">`, `<SheetPart>` | *Proposed*. What a scope adds to its content is a component round it |
| `onClose = null` | `onClose={null}` | Leaving it out keeps the default close button |
| `Modifier.tooltip("…")` | `{@attach tooltip('…')}` | It finds the host and the theme by itself |
| `Theme.colours.surface` | `var(--k-colour-surface)`, `useTheme()` | |
| `Dp`, `Duration` | Numbers: pixels, milliseconds | |
| `val tap = rememberTapFeedback()`, `tap()` | `const feedback = useFeedback()`, `feedback.tap()` | *Proposed*. The same for `toggle(on)`. A `DetentTicker` or `HoldFeedback` is made with `new` |
| `HapticEffect.Tick(0.5f)` | `{ kind: 'tick', strength: 0.5 }` | *Proposed*. A sealed class of values is plain data |
| `NavBar { item(…) { }; section { } }` | `<NavBar><NavItem href="/stops" />…` | *Proposed*. A destination is a link, and knows from `KontourKit` whether it is the page that is open |
| Navigation 3's strategies, `rememberPageTransitionStrategy()` | `<KontourKit>` in the root layout, and `data-k-page` on the element that holds the page | *Proposed*. The way back and which way a page moves come from the app's routes |
| `BackHandler` closing an open sheet | `new OverlayHistory('filters')`, and `bind:visible={filters.visible}` | *Proposed*. In a browser, back is a step in the history |
| `interactionSource` | None: CSS has hover, focus and active | |

Spelling is British in both: `colour`, never `color`, except where HTML or CSS
owns the name.

## Adding something to both

1. **Settle the name and the behaviour once**, before writing either. Check
   the words in [`contributing.md`](contributing.md#the-words): they are both
   libraries' words.
2. Put a new token or string in `design/`, not in either library.
3. Write it in both, with its demo, tests and sample on each side.
4. Write one documentation page, with an example for each: [`pages.md`](pages.md).
5. Add one changelog entry. Say *Compose* or *Svelte* in it only when it isn't
   about both.

## An exception

Write it down where the check can see it: an entry in
`design/parity/exemptions.json` with the side it is on, the kind and a reason
that would convince someone who wasn't there.

## How it is enforced

A check compares the two libraries' components, parameters, variants, defaults,
tokens and strings, and fails on a difference that isn't in the mapping or the
exemptions:

```sh
python3 docs/checks/check-parity.py              # what CI runs
python3 docs/checks/check-parity.py --summary    # what is ported and what isn't
```

It reads two manifests, which are committed so that it needs neither toolchain.
**After changing a public API, write that side's again:**

```sh
compose/gradlew -p compose :ui:updateParityManifest
node svelte/scripts/api-manifest.mjs --write
```

What the port hasn't reached is listed under `pending`, by phase. Porting a
component deletes its name there: the check fails while a name is both pending
and present. `--release` fails while there are any at all, and 0.6.0 waits for it.

Tokens and strings are held by `docs/checks/design-tokens.py`, which has
[its own page](../../design/README.md).

## Until 0.6.0

The Svelte library is being ported, so the Compose library takes **fixes only**,
released as 0.5.x. New components and new API wait: otherwise what the port has
to reach keeps moving. A fix to something already ported goes into both.
