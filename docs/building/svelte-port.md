# The Svelte port: the plan for 0.6.0

0.6.0 adds a second library: Kontour UI for SvelteKit, made of native web
components rather than a canvas. It adds nothing new to the Compose library.
From then on the two are one design system in two frameworks, and a change to
one is a change to both.

Written 2026-12-22 against 0.5.19. *Decided* means Aaron chose it that day;
*proposed* means nobody has objected yet.

**Where it is:** phases 0 to 7 are done, and everything in the Compose library is in
the Svelte one or has its reason in `design/parity/exemptions.json`: the layout, the
parity rule and its check, the foundations, the everyday components, the overlays and
sheets, navigation with `ui-kit`, the docs site, the collections and dates, and the
large ones (the event calendar, the charts in a package of their own, the timelines,
the carousel, the coachmarks and the command palette). Phase 8, the release, is what is
under way: [`releasing.md`](releasing.md) has how both libraries go out on one tag, and
what has to be done by hand on npm first. The docs site is
`packages/ui-docs`, with [`pages.md`](pages.md) on how a page says things about
both libraries. The old site's gTurbo theme, and its settings for input modality
and a pseudo-locale, are not in it. `status` is moved over on a branch of its own,
which waits for the packages to be on npm.

## What was decided

| | |
|---|---|
| 0.6.0 ships when | Everything is ported or exempted in writing. `0.6.0-alpha.N` goes out along the way |
| Fidelity | The same tokens, sizes, shapes, states, springs and gestures. Where the browser already does a job (scrolling, selection, links, fields, back), the browser does it |
| Frameworks | SvelteKit 3 only, so Svelte 5.57.1+, Vite 8, TypeScript 6+ |
| Browsers | About two years back. Newer CSS is used where present, with a fallback that works |
| Built on | Native HTML and our own code. No runtime UI dependency |
| Styling | CSS variables and scoped styles. No Tailwind |
| Regions | Snippets, and a region also takes a plain string |
| Spelling | British, as in Compose: `colour`, `--k-colour-surface` |
| Packages | `@kontour-labs/ui`, `ui-charts`, `haptics` and `ui-kit`, on npm |
| Versions | One version and one tag for both libraries |
| Tokens and strings | Neutral files in `design/` that generate both sides |
| Parity | CI fails on a mismatch that has no written exemption |
| Phone-only features | Exempted, with reasons. Touch features that suit a mobile browser are ported |
| Squircles | `corner-shape` where the browser has it, plain rounded corners elsewhere |
| Icons | Any Tabler Svelte icon; the library's own glyphs are bundled and replaceable |
| Fonts | Self-hosted, behind an optional import |
| SvelteKit bindings | Active destinations, overlays in history, page transitions, forms |
| Docs | One SvelteKit site, with a Compose/Svelte switch on every page |
| Compose on the web | Still supported. The docs strongly recommend building a SvelteKit web app instead |
| Compose meanwhile | Fixes only, released as 0.5.x, until 0.6.0 |
| Landing | Each phase merges to `main`, with a check-in at the end of each |
| First user | The `status` site, during the alphas |

## What there is to port

About 69,000 lines of common Kotlin, not counting comments, blanks and imports.
Size is by those lines, and says where the work is rather than how long it takes.

