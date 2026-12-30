# Working on the Svelte library

The SvelteKit half of kui: native web components, with no canvas and no
runtime UI dependency. It was ported from the Compose library for 0.6.0:
[`svelte-port.md`](../docs/building/svelte-port.md) has what was decided and why. `Button`, `ListItem` and `TextField` are the pattern: read one
before writing another.

**Read [`../CLAUDE.md`](../CLAUDE.md) first**, for the rule that keeps the two
libraries the same, and [`parity.md`](../docs/building/parity.md) for how each
Compose shape is written in Svelte.

## What is decided

- SvelteKit 3 and Svelte 5.57.1 or newer. Runes only: no legacy stores, no
  `export let`, no slots.
- Native HTML first: a real `<button>`, `<input>` or `<a>` before anything with a
  role on it.
- **Overlays are the exception.** They are drawn in `OverlayHost`'s own stack beside
  the page, not in the browser's top layer, so that toasts, menus and dialogs keep
  Compose's order. The page is `inert` under a dimmed one, and nothing says
  `aria-modal`, because a menu or toast over a dialog is outside its element.
  Only what is being dragged is in the top layer (`dragdrop/carried.ts`): it is over
  all of those in any order, and stays where it was in the page, where a finger's
  events and its own styles still reach it.
- Browsers from about the last two years. Newer CSS needs a fallback that works.
- CSS variables (`--k-…`) and scoped styles. No Tailwind, no CSS framework.
- Only `ui-kit` imports SvelteKit's `$app` modules. `ui`, `ui-charts` and
  `haptics` need Svelte alone.
- Everything renders on the server and reads correctly before JavaScript runs.

## What is here

| | |
|---|---|
| `packages/ui/` | `@kontour-labs/ui`. `src/lib/index.ts` is the whole of the public API, through the `index.ts` of each folder |
| `packages/haptics/` | `@kontour-labs/haptics`: effects, patterns and rumbles over the Vibration API, and Safari's switch. Plain TypeScript, and no Svelte in it. `ui` depends on it |
| `packages/ui-charts/` | `@kontour-labs/ui-charts`: `Chart`, `SectorChart`, `Sparkline` and `ChartDataTable`, drawn as SVG. A package of its own, so that an app without a chart carries none of it. Needs Svelte alone |
| `packages/ui-kit/` | `@kontour-labs/ui-kit`: what ties `ui` to SvelteKit, as `ui-nav3` does to Navigation 3. The way back, moving pages, overlays in the history, forms, the reader's theme in a cookie. The small app under the catalog's `/app` is where it is tried and tested |
| `packages/ui-catalog/` | A SvelteKit app: a page and knobs for each component, and the browser tests |
| `probes/` | Seven tiny apps that exist to be weighed, as `compose/probes` are |
| `scripts/api-manifest.mjs` | Writes the public API to `design/parity/svelte.json` |
| `scripts/sizes.mjs` | What each of the probes weighs, against a ceiling. The packages have to be built |
| `scripts/styles.mjs` | Whether each export, alone in an app, brings the shared stylesheets it uses. The packages have to be built |
| `scripts/release.mjs`, `try-release.mjs` | The packages as npm gets them, and a new app with them installed: [`releasing.md`](../docs/building/releasing.md#npm) |

```sh
npm ci                # once, in svelte/
npm run dev           # the catalog
npm run check         # types, in every package
npm run test:unit     # the parts that need no browser
npm run test:browser  # the contract and the behaviour, in three browsers
npm run build -w @kontour-labs/ui   # the package, and publint. The same for `haptics`, then `ui-kit`
```

**The pictures are drawn in Playwright's Linux container**, because every system
draws text its own way, and Firefox may not start headless on a Mac. From
`svelte/`, with Docker running:

```sh
scripts/browsers.sh                                            # everything, as CI does
scripts/browsers.sh --project=screenshots --update-snapshots   # record, then look at every one that changed
```

They have the names, words, size and density of Compose's own in
`compose/ui-catalog/screenshots/components/`. Lay the two side by side, with the
catalog running (`KONTOUR_URL` if it isn't on 5180), and look at the sheet:

```sh
node scripts/beside-compose.mjs switch 'chip*'
```

## How a component is written

- `<script lang="ts" module>` exports `XProps`, each prop with a line saying what
  it is for. The instance script takes them with `$props()` and their defaults.
- A `@component` comment with an example follows, which an editor shows on hover.
- **Each parameter of a public function, method or constructor has a `@param name …`
  line** in the comment over it, for the same reason. `api-manifest.mjs` fails without.
- **`class` and `style` go on the outermost element**; every other attribute goes
  on the control itself.
- **What varies is a private variable, `--_name`**, set by a rule for each variant
  and read once. An override from a prop sets the same variable inline, so it
  wins without a rule of its own. **Never `--_name: var(--_name)`**: a variable
  that mentions itself is invalid and everything using it goes blank.
- Class names come from `:where()` in shared stylesheets, so a component's own
  rule always wins over them.
- What a press looks like is `interaction/press.css`, and works before JavaScript.
- **What a press feels like is an intent**, through `useFeedback()`: `feedback.tap()`,
  `feedback.toggle(on)`, `feedback.perform('snap')`. A drag has a `DetentTicker`,
  `EndStopLatch` or `DragTexture`, and a hold a `HoldFeedback`, from
  `interaction/detents.ts`. They already limit the rate and stay quiet for a hover,
  so call them from any handler. The haptics table in
  [`haptics-policy.md`](../docs/building/haptics-policy.md) says which
  control says what, and that a button, a row and a menu item say nothing.
- **A tone's colours** are `--k-tone-solid`, `-container`, `-ink` and the rest, on
  any element with `data-k-tone`. Import `theme/tone.css` in
  the file that writes it.
- **CSS moves whatever only goes from one state to another.** For what a finger
  lets go of, or what is sent elsewhere on the way, there is `SpringValue` in
  `theme/spring-value.ts`, with `useMotion()` for the theme's springs.
  `animated()` beside it is Compose's `animateFloatAsState`.
- **Words a component shows are redacted by it**, inside a `Redacted`: a string
  through `SlotContent`, and a snippet's through `Words`. `Text` and `Icon` do it
  themselves.
- **A container with a padding that is the same all round** gives its content's
  element `styles(concentricContainer(shape, padding))`, and then `concentric()`
  inside it is the corner parallel to its own.

## Traps

- **An import of a type brings no stylesheet**, and nor does one of something unused: a build
  drops both. A file that writes a shared class, `data-k-tone` or the like imports the CSS
  itself. The catalog has everything, so only `scripts/styles.mjs` sees it missing.
- **A `light-dark()` in a variable may be worked out where it is declared.** Vite 8
  rewrites it for older browsers, and then a dark theme inside a light one keeps
  the light colours. So `tokens.css` declares the colours again on every
  `[data-k-theme]`. Don't declare a `light-dark()` variable on `:root` alone.
- **`:dir(rtl)` works in development and not in a build.** Vite rewrites it for
  older browsers as a list of languages, and an English page with `dir="rtl"` isn't
  one. Use a logical property, or multiply by `var(--k-direction, 1)`, which is -1
  there. A test catches it, because the tests run on a build.
- **`scale: 1` is not `scale: none`.** Any value makes the element what its
  absolutely placed children are measured from, so `ListItem`'s press area shrank
  during a press and the click was lost.
- **Giving an input its `value` wipes what was typed before hydration.**
  `TextField` reads it first.
- **A form's reset clears an input that was only given `checked` or `value`**:
  Svelte takes the server's attribute off as it hydrates. Give it a
  `defaultChecked` or `defaultValue` as well, and listen for the reset, which
  fires no `change`.
- **A package's source is used, not its build**, in the catalog, the tests and the
  type check. Another package needs its alias in `ui-catalog/vite.config.ts` and
  `ui/vite.config.ts`, its path in `ui/tsconfig.json`, a volume in
  `scripts/browsers.sh`, and its place in the root scripts.
- **Safari on an iPhone ticks only under a real finger that is on a switch**, and
  `haptics/src/lib/switch.ts` says how. A `<button>` with `{@attach press}` has it, and any
  other control that says something when pressed has `{@attach hapticPress}`. One that is
  dragged has `{@attach hapticSurface}` instead, which scrolls the page by script the other
  way, so it is for something the size of a control and not for a list. An event's `target`
  is then the cover, so find what was pressed with `closest`. No test here can hear a tick:
  try it in the simulator, and tap something else straight after a drag.
- **WebKit loses quick taps on labels**, one after another, unless each is in a button.
- **A haptic can only be tested with a motor of the test's own**: stub
  `navigator.vibrate`, as `tests/interaction.spec.ts` does, or give the theme a
  `RecordingHaptics`. Two within 80ms are one, so a test waits between them.
- **Svelte writes an element's whole `class` or `style` when any of it changes**,
  and an attachment's additions go with it. An attachment sets a `data-` attribute,
  and an element that script moves has `style:` directives, one property each.
- **The server writes a page once, from the top.** What a parent has to know of its
  children, in the first HTML, has to have been drawn before it: `NavGroup` draws
  its destinations in a hidden element first, to know if it holds the current one.
- **A flex container as wide as its contents ignores their `flex-basis`** and goes by
  their `width`. Give a cell both.
- **An attachment does nothing on the server.** What has to be in the first HTML is
  attributes to spread, as `selectionIndicatorItem` is, or a style to add to your
  own, as `shimmer()` and `fillPattern()` are.
- **`currentColor` goes with `color: transparent`.** To hide words and still draw in
  their colour, `-webkit-text-fill-color: transparent`.
- **A test that counts frames fails on a busy machine.** Install `page.clock` before
  the page opens and step it, as `tests/foundation.spec.ts` does. It moves what
  script moves, and not CSS.
- **Only the end of a press fires `click`, with the item still shrunk.** Measure
  what was pressed by its middle and its computed size, not `getBoundingClientRect`.
- **`Intl` asked for a language it hasn't got answers in the machine's own**, so a
  server and a browser differ. Go through `theme.formats`, never `Intl` or
  `toLocaleString`, and read it where it is used, because the locale can change.
- **The server can't see `<html lang>`.** A theme with no `locale` starts in
  `en-AU` and changes to the page's once it is running.
- **`text-box` is `var(--k-text-box, trim-both text)`**, or the marks of a tall
  script are left with no room.
- **A grid folded to `0fr` needs `overflow: hidden` on what is in it.** With
  `clip`, Safari still gives the grid its content's whole width.
- **What joins controls into one sets `--k-target-room: 0`**, as ButtonGroup and
  Toolbar do, or on a phone each control's room for a finger opens the seams.
- **A script can't have a component's name in lower case**: `dialog.svelte.ts` and
  `Dialog.svelte` are both described by a `dialog.svelte.d.ts`, which is one file on
  a Mac's disk. Hence `dialog-parts.svelte.ts`.
- **A phone's keyboard is only known through `overlay/window-room.ts`.** On an iPhone
  Safari also moves the whole page, `position: fixed` with it, and `innerHeight`
  changes. Anything that keeps clear of the window's edges asks `windowInsets()` and
  listens with `onWindowRoom()`, or it moves twice.
- **A bar at an edge clears the system's insets through `--k-inset-top` and the rest**,
  `var(--k-inset-top, env(safe-area-inset-top, 0px))`. A sheet and a `Scaffold`'s
  content set them to 0, being clear already, or a bar in one is clear twice.
- **A sticky bar and `scroll-padding` don't know of each other.** Focusing a button in
  the bar scrolls the page, as if the button were behind it. `Scaffold` and `TopBar`
  undo that for what is in them with `scroll-margin`.
- **Safari has no `scroll-margin` when it is focus that scrolls**, though it has it for
  `scrollIntoView`. In a scroller with `scroll-padding`, what is in the part that stays
  put would be scrolled to as if it were behind it. `Table` takes the padding away while
  the focus is there, with `:has(… :focus)`.
- **`:has(input:checked)` slows every checkbox on the page in Safari**, whether or not
  the component is there: a third of a second for a thousand. Give the input a class
  and ask for that. The way to it, `> .mark > input`, doesn't help, though a single
  `> input` is cheap.
- **Safari zooms in on a field with text under 16px.** `field-input.css` makes it 16
  there, and only there.
- **A control with a `z-index` inside needs `isolation: isolate`.** Without it an
  invisible input is above the sheet that covers it, and takes its touches.
- **SvelteKit 3 passes on only the environment variables in `src/env.ts`.** One that
  isn't there is `undefined`, with no error.
- **SvelteKit 3's `page.url` isn't a `URL`**, but a read-only copy of one. Take a
  `PageUrl` where an address is only read, or an app has a type error.
- **Firefox first works out `cqw` by the window**, and a `transition` on what uses it
  plays as the page loads. Hold it back for two frames, as `DocumentTabs` does.
- **What is over the page needs `data-k-still`**, or a page that moves through a view
  transition is drawn over it. `motion/view-transitions.css` has the names, each of
  which only one thing in the window can have.
- **On the server `resolve()` may answer with a relative address**, `../trips`. Put it
  through `new URL(…, page.url)` before comparing it with anything.
- **SvelteKit draws a frame before it follows a link**, so in the link's own `onclick`
  there is no navigation yet to ask about.
- **A script hears that the window has changed a frame after CSS does.** Even
  once `useWindowSizeClass()` is `known`, let the stylesheet choose the layout,
  or one frame of a phone's width is laid out as a desktop's: everything wraps,
  and what was scrolled loses its place. `adaptive/panes.css` has the pattern.
- **Script that writes `scrollTop` ends a flick in Safari**, and an element moved in the
  document, as an overlay is into the stack, has every scroller in it back at the top.
  `datetime/wheel-motion.svelte.ts` waits for the first and watches for the second.
- **A tap while anything is still scrolling is no `click` in Safari on an iPhone**, on
  any button on the page: there is a `touchend` and nothing more, even if the scroll is
  stopped as the finger lands. It is Safari's, so a calendar's Today needs a second tap.
- **While anything glides, Safari on an iPhone sends no touch or pointer event at all**, not
  even for what is outside the scroller: the finger only stops it. What is there to be
  caught, as a scrollbar's thumb is, has to stay long enough for a second try.
- **What is moved with `translate` past the end of a list makes it longer**, so a list
  that scrolls after what is dragged never stops. `ScrollRegion.limit` is the end it had.
- **A scroller is a Tab stop of its own in Firefox**, even with buttons in it. Inside
  something that is one stop, as a calendar is, give it `tabindex="-1"`.
- **Playwright's Firefox loses a mouse that leaves the window**: the drag never ends.
- **Firefox jumps to a keyframe with a `var()` in it** where the property is a registered
  one. Animate from 0 to 1, and multiply by the variable where it is read.
- **`tan(atan2(a, b))` is a hair out in Firefox**, so a half rounds down there. Add a
  thousandth inside the `round()`.
- **Chromium goes on with a finger's snap after script has turned the page**, as soon as
  `scroll-snap-type` is back. `display/carousel-motion.ts` waits half a second first.
- **A wheel in Playwright is a mouse's**, a notch at a time, except in WebKit on a Mac. And
  Firefox keeps a wheel on what it last scrolled for a second and a half.
- **A scroller with `pointer-events: none` is scrolled through what is in it, mostly.** An
  iPhone only counts what is painted, so `Carousel` has a clear gradient behind its pages,
  and WebKit on Linux needs the scroller itself to take presses. No test here has an
  iPhone's finger: try it in the simulator, on a page with nothing in the middle.
- **A teardown reads `$state` as it was before what caused it**, since Svelte 5.63. So
  `count--` there, or `list = list.filter(…)`, undoes whatever came meanwhile, as when one
  page takes another's place. Keep what is there in a `SvelteSet` and delete from it, which
  reads nothing. `/replaced` in the catalog has one of each, with tests.
- **A private variable goes down to everything inside.** One read with a fallback,
  `var(--_radius, …)`, takes what a card or a row round it has under the same name. So the
  component's own rule sets it to `initial`, which the inline style still wins over. `/nested`
  in the catalog compares each part alone and inside others: add yours.
- **An attachment that reads state as it sets up runs again whenever that changes.** Wrap
  the setup in `untrack`. A `$effect` that calls a callback needs the same, or what the
  callback reads runs it again.
- **Svelte's `onclick` is heard at the root**, after any `click` listener an attachment has
  put on an element between them.
- **Safari clips an SVG of one pixel that has `opacity`** when it is stretched. Use
  `stroke-opacity`.
- **The API manifest reads a default from the component's own `$props()`**: one that only
  passes `...rest` on shows none, and neither does an overload.
- **Playwright's `getByRole` finds what is in an `inert` element.** Add
  `.and(page.locator(':not([inert] *)'))`.
- **A local variable called `state` makes `$state` a store's.** Call it something else, and
  pass `state={calendar}`.
- **A `dir="auto"` element's direction can't be asked of CSS** in a build, for `:dir()` is
  rewritten. `calendar/words-direction.ts` works it out from the first letter.
- **Chrome on Android drops the name of anything with an `aria-valuetext`**, moves a range
  input with `step="any"` by 1 whatever its range, and calls a spin button read-only. Give
  the first `{@attach spokenName}` and the last `{@attach turnedByTalkBack}`, both in
  `interaction/spoken-name.ts`. `RangeInput` does the first two itself.
- **No script tag in a `.ts` file's comments.** `api-manifest.mjs` takes it for a
  component's, and fails with "Unterminated comment".
- **SvelteKit 3 has no `$lib`.** The catalog imports from `#lib/…`, with the file's
  extension, and its settings are in `vite.config.ts`.
- **TypeScript 7 checks `.svelte` files only through `contentMappers`** in the
  `tsconfig.json`. Without it a check passes having read nothing.

## Porting a component

The Compose source is the specification: its KDoc and its page on
[docs.kontour.io](https://docs.kontour.io/ui/compose/components) say why it behaves as it does, and its tests say what
was once broken. Read all three before writing. If something there looks wrong,
raise it rather than quietly doing it differently here: a change to the design
goes into both.

Then, in the same pull request:

1. Export it, and its props' type, from its folder's `index.ts`. The folders are
   Compose's packages: `components/action`, `foundation` and so on.
2. A demo, `packages/ui-catalog/src/lib/demos/<area>/<Name>Demo.svelte`. Its name
   is all that registers it. One that shows several components names the others in
   `export const also = [...]`.
3. A specimen in `src/lib/specimens/<area>/`, and a line in that folder's
   `index.ts`: the contract and the pictures then cover it. Use the slugs and the
   words of Compose's `ComponentRegistry`, and its state (a checked checkbox, a
   half-full meter), or the two can't be compared.
4. What the contract can't know, in `packages/ui-catalog/tests/<area>.spec.ts`:
   what Compose's own tests of it check, where it means something on the web.
5. `node scripts/api-manifest.mjs --write`, and take its names out of `pending`
   in `design/parity/exemptions.json`. Then `python3 docs/checks/check-parity.py`
   from the top. A difference with a systematic cause goes in `mapping.json`, one
   of its own in `exemptions`, with the reason.