| Area | Lines | What is in it | On the web |
|---|---|---|---|
| Theme and locale | 4,600 | Four colour schemes, type, shapes, spacing, elevation, motion, sizing, 182 strings, icons, formats, plurals | Mostly generated. `Intl` replaces the plural and pattern code |
| Foundation, motion, interaction, input, a11y | 6,700 | `Text`, `Icon`, `Surface`, rich text, selection indicator, focus ring, press feedback, detents, marquee, shared elements, scroll effects | Part CSS, part attachments. Ripple, hover and focus get much simpler |
| Actions | 1,700 | Buttons, icon and split buttons, groups, FABs, `FabMenu`, `Toolbar` | Straightforward |
| Selection | 5,400 | Checkbox, radio, switch, chips, segmented control, sliders, `Scrubber`, `Knob`, `Rating`, `Stepper`, colour pickers | Native inputs underneath. `Knob`, `RangeSlider` and `Scrubber` need their own gestures |
| Text editing | 2,600 | Fields of every kind, `Select`, `Combobox`, `MultiSelect`, `WheelSelect`, `FileField` | The browser's own editing. `Select` is ours, because styling a native one isn't widely supported |
| Date and time | 4,700 | Date, range, multi-date and time pickers, `WheelPicker`, `ActivityCalendar` | Scroll snapping for wheels. Date arithmetic needs shared test cases |
| Event calendar | 5,600 | `EventCalendar`: day, week, month, year and schedule views, dragging and zooming | The largest single component |
| Display | 6,800 | Cards, tags, avatars, banners, progress, gauges, meters, timelines, `Carousel`, skeletons, counters | Many, mostly small. SVG for the drawn ones |
| Collections | 5,600 | List items and sections, swipe actions, reordering, pull to refresh, index scroller, scrollbar, tables | Real lists and tables. Gestures must share with native scrolling |
| Overlays | 6,300 | Dialogs, menus, popovers, tooltips, toasts, coachmarks, command palette | Our own layers beside the page, which is `inert` under a dimmed one. Anchoring is our own code |
| Sheets | 4,100 | Bottom, side and modal sheets, detents, pinned parts, floating controls | **The hardest part.** See the risks |
| Navigation and adaptive | 5,800 | Bars, rails, tabs, document tabs, search, top bar, pane scaffolds, size classes | Links and landmarks. Container queries do much of the adapting |
| Drag and drop, files | 1,900 | Lists that exchange items, drops from outside, file picking | Pointer events inside the app, native events for files |
| Charts | 5,700 | `Chart`, `SectorChart`, `Sparkline`, `ChartDataTable` | SVG. The scales, ticks and interpolation port directly |
| Haptics | 700 | Effects, patterns, rumbles | The Vibration API. Safari and current Firefox have none, as Compose's web build finds today |
| Navigation 3 | 500 | Scene strategies | Becomes `ui-kit` |

Beside the code there are 138 component pages and 15 guides, 17 files of
compiled samples, the catalog's demos, and the contract registry.

**Exempt from the start:** predictive back and the system back relay, device
corner radii, the home indicator guard, the iOS keyboard primer, Compose's
workarounds for browsers (text, input, wheel), backdrop capture (CSS
`backdrop-filter` does it), `interactionSource` (CSS states do it), and font
preloading. `CodeBlock`, `OtpField` and the rest of
[Not yet built](../content/components.md#not-yet-built) are out for
both.

**Already copied by hand:** `home` and `status` each carry a CSS translation of
the tokens that nothing checks against the library. The generated CSS replaces
both.

## How the repository is laid out

```
compose/      The Gradle root: ui, ui-nav3, ui-charts, haptics,
              ui-catalog, ui-samples, showcase, probes, buildSrc
              CLAUDE.md for Compose
svelte/       The npm workspace: packages/{ui,ui-charts,haptics,ui-kit},
              and ui-catalog, ui-samples and ui-docs, the documentation site
              CLAUDE.md for Svelte
design/       What both are made from
  tokens/     colours, type, spacing, shapes, elevation, motion, sizing
  strings/    the library's English, with its plural forms
  fixtures/   test cases both libraries run
  parity/     the mapping, the exemptions and the generated manifest
docs/         content/ (the pages), building/, checks/
CLAUDE.md     The parity rule, and which file to read next
```

Maven coordinates, Kotlin packages and published APIs don't change, so an app
on the Compose library notices nothing. Inside the repository about 80 files
name a path that moves, among them the CI workflow and its fingerprints, the
Python checks, the Xcode project and the run configurations.

## How the two stay the same

**The rule, for people and for agents:** a feature, parameter, variant, token,
string or default is added to both libraries in the same pull request, or it
isn't added. The only exceptions are a fix for a fault that one framework has,
a change forced by a framework's own upgrade, and something that can't exist on
the other side. Each exception that shows in the API is written down.

It goes in the root `CLAUDE.md`, both framework `CLAUDE.md` files,
`CONTRIBUTING.md`, the pull request template, and a new `parity.md` beside this
page that explains how to add something to both.

**The gate** reads both libraries and compares them:

1. `checkApiConventions` already parses every public Kotlin declaration. It
   learns to write what it reads as JSON: names, parameters, enum entries,
   literal defaults. (The ABI dumps can't be used: they hold no parameter names.)
2. A script reads the same from the Svelte packages' generated types.
3. `design/parity/mapping.json` holds the systematic differences below, once.
4. `design/parity/exemptions.json` holds the rest. Each has a side, a reason and
   a kind: `platform`, `idiom` or `pending`.
5. Anything left over fails. So does an exemption that no longer matches
   anything, and a component without a demo, a sample and a page on both sides.

`pending` is how `main` stays green during the port: it starts as the whole
library and only shrinks. A release tag from 0.6.0 on refuses to run while any
`pending` entry remains.

An API can match while behaviour doesn't, so `design/fixtures/` holds inputs and
expected results that both test suites run: calendar weeks, colour conversion,
contrast, chart ticks, sheet detents, menu placement, number formatting.

## The Svelte API

The same component names, prop names and variant names as Compose, in Svelte's
own shapes. This table becomes the mapping file.

| Compose | Svelte | |
|---|---|---|
| `Button(onClick = …)` | `<Button onclick={…}>` | Decided by Svelte: DOM events are lowercase attributes |
| `value`, `onValueChange` | `bind:value`, and `onValueChange` | Proposed: callbacks that aren't DOM events keep the Compose name |
| `rememberSheetState(…)` | `new SheetState({…})` | Proposed: a class with runes, the same members and verbs |
| `ButtonVariant.Primary` | `variant="primary"` | Proposed: a string union |
| `modifier` | `class`, `style` and any other attribute | Passed to the outermost element |
| `Modifier.pressable()` | `{@attach pressable()}` | |
| `enabled = false` | `disabled` | Proposed: HTML's word, and what forms and CSS read |
| `contentDescription` | `aria-label` | Proposed: required by the types on anything icon-only |
| A slot, `+"text"` | A snippet, or a string | Decided |
| `MenuScope.item { }` | `<MenuItem>` | A builder's calls become components |
| `ButtonDefaults.colours(…)` | `colours={{ container: … }}` | Any subset; each sets a CSS variable |
| `Theme.colours.surface` | `var(--k-colour-surface)`, or `useTheme()` | |
| `Dp`, `Duration` | Numbers: pixels, milliseconds | Type sizes come out in `rem`, so the reader's text size applies |
| `KontourTheme { }` | `<KontourTheme>` in the root layout | |

Every component also renders on the server, reads correctly before JavaScript
arrives, and takes an `href` wherever a press means going somewhere. Dark mode,
contrast and reduced motion follow the system through media queries, so there is
no flash; an app's own switch is a `data-` attribute that `ui-kit` can set from
a cookie. Springs are generated into CSS `linear()` curves from the same damping
and stiffness Compose uses, with a spring in JavaScript for gestures that carry
a finger's speed.

## Phases

Each ends with a pull request, screenshots, the decisions made on the way, and
Aaron's go-ahead for the next.

| | What lands | Done when |
|---|---|---|
| **0. Move** | The new folders, CI and checks following them, and the parity rule in every document. No library code changes | The everyday run and the Python checks pass from `compose/`, and Android, iOS and the site still build |
| **1. Foundations** | `design/` generating both sides; the npm workspace; theme, `Text`, `Icon`, `Surface`; the parity gate; the contract suite and screenshots; then `Button`, `ListItem` and `TextField` as the pattern for the rest | The generated Kotlin leaves the API dump and goldens unchanged. **Aaron reviews the three components closely**, since everything copies them |
| **2. Everyday** | Actions, selection, plain fields, the simpler display components, haptics | `0.6.0-alpha.1` |
| **3. Overlays and sheets** | Anchoring, menus, dialogs, tooltips, toasts, `Select` and its family, all the sheets | `alpha.2`. Sheets tried on a real iPhone and Android phone |
| **4. Navigation** | Bars, rails, tabs, panes, and `ui-kit` with all four bindings | `alpha.3`, and `status` moved to SvelteKit 3 and the library |
| **5. The docs site** | The SvelteKit site replaces the Wasm one, with both languages, live Svelte demos, and the Compose gallery loaded on demand | Old links, `llms.txt` and the Markdown mirror still work |
| **6. Collections and dates** | Lists, swipe, reorder, pull to refresh, tables, drag and drop, every date and time picker | `alpha.4` |
| **7. The large ones** | `EventCalendar`, charts, timelines, `Carousel`, coachmarks, command palette | `alpha.5`, and no `pending` entries |
| **8. Release** | A full run, an accessibility pass with VoiceOver and TalkBack, size limits, the guides | `v0.6.0` on Maven and npm |

Sheets come early because they are the likeliest to change the plan. The site
waits for navigation and overlays because it is built from them, and comes
before the last two phases so their pages are written once.

## Testing and releasing

- **The gates mirror Compose's**: the contract suite, keyboard, 200% text,
  right-to-left, reduced motion and high contrast, screenshots, and compiled
  samples. Playwright runs all of it in Chromium, and behaviour in WebKit and
  Firefox. It all runs on a Mac, and the CI rules in `CLAUDE.md` still hold.
- **CI gains fingerprints** for `svelte/` and `design/`, so a Compose fix doesn't
  run the Svelte tests or the other way round. A change to `design/` runs both.
- **Sizes have ceilings**: an app with the theme alone, with one button, and
  with everything, as the probes do now.
- **Before 0.6.0, tags split**: `v0.5.x` publishes only to Maven and
  `v0.6.0-alpha.N` only to npm, under the `next` tag. A Compose alpha would be
  0.5.x with nothing new. From 0.6.0 one tag publishes both.
- **npm can't replace a version either**, so a bad release is fixed forward, as
  on Maven.

## Risks

| | |
|---|---|
| **A sheet and its content share one drag.** Browsers decide early whether a touch scrolls and won't hand it over midway | Settled in phase 3: the drag was prototyped and tried on real phones before the component was written |
| **Anchor positioning is too new**: Chrome 125 and Safari 26, but Firefox only from 147 | Port the Compose placement logic, which is pure arithmetic, and test it with shared fixtures |
| **Server and browser disagree** about locale, time zone or window size | The theme takes locale and time zone from the server; layout adapts in CSS, not in JavaScript |
| **Long lists.** Compose's lazy lists have no web equivalent | `content-visibility` first. Windowing only for menus and pickers that need it |
| **The parity gate reads TypeScript 7's types**, and the tooling around it is new | Settled in phase 1, before anything depends on it |
| **The folder move collides with a 0.5.x fix** | Nothing is unmerged and no pull request is open today, so do it before the next fix starts |

## What Aaron has to do

- ~~Create the `kontour-labs` organisation on npm.~~ Done.
- Publish the first alpha by hand, and tell npm to trust CI for the ones after it:
  [`releasing.md`](releasing.md#setting-npm-up). npm trusts a workflow only for a package
  that exists.
- Try the library with VoiceOver on an iPhone and TalkBack on an Android phone. axe has
  looked at every component in every theme, and it can't hear what one is like to use.
- Start the CI run that checks phase 0, since Android and every other target
  should compile after the move.
