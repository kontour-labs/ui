# Testing the design system

This page is the Compose library's gates, then [the Svelte library's](#the-svelte-library)
and [the ones that hold the two together](#the-two-libraries-agree).

Everything below runs on the JVM without an emulator or a simulator. That is the
reason `:ui` has a `jvm()` target it never ships to.

```sh
compose/gradlew -p compose :ui:jvmTest :ui:checkNoMaterial :ui:checkApiConventions \
          :ui:checkKdocSamples :ui-catalog:jvmTest \
          :ui-samples:compileKotlinJvm :ui-samples:checkDocSamples \
          :ui:dokkaGenerateHtml
python3 docs/checks/check-links.py
python3 docs/checks/check-components.py
python3 docs/checks/check-settings.py
```

### The everyday run, and the full one

`:ui-catalog:jvmTest` leaves out 26 slow classes unless it is asked for them:

```sh
compose/gradlew -p compose :ui-catalog:jvmTest -Pkontour.tests.full=true
```

They were 70 of the suite's 83 minutes of test time: the sweeps that render
every component at eight widths, at 200% type, under reduced motion and high
contrast, that press every control in every demo, and the long gesture suites
that drive a sheet or a picker through dozens of frames. Without them the
catalog runs in five to seven minutes here and still holds every golden except
the phone pages, and most of its behaviour tests.

They are not optional, only not every time. Run the full suite before a pull
request that changes how components lay out, move or take input, and in CI
tick **full** under Actions → CI → Run workflow. Pushes to `main` run without
them. Which classes, and why those, is in the KDoc of `Slow` in the catalog's
tests; a class joins by being measured at half a minute or more, not by what
it tests.

The golden-orphan check still runs on the everyday run, and skips only
`screenshots/phone/`, which only a slow class draws.

| Gate | Asks |
|---|---|
| [The contract suite](#the-contract-suite) | Is every component operable, named and reachable? |
| [`LargeTypeSweepTest`](#nothing-is-cut-at-200-type) | Does any specimen cut its text at 200% type? |
| [`KeyboardSweepTest`](#the-keyboard-reaches-every-control-and-stays-in-a-modal) | Does Tab reach every control, show it, and stay in an open modal? |
| [`checkNoMaterial`](#checknomaterial) | Did anything pull Material in? |
| [`checkApiConventions`](#checkapiconventions) | Do the signatures follow the house order? |
| [`checkKotlinAbi`](#checkkotlinabi) | Has the public API changed from the dump checked in? |
| [`EverythingRespondsTest`](#everythingrespondstest) | Does every control in the catalog do something? (Full run only.) |
| [Screenshot goldens](#screenshot-goldens) | Did anything change how it looks? |
| [`:ui-samples`](#the-examples-compile) | Do the documentation's examples still compile? |
| [`checkDocSamples`](#the-examples-compile) | Is the copy on the page the code that was compiled? |
| [`check-links.py`](#the-documentation-is-checked-too) | Does every link in the repository resolve? |
| [`checkKdocSamples`](#the-examples-compile) | Does a KDoc or page snippet name parameters and scope calls that exist? |
| [`dokkaGenerateHtml`](#the-api-reference-is-a-gate) | Does every `[Link]` in the KDoc resolve? |
| [`check-components.py`](#every-component-has-a-page) | Does every public component have a page, an index entry, a demo and an example? |
| [`check-settings.py`](#every-component-honours-the-readers-settings) | Does any source pattern break high contrast, reduced motion or the reader's locale? |
| [`browsers.sh --docs`](#every-page-of-the-site-is-opened) | Does every page of the site draw, and fit, in both libraries? |

Per-target compilation runs only in CI
([`ci.yml`](../../.github/workflows/ci.yml)) because it is slow:

```sh
compose/gradlew -p compose :ui:compileKotlinJs :ui:compileKotlinWasmJs \
          :ui:compileKotlinIosArm64 :ui:assemble
```

A component that compiles on the JVM and not on Wasm is a component that ships
broken, and `commonMain` will not tell you which.

### What CI actually runs, and what it does not run twice

One workflow, seven jobs. It was two workflows, which is how the API reference
came to be generated twice on every commit: `ci.yml` built it in `targets` and
uploaded it as an artifact, and `pages.yml` built it again because a workflow
cannot reach another workflow's artifacts. Dokka lives in the `site` job now —
the one that publishes it under `/api/`.

**It runs on pushes to `main`, on `v*` tags, and by hand — never on a pull
request or a push to another branch.** The repository is public, so GitHub's
runners cost nothing; the restraint is so that a pull request is not held up by
17 minutes of `test` nobody asked for. A branch that wants the checks
before it lands asks for them: Actions → CI → Run workflow, on that branch.
That run is the whole suite and never deploys. Branch protection must not
require status checks, or every merge waits for one that never starts.

| Job | Runs on | For |
|---|---|---|
| `changes` | every run | Decides what a push has to run: nothing that has passed already for the same inputs |
| `test` | a gate of it that has not passed | The Python checks and the JVM suites `changes` asks for |
| `targets` | inputs that have not compiled | Every target compiled, the ABI check, the Android host tests |
| `site` | a change to anything the site is made from, and every tag | The site and the Compose gallery in it (unless these inputs built them), the API reference and the text mirror — the slowest thing here |
| `deploy` | `main` and `v*` tags | Cloudflare Pages, `docs.kontour.io/ui` |
| `svelte` | a change to `svelte/` or `design/` | The Svelte library: types, sizes, and its tests in three browsers, in six parts at once |
| `publish` | a `v*` tag that isn't an alpha, or a manual version | `maven.kontour.io`: see [`releasing.md`](releasing.md) |
| `npm` | a `v*` tag from 0.6 on, after `publish` | The Svelte packages, tried in a new app first |

Every job has a `timeout-minutes` of about twice its ordinary length. The
default is six hours, and a runner that has stopped answering holds all of them.

`deploy` needs only `site`, deliberately: a library regression should not take
the documentation offline, and a broken page should not block a release.

#### What a push runs: nothing that has passed already

`changes` gives each gate a **fingerprint**: a hash of the git trees of exactly
the paths it reads, and of everything that every build reads: `buildSrc/`,
`gradle/` and the build scripts in `compose/`, and the workflow. The modules
below are in `compose/` too; `docs/` and the README are at the top.

| Gate | Paths | Runs |
|---|---|---|
| checks | the whole tree | The Python checks, which between them read all of it |
| library | `ui/`, `ui-nav3/`, `haptics/` | Their suites, convention checks, and the on-screen cursor test |
| catalog | the library's, `ui-catalog/` | The catalog's suite and its goldens |
| docs | the library's, `ui-catalog/`, `ui-samples/`, `svelte/`, `design/`, `docs/`, the README | The samples, `checkKdocSamples`, and the site |
| targets | the library's, `ui-catalog/`, `showcase/` | `targets`, with the ABI check and the Android host tests |
| svelte | `svelte/`, `design/`, the workflow | The Svelte library's types, tests and pictures |

A gate that passes leaves a marker, a small artifact named
`passed-<gate>-<fingerprint>` and kept 90 days, and before anything runs
`changes` looks each one up. **A gate whose marker is there does not run.** So a
page edited in `docs/content` runs the checks and the docs, and the library
and the catalog are not tested again, because nothing they read changed; a change
to a component runs everything that reads it. Anything else at the top of the
repository counts for every gate until it is placed, so a new file there is
never what lets a gate be skipped. A failed lookup finds nothing and runs the
gate, and a `changes` that fails runs everything: the gated jobs read
`!cancelled() && (changes did not succeed || it asked)` rather than a bare
condition, because a failed dependency skips its dependants by default, and a
skipped test job is the one direction this must never fail in.

**A manual run skips nothing**, because asking is the point of it, and its
markers count for the pushes after it.

It used to be one marker for the whole tree, left only by a run that had tested
everything, while a push to `main` tested only what its files could break. So a
merge that touched the catalog and the docs tested those, left no marker, and the
release tag on the same commit tested everything again: 16 minutes on `main` and
17 more on `v0.4.0`, for one tree.

| Event | Runs |
|---|---|
| A push to `main` | The gates whose inputs it changed |
| Merging a branch checked by hand | The gates whose inputs differ from what the branch passed — usually none |
| Tagging a commit `main` has checked | No tests and no compile. The site lays out the bundle `main` built round a reference relabelled with the version, and `publish` uploads. A tag pushed while `main`'s run of its commit is still going waits for that run first, rather than testing everything beside it |
| A manual run | Everything |

#### The site

The site is the same idea with the build itself. Its bundle is kept for a week as
`bundle-<docs fingerprint>`, with the API tables it was built with, and what
`deploy` uploads is `site-<docs fingerprint>-<release>`, the release being the
version the API reference is labelled with (see `.github/docs-release.sh`). The
release is the one input to the site that is not in the tree, and it reaches only
the reference. So a run that finds a bundle for its inputs runs Dokka and lays
the site out round it, and one that finds the whole site deploys that.

**Whether to deploy** is still asked of the files a push to `main` changed,
because the site that is live is the last one deployed, which no marker can
say: a push that changed only `showcase/`, the README or the changelog leaves it
alone. A tag always deploys, for the version.

#### Publishing compiles nothing

`publish` restores `targets`' Gradle home and every compile in it comes
`FROM-CACHE`. It publishes into a folder and uploads that to the R2 bucket
behind `maven.kontour.io`, refusing a version already there. Up to 0.4.4 it went to GitHub Packages, where twenty-two
publications went up one after another at almost exactly thirty seconds each.

#### Memory

A private repository's runner had two cores and 7 GB, which is what this was
measured on; the public one has four and 16 GB, and the split is kept because it
is still faster. `test` compiles, then
stops the Kotlin daemon, then tests, in two Gradle invocations, because run as
one the Kotlin daemon (2.8 GB once it has compiled `:ui`), Gradle (2.3 GB with
Kotlin/Native running inside it, for the ABI check) and the test forks with
their Skia overlapped: measured on two cores, 6.8 GB at the start of the tests
and 9.3 GB at the worst moment. The 0.4.0 checks ran for over an hour on that
before they were cancelled, on a runner too busy swapping to report back — its
log was never uploaded. The ABI check reads the klib of every target, so it
moved to `targets`, which compiles them anyway, and `test` is the JVM only.
Split, the same measurement is 4.5 GB at most while compiling and 5.0 GB while
testing, and the step takes 16 minutes rather than 21.

#### What is cached

| | Key | Why |
|---|---|---|
| The Gradle home, build cache included | the job, by `setup-gradle` | Saved from `main` only, and from `test` only when it ran everything: the action prunes what a run did not use before saving, so a docs-only push used to leave the next full run cold. `publish` reads `targets`' entry, having none of its own |
| `~/.konan` | the version catalogue | A compiler and a platform klib set per target, hundreds of megabytes, in no Gradle cache |
| `~/.gradle/{nodejs,yarn,binaryen}` | the version catalogue | Node is 210 MB and binaryen is 322 MB, fetched from outside GitHub; the measured restore rate for a cache entry in this repository is 360 MB/s |

Keyed on `compose/gradle/libs.versions.toml` rather than on a lockfile because there is
no lockfile — `kotlin-js-store` is not committed, and which Node, which yarn and
which binaryen get fetched is decided by the Kotlin and Compose versions pinned
there.

`build/js/node_modules` is deliberately not cached. Gradle regenerates the
`package.json` files under `build/js` on every run, and a restored `node_modules`
disagreeing with a freshly generated manifest is a confusing failure in exchange
for a much smaller saving than the two above.

---

## The contract suite

`ComponentContractTest` runs seven assertions over every entry in
`componentRegistry` that is under contract — 86 of its 124 specimens, every one
that can be operated. Every component in the system must:

1. take `modifier: Modifier = Modifier` as its first optional parameter, and
   apply it to the outermost node;
2. accept an optional `interactionSource` and honour `enabled` — both halves:
   the callback does not fire, *and* the node reports itself disabled;
3. declare a correct semantics `Role` and `stateDescription`;
4. carry its visible label as its accessible name;
5. meet the platform minimum touch target;
6. behave under RTL, 200% font scale, and reduced motion.

A component absent from the registry is a component none of this applies to,
which is why adding one there is part of adding a component — see
[`contributing.md`](contributing.md#registering-a-component).

### One list, two consumers

The registry lives in `compose/ui-catalog/src/commonMain/…/contract/`, and the same list
drives the [per-component renders](#screenshot-goldens). The other 38 specimens
are there only to be drawn: `underContract = false` says so, and it is what lets
a `Kbd` — which has no role, no disabled state and no touch target — have a
picture without being asked to pass assertions about being operable.

It is for that and nothing else. Until November 2026 it was also how a control
the rules were awkward to ask of stayed out: 73 specimens were drawn only, a
rating, a table, a carousel, the date pickers, a menu and a toast among them,
and the audit that month found the defects in them that the suite was written
to find. Every one that can be operated is under contract now, with the
opt-outs in [`contributing.md`](contributing.md#registering-a-component) where
it needs them; putting them in found a pickable `ActivityCalendar` that did not
say when it was disabled, and through `DisabledQuietnessTest`, which reads the
same set, five disabled controls drawn as if they could be used.

One omission is therefore visible twice. A component nobody adds here is a
component nothing checks *and* nothing draws.

### What it found

The suite was written after twelve phases of components had already been
reviewed by eye, in every scheme, in a screenshot. It failed on its first run:

- **`ListItem` and `SettingRow` (since merged into `SelectionRow`) dropped their
  `clickable` when disabled.** The
  callback could not fire, so it looked right. But the node then had no role and
  no disabled flag: a disabled row announced as plain text, and there was no way
  to tell it was unavailable rather than broken.
- **`IconToggleButton` announced `Role.Switch` from a wrapper `Box`** around an
  `IconButton` that announced `Role.Button` — a switch containing a button, and
  the wrong role either way. `Switch` describes the sliding control; a star that
  calls itself one describes a widget that is not on screen.
- **A disabled `Slider` still exposed `setProgress`.** The pointer path returned
  early, so it could not be dragged — but assistive tech could still set its
  value, moving a control that looked inert.
- **No text field or select carried its label.** Compose has no `labelledBy`, so
  the label sat beside the control as an unrelated node: the user heard "Origin",
  moved on, and landed in an unnamed edit box.

## Nothing is cut at 200% type

accessibility.md says components "must lay out correctly at **200%**". The
contract suite puts every specimen at 200% in a 320dp window and asks only that
it stays inside the window, which a label cut to half its height in a row of a
fixed height passes, and `PseudoLocaleSweepTest` reads the text at one and a
half times. Neither could see the half of the promise a reader sees.

`LargeTypeSweepTest` draws every specimen at 200% in that window, with Android's
48dp target, and reads every text layout it exposes. A text fails that is taller
than its room (`didOverflowHeight` that is not an ellipsis at its `maxLines`),
that drops lines past its `maxLines` under `TextOverflow.Clip`, or that is wider
than its box under `Clip`. An ellipsis is a choice and shows, so it passes; so
does a fade, an event's title or a document tab's, which is told from a hard cut
by its pixels: a cut leaves ink at the box's end edge and a fade erases it. Its
three controls are a label in a fixed height, a word cut mid-letter and an
ellipsis that must not fail.

It runs in a few seconds and is in the everyday run. Added in November 2026, it
found every calendar's day number cut at the top and bottom, and two-digit days
wrapped; an event calendar's dates clipped to their first digit; every slot
with a line limit, a list row's label and a top bar's title among them, cut with
no ellipsis; and the marquee's own example truncating mid-name under reduced
motion.

## The keyboard reaches every control, and stays in a modal

accessibility.md draws a focus ring "when the keyboard reaches" a control, and
overlays.md says the content under a modal "cannot take focus". Neither was
swept: `KeyboardFocusRingTest` in `:ui` checks the ring on the controls that
had none, and `ModalKeepsFocusTest` the trap under a dialog and a sheet.

`KeyboardSweepTest` asks both of everything:

- **Every specimen under contract is reached by Tab** from nothing focused, and
  once it is, more of the focus ring's colour is on screen than with nothing
  focused. Compared with focus cleared rather than with the screen before the
  first Tab, because a menu or a palette puts the focus in itself as it opens.
  A gesture that is a shortcut and not a route, which collections.md says a
  gesture always is, says so with `reachedByTab = false` beside its specimen:
  a pull, a swipe and a carry. A sheet's handle says it too, as its specimen
  has no sheet behind it; on a sheet with more than one size it is a Tab stop,
  and `SheetHandleKeysTest` holds its keys. A component reached through another, as a carousel is through
  its pressable `PageIndicator`, shows that route in its specimen instead.
- **Tab and Shift+Tab never leave an open modal** for a page that scrolls under
  it, for each of the library's nine modal overlays: a dialog, an alert, a
  command palette, a modal bottom sheet, side sheet and navigation rail, a menu,
  a popover and an open `FabMenu`.

Each half has a control: a control that cannot take focus, one that draws no
ring, and a panel over the page with no host to trap the keyboard.

It runs in a few seconds and is in the everyday run. Added in November 2026, it
found a command palette whose panel was a ringless Tab stop that Shift+Tab left
the palette from, a disclosure row and a thumbnail strip whose rings were clipped
away whole, and a carousel specimen nothing but a finger could turn.

---

## `checkNoMaterial`

Walks the resolved runtime graph and fails if anything pulled Material in. The
whole system exists to not be Material, and one transitive dependency would undo
that quietly.

## `checkApiConventions`

Reads every public composable's signature and enforces the parameter order in
[`contributing.md`](contributing.md#the-shape-of-a-component): `modifier` first
among the optionals, `enabled` directly after it, `interactionSource` after
everything that is not a slot — where a **builder** counts as a slot, because
`ListItemScope.() -> Unit` is the trailing lambda a caller writes their content
in even though it carries no `@Composable`.

It also refuses four parameter names outright, each with the reason:
`supportingText`, `headline`, `isEnabled`, `onDismiss` — and the rest of the
nineteen rules in [`contributing.md`](contributing.md#the-shape-of-a-component):
no English in a default or an announcement, no default a caller cannot write,
time as a `Duration`, `show<Part>` for a switch, `initial<What>` for a starting
value, no two KDoc blocks in a row, a KDoc on everything a caller holds or
starts from, and no lambda parameter shadowing its function's own.

## `checkKotlinAbi`

```sh
compose/gradlew -p compose :ui:checkKotlinAbi :ui-nav3:checkKotlinAbi :haptics:checkKotlinAbi
```

Compares each library's public API — the JVM class files and the klibs for iOS,
JS and Wasm — with the dump checked in under the module's `api/` directory, and
fails on any difference. `updateKotlinAbi` rewrites the dump. Reading the klibs
means compiling every target, so CI runs it in `targets`, which does that anyway.

The Kotlin plugin's own validator, with one filter: the Compose compiler's
`ComposableSingletons` holders are left out, because they are public in the
bytecode and named by a hash of each lambda, so any edit to a default slot would
otherwise fail the check without the API having moved.

The point is the diff. A rename that reaches a consumer shows up as a pair of
lines a reviewer reads, rather than as a build that breaks after a release —
and a deliberate one comes with its line under **Breaking** in the
[changelog](../content/changelog.md) and its step in
[`migrating.md`](../content/migrating.md).

## `EverythingRespondsTest`

Presses every enabled control in every showcase and requires that something
observable changed — the semantics tree, or the toast a specimen with no state
of its own raises to say what was tapped.

`onClick = {}` looks alive while doing nothing: it still presses, still ripples,
still focuses. A control nobody can tell is dead has hidden two real defects in
this project already.

Whatever is **disabled** is exempt and nothing else is. If something turns up in
the failure message that genuinely should not respond, disable it — a control
that looks pressable and is not is the bug this exists to catch.

### It is also the slowest thing in the suite, and that is where the cap lives

Four of its eleven tests take most of a minute each. That is legitimate work —
it presses every control on a page and then re-tests each suspect alone on a
fresh composition — but it means this suite is the one that finds out what
`runTest`'s timeout actually is, and twice now it has found out on CI rather than
here.

**`runComposeUiTest(testTimeout = …)` cannot raise that cap.** The v2 runner
wraps the whole test in a `kotlinx.coroutines.test.runTest` whose own timeout
argument it leaves at the sixty-second default, and passes `testTimeout` to the
`SkikoComposeUiTest` inside, which uses it for its inner `runTest` and for
`waitForIdle`'s `ComposeTimeoutException`. Both caps apply, so the effective one
is the smaller: the parameter lowers and never raises.

The cap therefore lives in the build files, as
`systemProperty("kotlinx.coroutines.test.default_timeout", "5m")` on the `Test`
tasks of `:ui` and `:ui-catalog`. It is the outer `runTest`'s only
reachable dial.

## Screenshot goldens

Three kinds, all in `compose/ui-catalog/screenshots/`, all **compared** rather than
regenerated. A mismatch fails and writes the render plus a diff with every
changed pixel in magenta to `compose/ui-catalog/build/screenshot-diffs/`.

- **Page goldens** render a whole showcase in each scheme. They prove a page
  still draws, and they are how a change to a shared token is caught everywhere
  at once.
- **Per-component renders**, under `screenshots/components/`, are one specimen
  on its own, light and dark, driven from the registry. These are what the
  [component pages](../content/components.md) show.
- **Variant renders**, under `screenshots/components-rtl/` and
  `screenshots/components-fontscale2/`, are a few of those specimens again, right
  to left and at twice the type size: the ones with a direction in them, and
  the ones with text in a box that has to grow round it. `ComponentVariantRenderTest`
  names them. The sweeps already ask whether anything clips or stays in English;
  these are for a chevron pointing the wrong way, or a label wrapped into a
  shape nobody meant, which only a picture shows.

A component whose defining state is not its resting one also declares a
`RenderState`, which adds `<slug>-<state>-{light,dark}.png` beside the resting
pair — `swipetodismiss-revealed`, `tab-selected`, `accordion-expanded`. Resting
keeps the bare slug, so adding one moves no existing link. Add one when the
resting picture would not let a reader tell the component from a plain row, and
not otherwise: a second image a reader could have predicted from the first is a
file to keep current for nothing.

Every one of these is **cropped to the pixels it drew**, plus a 12dp margin.
They all render into the same generous card at the same density — that is what
keeps a gallery of them comparable, since a `Button` really is smaller than a
`ListItem` — and the empty space is then trimmed off. Before that, `iconbutton`
was 1.1% button. A specimen may still ask for a taller card to *fit* in, and it
costs nothing if it over-asks, because whatever it does not use is cropped away
again.

To accept an intended change:

```sh
compose/gradlew -p compose :ui-catalog:jvmTest -Pkontour.screenshots.update=true -Pkontour.tests.full=true
```

— with the full suite, or the phone pages are not drawn and stay as they were —
then **look at the result** before committing it. That step is the point — a
golden nobody looked at pins whatever was broken when it was recorded, and every
visual bug found in this project was found by looking rather than by a test.

Two things the harness does on purpose. It reports **every** mismatch from an
`@AfterTest` rather than throwing at the first, because a change that moves four
schemes would otherwise be found one run at a time. And each per-component
render is read back and required to differ from its own corner pixel: a
component that draws nothing produces a clean card, and the golden would then
*defend* the blank.

A golden that is not committed is written on the first run and passes, which
is how a new one is recorded here. On CI, which sets `CI` and throws its
checkout away, that would be a picture nobody ever compares against, and the
three chart specimens went a round like that in 0.5.0. So on CI a missing golden
fails, and its render is in `screenshot-diffs` as `<name>-actual.png` to be
looked at and committed.

### Run the gate after the last edit, not before it

Obvious, and worth writing down because it has been got wrong twice. A change
recorded as green because the gate passed *earlier in the sitting* is a change
whose last edit nobody checked: round 25 landed a stage whose fix moved four
goldens and never regenerated them, and two stages before that had left the KDoc
gate failing on a pair of unresolved `[Link]`s. Both were found a stage later, by
a gate run for something else, and in the meantime three commits claimed a green
that did not exist.

Nothing enforces this and nothing can. `git status` after the run is the whole
check: if it shows a source file the gate has not seen, the gate has not passed.

### And regenerate goldens in the same run

An update pass rewrites **every** golden the current code moves, not only the
ones that failed. Round 25's stage 6 failed nine and rewrote twenty-five: the
other sixteen were sub-threshold differences that had never been looked at.
Review what changed rather than what failed — `git status compose/ui-catalog/screenshots`
is the list, and a before/after pair of each is a few minutes that has caught a
real regression more than once.

---

## When the icons move

The icons, `io.kontour:tabler-icons-*`, follow Tabler's releases, and
`.github/workflows/icons.yml` keeps the library on the newest: on every push to
`main`, once a day and by hand it asks `maven.kontour.io` for the newest release
both styles have, and when that is newer than the pin in
`compose/gradle/libs.versions.toml` it moves every pin with
`python3 docs/checks/bump-tabler-icons.py --write <version>` — the catalogue,
`docs/checks/icondata.py`'s tarball integrity for the docs' icon browser, and a
changelog line — on a branch `bot/tabler-icons-<version>`, opens a pull request
and runs CI there with the slow classes.

What fails there is the point of it. A renamed or removed icon fails the
compile; a redrawn one is a golden diff, in the run's `screenshot-diffs`. Look
at those before re-recording them on the branch: an icon that changed shape is
a change the library's users see. The integrity is npm's own `dist.integrity`
for that version; the pull request names it, to be checked against the one
`kontour-labs/tabler` pins.

The same by hand: `python3 docs/checks/bump-tabler-icons.py --latest`, then `--write`
it. A version with a fourth part, `3.49.0.1`, is `kontour-labs/tabler`
re-releasing Tabler's `3.49.0`, and the docs' icon browser pins that npm
release's tarball.

## Two clocks, and which one a test is on

`Scene` in `Gestures.kt` drives `ImageComposeScene` by hand: every call to
`frame()` advances a counter by 16ms and renders. Animations, gestures and
anything reading `withFrameNanos` run on **that** clock, and a frame count is
exactly the right unit for them.

`delay` does not. It resolves against the wall clock, and nothing ties the two
together — a frame costs about 45ms of real time on a throttled container and
rather less on a CI runner. So "render 95 frames" is 3.6 seconds on one machine
and under 1.5 on another, and a test that waits for a `delay(1500)` by rendering
95 frames is a test whose result depends on how fast PNG encoding is.

It has caught two things out.

`OverlayMotionScreenshotTest` hit it first and could fix it at the source: its
own scaffolding did the waiting, so the `delay` became
`repeat(n) { withFrameNanos { } }` and the golden went back on the frame clock.
Its KDoc has said so since.

`ToastStackTest.eachToastKeepsItsOwnClock` could not. The `delay(durationMillis)`
is inside `Toast` — it is what the test is *about* — so there was nothing to
convert. It rendered 95 frames and called it two seconds, which was true on the
machine it was written on and false on GitHub's runners, where it began failing
the day `:ui-catalog` grew enough other tests to change what it shared a runner
with. It had been wrong since it was written and passed by luck.

The answer for that shape is `Scene.renderUntil`: render frames until a
predicate holds, bounded by a deadline in **real** milliseconds. Wait for the
event, on a deadline measured in the units the component actually uses. And
where a test measures something *before* the wait, guard it — that test now
compares the two-toast stack against a pinned-toast-only stack first, so a
machine slow enough to lose the short toast during setup fails saying the test
proved nothing rather than passing on a coincidence.

**The rule:** frames for anything animated, `renderUntil` for anything that
times itself out.

## The gesture in the test and the gesture in the hand

`SliderDragOwnershipTest` presses, moves **along** the slider's axis, and only
then strays 160px across it. It passes. The first version of `DragOwnershipTest`
copied that shape onto `SegmentedControl` and passed too — against a control that
was demonstrably broken, and that the reporter had been describing for four
rounds running.

The ordering is what decides it. Two nodes are waiting for touch slop: the
control on its own axis, the scroller above it on the other one. Whichever
crosses first claims the gesture, and once it has, the loser never gets another
chance — which the along-then-stray test proves by passing. So a gesture that
travels along the axis first has settled the question before the stray happens,
and the stray then measures nothing.

The gesture in the hand starts off-axis. Press, and move away — one motion, one
direction, whatever direction the finger took. Measured in a browser at phone
size against the built site, dragging a control 40px along its axis and a varying
distance across it:

| Across | Slope | Outcome |
|---|---|---|
| 20px | 0.50 | control tracks |
| 40px | **1.00** | **gesture lost** |
| 60px | 1.50 | gesture lost |

The threshold is a slope of one — forty-five degrees. It is not a distance at
all, which is why "stray far enough" was the wrong shape to test: stray as far as
you like, as long as you went along the axis first.

**The rule:** a pointer test whose subject is *who owns the gesture* starts the
gesture in the direction that loses, and carries a straight-along-the-axis
control beside it. Without the control an off-axis assertion cannot tell a fix
from a control that has stopped working altogether; with it, both readings are
visible in one run.

## An instrument must not share a colour with what it measures against

`ModalSheetFirstOpenTest` asks whether a sheet **rises** or snaps, and it finds
the sheet by scanning for the first near-black row. That worked for as long as
the only black thing on screen was the sheet's own body.

Round 26 made the band behind a receding sheet opaque black from its first frame,
for reasons `BackdropBlurTest` records. The test then reported `Edges seen: 0,
900` — a snap — for a sheet that was rising perfectly well: the scan was
returning row 0, the top of the *band*, on every frame. Nothing about the sheet
had changed.

The body is red now. The rule is worth stating on its own, because it is the
cheapest kind of wrong test to write and the hardest to spot afterwards: **an
instrument that shares an attribute with the thing it is measuring against will
one day measure the wrong one, and it will not say so.** The failure looked
exactly like a real regression, and it took reading the detector to tell them
apart.

## The number not reaching zero is the signal that a diagnosis is unfinished

G2 — a dark-mode sheet "flashing white around the blurred bit" — came with a
hypothesis, and the hypothesis was right. The ground behind a receding sheet was
filled at the animation's own fraction, so its first frames were nearly
transparent and whatever the app was sitting on showed through. Fixing that took
the leak from **135** levels to **64**.

Sixty-four is not zero, and the temptation at that point is to call it
antialiasing and move on. It was two more causes: a blur that treats everything
outside its layer as transparent, fading the content's own edge over the blur
radius; and the band's hole and the content's clip landing on the same
antialiased pixel, each covering most of it and neither covering all. The third
is visible with the blur switched off entirely — 80 levels on a single row —
which is what identified it as a rasteriser seam rather than a rendering effect.

Three causes, one symptom, and only the first was in the plan. **A measurement
that improves but does not resolve is evidence that the model is incomplete**,
not evidence that the fix worked.

### And when it does reach zero, check that it reached zero where the defect is

The same report came back a fourth time. All three causes above are in the
**band** — the strip the receding content vacates — and the test written for them
samples row 5, which is in the band. It reports a gap of **0** and it is telling
the truth.

The reporter was describing the other side of the same edge. A blurred layer with
a `scale` anywhere above it comes out partially transparent for about one and a
half blur radii *inside* its own boundary, and the test had no samples there at
all. Move the strip to mid-height across the content's own edge, keep the same
white-page-against-black-page comparison, and it reads:

```
58, 61, 27, 66, 22, 55, 41
```

one number per frame of the sheet arriving. **The alternation is the report.**
The reporter said flashing rather than glowing, and it flickers because the
content's edge lands on a different subpixel each frame. A test that sampled one
frame could have found the glow; only one that samples every frame finds the
flash.

`TileMode.Clamp` is the documented answer to a blur fading its own edge, and it
does not work through a scale. Six arrangements were measured — blur alone; blur
and scale on one layer; the scale on an outer layer with the blur on an inner
one; the blur forced to `CompositingStrategy.Offscreen`; with a rectangle clip;
with the squircle — and every one with a scale above the blur produced the
identical fade, byte for byte, while every one without produced none at all. That
is what turned the fix from "rearrange the layers" into "put something opaque
behind it" — after two rearrangements had already been written and reverted for
moving the number not at all.

**A passing test is a claim about the pixels it looked at**, and nothing more.
Widening the old test to cover both regions would have made one failure stand for
either cause, so the new one is separate, and the old one's KDoc now says what it
does not cover.

## Three fixes, no number moved, all three reverted

Round 27's text-selection report — *"half of the options in the text selection
toolbar disappear when you select one option, and the action doesn't even
work"* — is the clearest case this repository has of the rule earning its keep.
Three separate fixes were written, built, driven against the real site, and
reverted, because the number they were aimed at did not move.

### What is actually true, measured

Two implementations of the same four verbs, and they fail in different halves.

| | selection toolbar | right-click menu |
|---|---|---|
| the item's handler runs | **yes** — Cut removes the word | **no** — Cut leaves it |
| a write reaches the browser | **no** | **no** |
| after the click | bar stays up, verbs that need a selection still shown | menu re-renders with half its items, or closes |

And the framework's own clipboard does not write at all on this target:

```
window.isSecureContext                              true
navigator.clipboard.write / .writeText              function
ClipboardItem                                       function
selection-toolbar Copy → ClipboardItems built       1
selection-toolbar Copy → writes reaching the browser 0
right-click Copy (the synchronous ClipboardManager)  0
console                                             nothing
```

The first three rows are why this is a defect rather than a browser policy, and
the last is why it needed a harness change to see: nothing throws and nothing
warns. An entry is built with the text in it, and then nothing happens.

### The probe that settled it, and why the obvious one could not

`--clipboard` records every clipboard *call*. That cannot separate "the write was
refused" from "the write was never attempted", and those need opposite fixes. So
the recorder now also proxies `navigator.clipboard` and records every property
**read**, and counts `ClipboardItem` constructions.

That is what produced the finding. `write` and `writeText` are read while the
toolbar is being built — feature detection, and it passes — and **the counts are
identical whether or not a verb is then tapped**. The tap adds one
`ClipboardItem` and nothing else. So the write is not refused; the code that
would perform it is never entered.

`--console` went in for the same reason. Compose's web clipboard signals failure
by `console.warn` and a normal return, so a run that records nothing on the
console has ruled out every branch where the framework decided the browser has no
clipboard.

### Corroborated against the compiled framework, not only the probe

The probe's conclusion — that the code which would perform the write is never
entered — is an inference from property reads. It can be checked directly,
because the framework's own JavaScript is sitting in `build/`.

`setClipEntry` in `compose-multiplatform-core-compose-ui-ui.js` has **exactly
three exits**, and its source path is embedded in the bundle
(`compose/ui/ui/src/jsMain/kotlin/androidx/compose/ui/platform/PlatformClipboard.js.kt`):

```js
if (get_isFullClipboardApiSupported()) {
  … nativeClipboard.write(clipEntry.clipboardItems_1) …          // exit 1
} else if (isFallbackWriteTextApiAvailable()) {
  … nativeClipboard.writeText(text) …                            // exit 2
} else {
  console.warn("The browser doesn't support Clipboard.write() and Clipboard.writeText()");
}                                                                 // exit 3
```

The run recorded **no `write`, no `writeText`, and nothing on the console**. All
three exits are accounted for and none was taken, so the function was not
entered. That is no longer an inference.

### A second, separate trap in the same file, found on the way

The predicate that decides whether Copy and Cut are **drawn** is not the one that
decides whether the write **happens**, and only the second checks the origin.
From the deployed import object:

```js
'androidx.compose.foundation.internal.isClipboardWriteSupported' :
    () => Boolean(navigator.clipboard && (navigator.clipboard.write || navigator.clipboard.writeText)),
'androidx.compose.ui.platform.isSecureContext' :
    () => window.isSecureContext === true,
```

and the two lazies the write branches on are `isSecureContext() && …`.

So on **any origin that is not a secure context** — plain http, a LAN address, a
`file://` page — `navigator.clipboard` still exists, Copy and Cut are offered,
their callbacks are non-null, `cutWithResult()` deletes the text, and the write
falls through to the `console.warn`. A user loses a word and gains nothing.

That is not what is happening here — this harness serves over `127.0.0.1`, which
*is* a secure context, and the site deploys over https — but it is a real trap
for anyone serving the docs over plain http on a LAN to test on a phone, which is
the obvious thing to do. Worth knowing before it is diagnosed a second time.

### The three that were reverted

1. **Detach the write from the caller's coroutine.** Foundation copies by
   launching undispatched: it collapses the selection and builds the entry
   inline, then suspends. Collapsing the selection is what dismisses the
   toolbar, so the suspending half looked like it was being cancelled. A
   `Clipboard` wrapper that handed the write to a longer-lived scope and returned
   without suspending was written, unit-tested against a cancelled caller —
   *that* test passed both ways round — and changed nothing on the site.
2. **A platform `writeText` of our own**, `expect`/`actual` across all four
   source sets, called where the library already has the text. It compiles for
   js and wasmJs, and `navigator.clipboard.writeText` demonstrably works from
   the same page. It changed nothing, because its call site is inside a handler
   that does not run.
3. **`trapFocus = false` on the context menu.** `AnchoredDropdownMenu` hard-codes
   `trapFocus = true`, `OverlayHost` ORs it across the stack, and `TextToolbar`'s
   own KDoc describes exactly this destroying a menu that floats over a live
   field. Same symptom, same shape, and it changed nothing.

Each was plausible, each had a mechanism written out, and each was wrong. Two of
them would have shipped as "fixes" under any process that stopped at *does it
compile and does it look right*.

### What to take from it

**A fix aimed at a number is falsifiable; a fix aimed at a story is not.** The
story here — a suspending write dropped when the toolbar goes away — survived
three rounds of reasoning and one unit test, and died the moment it was asked for
a number on the reporter's own platform.

## A canary has to fail the way the fix would fail

Canarying is the habit this repository leans on hardest: break the thing on
purpose, watch the check report it, and only then believe the check. It has one
failure mode, and it took a fix that did nothing to find it.

`EverythingRespondsTest` was timing out on CI at sixty seconds. The fix was to
pass `testTimeout = 5.minutes`, and it was canaried — set the same constant to
**one second**, watch the test fail with exactly the error CI had reported,
conclude that the parameter reaches `runTest`. Green locally, shipped, and the
next CI run failed with the identical message: *After waiting for 1m*, with the
source asking for five.

The parameter did reach a `runTest`. It reached the *inner* one, and there is an
outer one whose timeout the v2 runner leaves at the default — so two caps apply
and the effective one is the smaller. **Lowering worked whether the fix worked or
not**, because `min` is `min`. The canary exercised the one direction that cannot
distinguish a working fix from a broken one.

The canary that settles it puts the two candidates in opposition: five minutes in
the source *against* ten seconds in the build file. It fails at ten, which it
could only do if the source's number is not the one in charge.

So the question to ask of a canary is not "did it fail?" but **"would it have
failed if my fix were wrong?"** Concretely:

- If the claim is *X raises a limit*, canary by raising, not by lowering.
- If the claim is *X is now cached*, canary by counting the work, not by checking
  that the picture is unchanged — an uncached version draws the same picture.
- If the claim is *X is now wired*, canary against the **unwired** code, which is
  what `ComponentDefaultsReachTest` exists for: a symmetric swap changes no value
  and is read the same number of times, so only a render catches it.

The cheap version of this question: write down what the canary would print if the
fix were absent, *before* running it. If that prediction is the same as what it
prints now, the canary is measuring something else.

The next attempt starts from the table above rather than from a hypothesis. The
open question is narrow and stated: **why does a click on a menu item not run its
handler on web, when the same click on a selection-toolbar button does?** Both
draw through the same overlay host and the same `Button`.

## A control that cannot fail is not a control

Round 28 gave `Toast` a two-axis dismiss: every direction sends it away except
the quarter aimed back into the screen. The JVM sweep covers eight compass
points for both anchors and passes, canaried — against the previous commit it
fails with exactly the three sideways cases and no others.

Confirming that on the reporter's platform took **three** instruments. The first
two produced clean-looking tables that were entirely artefact, and both failed
the same way: the subject was already gone in every arm, so the comparison had
nothing left to compare.

### What the first two instruments actually measured

`--screenshot` fires after every gesture's 1.5s sample **and** the idle window.
On the toast page that is roughly 4.3 seconds from the tap that raises the
toast, against a `ToastDefaults.DisplayDuration` of 2,500ms — so the shutter opens
after the toast has expired, whatever the gesture did. Three runs at 5px, 60px
up and 60px down came back **byte-identical**: the same empty page, agreeing
with itself for the wrong reason.

`--film` was written to get underneath that, and immediately hit its own
version of the problem. With no settle between gestures the drag arrived
*before* the toast had finished appearing, so the finger landed on the page
behind it and scrolled. What looked like "the scroller is stealing the toast's
drag" was a drag aimed at a toast that was not there yet.

The third instrument was a matched pair — a twelve-step drag that travels 2px
as the control, twelve-step real drags as the arms — and it still reported that
a `Top` toast pushed *away* from its edge dismissed, which the JVM says it must
not. That table was written up here as an unexplained JVM/browser
disagreement. **It was not one.** Re-run with the control arm printed alongside:

| old instrument, two runs | toast afterwards |
|---|---|
| 2px control | gone, gone |
| 70px away from the anchored edge | gone, gone |

Both arms empty. The instrument had no discriminating power at all, and the one
run where the control had come back "present" was the 2.5-second timer landing
on the other side of the shutter — noise read as signal.

### The instrument that works

Two changes, both aimed at the same thing — make the subject outlive the
measurement:

* raise the toast that carries an action, so the clock is
  `DisplayDurationWithAction` (5,000ms) rather than `DisplayDuration` (2,500ms);
* pass `--film` with a single frame, which swaps both 1.5s settles for
  `FILM_SETTLE_MS` and brings the whole run from tap to shutter down to about
  2.1 seconds.

Phone emulation, the `Top` anchor, four twelve-step gestures from the same
start point, three repeats each. The number is the toast's bounding box in CSS
pixels, differenced against the page at rest:

| twelve-step drag | box afterwards, ×3 |
|---|---|
| 2px — the control | `(48, 294, 341, 347)` |
| 70px **away** from the anchored edge | `(48, 294, 341, 347)` |
| 70px **toward** the anchored edge | absent |
| 90px **sideways** | absent |

Twelve runs, unanimous, and it agrees with the JVM on all four points. Rows
three and four are the dismissal the reporter asked for. Row two is the rubber
band: after being pushed 70px into the refused quarter the toast is back at the
box an undragged toast occupies, **pixel for pixel** — zero residual
displacement, against a control that is a real gesture rather than the absence
of one.

The pair that makes this readable is rows two and three. They share a start
point, a length and a step count and differ only in sign, so "row two kept its
toast" cannot be explained by the drag having missed: the same drag with the
sign flipped dismissed it.

**The rule this earns:** before believing a comparison, check that the control
arm *could* have come out the other way. A control that agrees with the
hypothesis because the subject has already vanished from both arms proves
nothing, and it is indistinguishable from a real result until you print it. A
subject with a clock needs enough life to outlast the instrument, and the way
to prove it has enough is to show two arms that actually differ.

### One thing still not measured directly

Whether the card is *visibly* displaced mid-drag — the band on the way out
rather than the return — is inferred from `rubberBand`'s arithmetic and from
the return, not photographed. Attempts to catch a mid-drag frame failed on
`--film`'s documented contention: a single `Page.captureScreenshot` shares the
CDP channel with `Input.dispatchTouchEvent`, so a frame's timestamp relative to
the gesture is not reliable, and an 80-step drag slow enough to photograph
outlives the toast it is dragging. The JVM `Scene` harness has a controlled
clock and covers this; the browser does not.

## A gesture the harness cannot deliver proves nothing either way

Round 26 tried to test that a text box raises the library's selection toolbar,
and could not, on either harness:

| Gesture | What actually happened |
|---|---|
| mouse double-click, JVM | selects a word — `TextRange(6, 13)` — and never calls `showMenu` |
| touch long-press, JVM | does not select at all, leaving `TextRange(13, 13)` |
| synthetic drag or double-click, browser | the field takes focus and the caret goes in; nothing highlights |

A pointer selection on a desktop goes to the platform's context menu, not to
`LocalTextToolbar`, so the first row is not a harness limit at all — it is the
mechanism being different from the one assumed. The rest are.

So `TextFieldToolbarTest` asserts the **install** and says in its own KDoc that it
cannot assert the gesture, and the behaviour is measured in a browser at phone
width where the touch selection is real. **A test that drives the wrong gesture
and passes is worth less than nothing**: it is a green tick against a claim
nobody checked.

### Separate "it was ignored" from "it never arrived"

The same round found a right-click in a text box drawing no menu on the web. That
has two completely different explanations — the app ignored the press, or the
press never reached the app — and they need opposite fixes.

`docs/checks/measure-web.mjs --right-click` records both halves: whether the
`contextmenu` event came back `prevented`, and whether the secondary button
arrived as a `pointerdown` at all. It arrives, as a real `pointerdown` **and**
`mousedown` with `button === 2`. That single line is what makes "no menu on the
web" a finding about the library rather than a note about the harness — and it is
also what stopped a guess being written down as a cause.

## A wrong sentence in this repository is a wrong assumption in the next round

`TextSelectionToolbar`'s KDoc and `text-toolbar.md` (both since removed, with the toolbar) both said Compose falls back
to "nothing recognisable in a browser". Round 26 repeated that claim in a new
KDoc, on the strength of the old one, and only a canary build caught it: the
fallback is a perfectly visible toolbar, a rounded pill reading
`Copy  Paste  Cut` against the library's `Cut  Copy  Paste`.

Both are real. The argument for drawing our own was never that there was nothing
there. **A claim in this repository's own documentation is not evidence** — it is
a previous round's reading, and the round that repeats it inherits its errors
along with its wording.

## What the slot conversion cost, and what pays for it

`ListItem(label = "…")` could not produce a row without an accessible name.
`ListItem { leading { +icon } }` can. That is a real regression in what the type
system guarantees, and it was the known price of moving to slots.

`ComponentContractTest.everyControlAnnouncesSomething` is what pays for it: every
component in the registry that declares a role must announce a non-empty name,
with no opt-out, so a component that *loses* its name fails rather than passing
quietly. The four bare selection controls — `Checkbox`, `RadioButton`, `Switch`,
`TriStateCheckbox` — used to be excused through a `namedByContext` flag, because
they could not name themselves and were designed to be labelled by the row they
sit in. Since 0.4.2 each takes a `contentDescription` for the one that stands
alone, the registry renders them with one, and the flag is gone.

That is a stronger guarantee than the string parameter gave, because it tests the
rendered semantics rather than the signature.

### How the DSLs are tested

**"It renders the same thing."** Every component was converted to slots and
~150 call sites rewritten, and **not one screenshot golden moved**. That is not
an assertion anybody wrote; it is the existing goldens refusing to change.

**"It does the thing a golden cannot see."** `DslBehaviourTest` covers the
positions each row is handed (including the one-row and two-row cases a
three-item example never exercises) and whether a menu closes itself. Both guards
were verified by reverting: reading the lazy builder's running offset late
instead of capturing it makes every row `Middle`, and the test says so.

---

## How sheets are tested

Two suites, because sheets fail in two different ways.

`SheetAnchorTest` (in `:ui`) covers the arithmetic: detents resolving off-screen,
duplicates colliding, a peek clamped to its container, order preserved. Pure
functions, no composition.

`SheetGeometryTest` (in `:ui-catalog`) renders a real sheet and measures **both
what the state reports and where the sheet actually landed**. Both, because they
can disagree — and when they do, the state is the half that looks right. Both
bugs found while building sheets were of exactly that kind:

- The sheet was bottom-aligned *and* offset, double-counting, so a short sheet
  was drawn entirely below the screen while `offset` reported the correct number.
- The peek detent fell back silently, because the anchor was measured against a
  sheet top that had not been set yet.

Neither was visible to a pure test, and neither was obvious in the screenshot —
the first looked like "the sheet didn't open", the second like "the peek height
is a bit generous".

---

## How performance is measured

**Counted, not timed — with two exceptions that earned it.** A stopwatch here
measures this container: a software rasteriser and no GPU. A count of measures,
layouts, draws or recompositions is CPU-bound Kotlin running the identical code
on a JVM and on a phone, so the number taken here is the number a phone sees.
Counts are therefore the gates.

| Instrument | Where | Counts |
|---|---|---|
| `PhaseCounts` + `Modifier.countPhases` | `compose/ui/src/commonTest/…/PhaseCounts.kt` | measures, placements, draws |
| `ElevationCacheTest` | `compose/ui/src/commonTest/…/foundation/` | how many times an unchanged elevated surface re-rasterises its shadow |
| `FirstOpenCostDiagnostic` | `:ui-catalog` | *times* every frame of an opening sheet, first open against later ones — diagnostic only |
| the `Counted` pattern | `OverlayRecompositionTest` | recompositions |
| `SheetState.anchorRebuilds` | `:ui`, production code | anchor rebuilds per frame |
| `IdleAnimationTest` + `Scene.stillAnimating` | `:ui-catalog` | whether a still screen wants another frame |
| `BackdropCostDiagnostic` | `:ui-catalog` | *times* frames — diagnostic only |
| `ShadowCostDiagnostic` | `:ui-catalog` | *times* frames at 0, 1 and 2 shadow layers — diagnostic only |
| `ThemeFadeCostDiagnostic` | `:ui-catalog` | *times* frames inside a fade, with and without shadows — diagnostic only |
| `ThemeSwitchCostDiagnostic` | `:ui-catalog` | *times* a switch under the overlay it is made from, and **counts** the recompositions across one |
| `FrameReadout` | `:ui-catalog`, on screen | real frames, on a real device |
| `docs/checks/check-bundle-size.py` | CI | gzip bytes the Compose gallery is |
| `docs/checks/check-bundle-size.py --site` | CI | gzip bytes that opening a page of the site fetches |
| `docs/checks/check-bundle-size.py --probes` | CI | gzip bytes an app on the library ships, one small app at a time |
| `docs/checks/probe-attribution.py` | CI, printed | what is in a probe's Wasm, by package |
| `docs/checks/measure-web.mjs` | local only | a real browser on the built gallery |

### The two things a count cannot see

**An animation that runs without being read.** `rememberInfiniteTransition`
subscribes to the frame clock when it is composed and asks for frames forever;
reading its value only decides whether the picture changes. So a component can
gate the read, draw a still image, pass every golden, produce no recompositions —
the value is read in a draw scope — and still wake the thread sixty times a
second. Four components did. `ComposeScene.hasInvalidations`, wrapped as
`Scene.stillAnimating`, is the only thing in the harness that can see it, and
`IdleAnimationTest` asserts both directions: that a determinate progress bar
settles, and that an indeterminate one does not.

**Anything about the web.** Every count above is taken on JVM Skia, and both of
the symptoms that started Round 23 — a site that takes seconds to appear, and
animation that is rough on web specifically — are properties of a browser.
`docs/checks/measure-web.mjs` opens one: it serves the built gallery, gzipping as Pages
does, and drives Chromium over the DevTools Protocol with no dependencies. It
reports when the application actually starts (the first animation frame Compose
asks for, not `first-contentful-paint`, which fires for the static boot screen),
every asset's transfer size, anything fetched twice, and how many frames the page
asks for when nothing is moving.

It stays a local diagnostic and out of CI, because there is no GPU in a container
and no meaning in a millisecond taken on a shared runner. What *is* meaningful is
comparing two runs of it with one variable changed, and `--network fast4g` makes
that comparison resemble a reader: unthrottled the whole site arrives in about a
second, which describes nobody.

### One thing it ruled out, which is worth writing down

Compose's web runtime sets `touch-action: pan-x pan-y` on the canvas it draws
into. `--eval` prints one expression from the page, and read through the shadow
root that canvas lives in, the grant is an inline style:

```
{"inline":"pan-x pan-y","computed":"pan-x pan-y","inShadow":true,"bodyOverflow":"hidden"}
```

`pan-x pan-y` hands a touch drag to the browser the moment it decides the gesture
is a pan, which looked like the whole explanation for drags dying mid-gesture on
mobile web — and the fix looked like two lines of CSS. Neither survived being
measured. A page stylesheet cannot select into a shadow root, and would lose to
an inline style if it could, so `canvas { touch-action: none !important }` does
nothing whatever; and `html, body { overflow: hidden }` leaves the browser with
nothing to pan even where the grant applies. The drags that die are dying inside
Compose, to the scroller in the page rather than to the browser. The section on
gesture ownership above has the angle at which it happens and the measurement
that separates the two: on the same page, under the same synthetic touches, a
`Slider` survived every stray and a `Switch` survived none — and no browser
distinguishes between them.

Reading a computed style is not a gesture and a synthetic touch is not a finger,
so none of this proves the grant can never matter on a real device. It proves it
was not what the reports were about, which is the claim that was needed.

`docs/checks/check-bundle-size.py` is the half that does run in CI, because bytes are the
same everywhere. Skia is ratcheted separately from the application binary — at
roughly two thirds of the payload it would swamp any total that mixed them.

The gallery's figure is the whole library and every demo, so it says how fast
those grow and nothing about what an app ships. `--probes` weighs
the five apps in [`probes/`](../../compose/probes/README.md) instead, each one the
library with a little drawn on it, and prints each against the probe it is read
from: `theme` against `empty` is what the theme alone costs every app,
`button` against `theme` is one component, and `icons` against `icon` is
forty-nine icons. A probe has its own ceiling, `PROBE_CEILINGS`, under the same
rule as the gallery's. `probe-attribution.py` then says what the weight is made of,
by package, from the binary before Binaryen stripped its names: a package in
`theme` at all is one every app pays for.

iOS cannot be weighed in CI, which has no Mac, and the probes are web apps. On
a Mac, link the gallery's framework in release and read the binary's segments:

```sh
compose/gradlew -p compose :ui-catalog:linkReleaseFrameworkIosArm64
xcrun size -m compose/ui-catalog/build/bin/iosArm64/releaseFramework/Catalog.framework/Catalog
```

That is the whole gallery, so the same caveat as the site's applies. The
resources beside it, `composeResources/` and the fonts in it, are the same in
every app.

`countPhases` has to be applied through a component's **real public content
slot**. A replica assembled by the test is the easiest way to write a performance
test that passes while the component it is named after stays slow.

Two counters have a control assertion in front of them, and should keep one: the
first draft of `SheetFramePressureTest` passed with every counter at zero on a
sheet that never moved.

### What the compiler already knew

```sh
compose/gradlew -p compose :ui:compileKotlinJvm -Pkontour.compose.reports
build/compose-reports/ui/*-composables.txt   # what is skippable, and why not
build/compose-reports/ui/*-classes.txt       # what is stable
```

Behind a property because it slows every Compose compilation. The first run of it
found 23 unstable parameters — 12 `kotlinx.datetime` and one `IntRange`, all of
them immutable types the compiler simply had no way to know about, because they
do not depend on Compose and so carry no annotation. `compose-stability.conf` at
the repository root names them and takes those 13 to zero.

That mattered more than it looks. Strong skipping is on, so an unstable parameter
is not *skipped never* — it is compared by **instance identity**. A caller
writing `LocalDate(year, month, 1)` inline hands a fresh instance every
recomposition and the whole calendar re-runs for the same day. Compared by
`equals`, it skips.

The ten that remain are all `key: Any`, and they are right as they are: a key
*should* be compared by identity.

### On a device

The frame readout is the only instrument that sees a GPU, and nothing in this
repository can run it: it needs a phone.

```sh
compose/gradlew -p compose :showcase:android:installRelease   # release, not debug
# and compiled as it will be once the phone has had an idle night with it:
adb shell cmd package compile -m speed -f io.kontour.ui.catalog
```

Judging performance from a debug build is judging the wrong thing, and a
release build without R8 is most of the way to one: until 0.4.5 the gallery's
had `isMinifyEnabled = false`, so every composable kept the source information
and trace calls Compose leaves for R8 to strip. Neither the gallery nor the
library ships a baseline profile yet, so a fresh install runs the library's
code interpreted until the phone compiles it; the `compile` line does that now,
and is the build to judge.

There is an iOS host now — `compose/showcase/ios/`, an Xcode project over the `Catalog`
framework `:ui-catalog` already produced — so the readout is reachable on that
platform too, from a Mac:

```sh
open compose/showcase/ios/KontourUI.xcodeproj    # then Product ▸ Run
```

**Release, on iOS as much as on Android.** The scheme's Run action is set to
Release deliberately rather than left at Xcode's default:
`embedAndSignAppleFrameworkForXcode` reads `CONFIGURATION` to decide which Kotlin
framework to build, so a Debug run links a Kotlin/Native binary compiled without
optimisation — the whole Compose runtime, this library's layout and every
animation in it. The cost is a slow first build, because Kotlin/Native optimises
the entire graph. `docs/checks/check-xcode-host.py` fails if the scheme drifts back.

Turn the readout on inside the gallery: the settings sheet has a **Frame times**
toggle, and it draws a mean and a worst-in-two-seconds in the top corner.

Be clear about what that host is and is not gated by. CI compiles the Kotlin for
both iOS targets and `docs/checks/check-xcode-host.py` checks the project's structure
against the repository around it — every file reference resolves, every Swift
file is compiled, the framework the project links is the one Gradle names, the
Gradle phase runs before the compile phase, the host ignores the safe area on
every edge, the plist sets `CADisableMinimumFrameDurationOnPhone`, and the Run
action is Release. What no runner here can answer is whether the app *launches*:
linking a framework needs Xcode, and this repository has no macOS job.

#### What the first run on a phone actually found

Three defects, and the useful thing about them is that **two of the three were
things this repository already knew and had not applied to the new host**:

- **The safe area, which was the one genuinely new mistake.** The host said
  `.ignoresSafeArea(.keyboard)`, which ignores the keyboard region *only*, so
  SwiftUI went on shrinking the Compose view to the safe area. This library is
  edge-to-edge by construction — `TopBar` paints its `Surface` across the full
  width and applies `windowInsetsPadding(WindowInsets.topEdges)` to its content
  *inside* that — so the bars' backgrounds stopped at the boundary, and UIKit
  still handed the hosted controller the window's `safeAreaInsets`, so Compose
  padded a second time for a status bar it had already been moved clear of. One
  modifier, two symptoms: "the top bar and bottom bar cut off the background"
  and "the content is way too inset at the top". `.ignoresSafeArea()` is the
  same statement `MainActivity` makes with `enableEdgeToEdge()`.
- **`CADisableMinimumFrameDurationOnPhone` was missing**, so iOS capped the app
  at 60Hz whatever the display could do. Compose Multiplatform's own plist check
  says so at launch, and a reader had to add the key by hand.
- **The Run action was Debug**, which is the rule the Android section three
  paragraphs up has stated since the frame readout was written. Reported as "not
  at all smooth".

The two risks flagged before that run were the wrong two. Linking a static
Kotlin framework worked with no extra `OTHER_LDFLAGS`, and the app launched.
**Fonts are still open**: `:ui` ships seven `.ttf` files through Compose
resources, nothing here has ever exercised the iOS resource path, and the
failure mode is fallback type on the first screen rather than an error — so it
has to be looked at rather than waited for.

#### Two more, from driving the build rather than the app

The third round of defects in this host, and both were the same shape as the
last round's: **a habit from somewhere else in this repository, applied where it
does not belong.**

- **`--no-daemon` in the Run Script phase.** Copied from the CI workflow, where
  a container runs one build and exits and a daemon is waste. An Xcode phase is
  the opposite case — it runs on every build, so the daemon is the difference
  between a warm rebuild and paying JVM startup and configuration every time.
  It also broke two ways at once. Gradle's Tooling API rejects the flag, so
  driving the build from Android Studio failed with `Unknown command-line option
  '--no-daemon'`; and a daemonless build cannot share the caches with the daemon
  an open IDE is already holding, so it blocks on their locks with nothing on
  screen. Xcode sat on "planning deferred tasks" indefinitely.
- **`ONLY_ACTIVE_ARCH` unset outside Debug.** Xcode defaults it to `NO` there, so
  moving the Run action to Release — the previous round's fix — quietly turned a
  simulator run into a request for an `x86_64` slice. This repository declares
  `iosArm64` and `iosSimulatorArm64` and **no `iosX64`**, on purpose, so there is
  nothing to build that slice from. One fix created the next fault, which is the
  argument for gating each of them rather than fixing and moving on.

Both are `docs/checks/check-xcode-host.py` rules now, canaried against exactly what
shipped. Rule 16 caught its own explanation first — the comment above the
command names `--no-daemon` in order to say why it is absent — which is the
second time a rule in that file has matched the prose forbidding a thing rather
than the thing. The Swift half already had comment-stripping for the same
reason; the shell half has it now.

#### When the first build looks like a hang

It may not be one. A cold `~/.konan` pulls a Kotlin/Native toolchain, and the
Release configuration then optimises the whole Compose graph. The phase now runs
Gradle with `--console=plain`, because Xcode's log is a file rather than a
terminal and the rich console redraws itself with control characters — plain
prints the downloads and task names, which is what distinguishes slow from
stuck.

To watch that happen somewhere it is visible, build the framework from a
terminal first; Xcode's phase then finds it done.

```sh
compose/gradlew -p compose :ui-catalog:linkReleaseFrameworkIosSimulatorArm64   # a simulator
compose/gradlew -p compose :ui-catalog:linkReleaseFrameworkIosArm64            # a device
```

#### First-run jank on iOS is not the thing this repository already explains

The second run on a phone reported that the *first* animation of a kind is
janky and later ones are fine. That is the same shape as a sentence already in
`FrameReadout`'s docstring — "opening a sheet for the first time runs a great
deal of code for the first time … a terrible first open and a fine second one" —
and **that explanation does not transfer**, which is worth stating before
somebody reaches for it.

That sentence is about a debug build on the JVM or Android: no baseline profile,
so the first pass through any code path is interpreted and the second is
compiled. Kotlin/Native is ahead-of-time compiled. There is no interpreter and no
JIT on iOS, so whatever is slow the first time is slow for a different reason.

Three candidates, none of them measured, and this container cannot measure any
of them — it has no GPU and no iOS runner:

1. **Skia's Metal pipeline compilation.** A blur, a drop shadow, a rounded clip
   and a run of text each need a pipeline compiled the first time they are drawn.
   That would make the cost *per kind of drawing*, paid once per kind.
2. **First composition of the animated content**, which happens *during* the
   animation that reveals it. That would make the cost *per screen*.
3. **Kotlin/Native's lazy top-level initialisation.** File-level state
   initialises on first access, and this library has a great deal of it —
   palettes, shape scales, and every `ImageVector` an icon set builds on demand.
   Per file, once.

#### The first number asked for was the instrument's ceiling, not the frame's

Asked for frame times on a first sheet open that "jumped between a few frames and
was then open", the answer came back **40.4ms worst, on iOS and on Android** —
the same figure on two different GPUs.

That was read here as strong evidence: Skia compiling a Metal pipeline would not
land on the same millisecond as Vulkan, so the cause had to be CPU-bound and
therefore reproducible on this machine. **The inference was unsound, and the
reason is in this file's own instrument.** `FrameReadout` discarded any frame over
a quarter of a second as "the app was in the background". A stall worse than that
was dropped, so both platforms reported the worst frame that happened to survive
the filter — and two runs of the same code against the same ceiling landing in
the same place says nothing about what caused the stall.

A coincidence between two platforms is evidence about whatever they share. They
shared the filter.

The filter is two seconds now, and the readout holds a **peak** — the worst frame
since it was switched on — because a rolling two-second window has moved on by the
time anybody looks up from the thing they just pressed. A once-per-launch stall
was gone before it could be read.

#### And the JVM does not reproduce it

`FirstOpenCostDiagnostic` times every frame of an opening sheet, in three arms
inside one JVM so the JIT is equally warm: a new scene with new content, the same
scene opened twice, and a new scene with **different text and different icons**.
That third arm is the discriminator — a fresh scene re-composes either way, so if
it is slow while the second open is fast, what costs is filling caches keyed by
content rather than composing a tree.

    arm            f1     f2     f3     f4     f5     f6    …    f12
    first         5.4   54.4    5.5   18.4   21.5   24.5         29.3
    again         4.1   55.3    3.7   16.0   19.6   22.1         26.6
    different     4.1   60.3    4.0   16.6   20.0   22.1         26.6

**There is no first-open effect here at all.** The three arms agree within noise,
and the one expensive frame — f2, at 54-60ms — is expensive on *every* open,
including the second. The ramp from f4 onwards is the sheet arriving: more of it
on screen each frame, and a growing dimmed backdrop behind it.

So the cause is something this container does not do. That narrows the candidates
rather than settling them, and it is worth keeping the negative result: the next
person to reach for "the first open composes more than a later one" has a table
saying it does not, measured.

#### What would settle it

A real number, from the fixed readout: open the first sheet after launch and read
the **peak** line rather than the worst. If it is in the hundreds of milliseconds,
the three candidates above are still live and the next step is to tell them apart
by *kind* — a first sheet, then a first dialog after several sheets, then the same
sheet again. If the peak is 40ms after all, then the animation is not losing
frames to a stall and the fault is in how it starts, which is a different hunt:
`EntryHost` begins its spring from a `LaunchedEffect`, so the animation's first
sample is taken on the frame after composition, and a long frame there advances
play time rather than delaying it.

Until one of those numbers exists, no fix should land. A warm-up pass that draws
every shadow and blur offscreen at launch is the obvious remedy for pipeline
compilation, pure cost for the other two, and exactly the "fix aimed at a story"
this file has a section about.

#### A warm-up was tried, and changed nothing

In 0.4.5 the warm-up was built as an experiment rather than a fix, which is the
form this section asked for: a Frames-page switch, stored on iOS for the next
launch, that opened a sheet once behind the gallery at launch — **composed
only**, to answer for code run the first time, or **composed and drawn**, to
answer for the GPU's pipelines. Each would have taken the first real sheet's
cost if its candidate were the cause.

On an iPhone 14 Pro, opened from the home screen, **neither changed the first
sheet**, and the reader judged the first sheet acceptable as it was. The switch
was removed rather than shipped. What it rules out is the two cheap remedies:
whatever is left of the first open is not paid by composing a sheet, nor by
drawing one, earlier in the same launch. The third candidate, and the
`EntryHost` timing above, are untested.

What did change the feel of the app that round was elsewhere: running it from
the home screen rather than under Xcode's or Android Studio's debugger, a
release build with R8 on Android, a scrollbar list state that no longer
composed every row of a busy page while it arrived, and an iOS fling that no
longer ran on for two seconds after it looked still. See the changelog for 0.4.5.

#### The readout's thresholds are a 60Hz assumption

`FrameReadout` colours the worst frame green below 16.7ms, amber below 33.3ms
and red beyond. Those are sixty and thirty a second, and on a ProMotion phone —
which is exactly the device that reports the plist warning — a frame budget is
**8.3ms**. The instrument will call a solid 16ms green while the display is
refreshing at 120 and the app is delivering every second frame.

So on such a phone, green currently means "made sixty", not "made the display's
rate". Reading it as the latter is how a capped app looks fine.

#### Six reports came off a phone, and only one was out of reach

The gallery installed on an Android device produced six defects in an afternoon.
The tempting conclusion is that a phone sees things a JVM cannot. The actual
count says otherwise — **five of the six were reachable from this machine the
whole time, and none of them had a test**:

| Report | Could the JVM suite have seen it? | Written afterwards |
|---|---|---|
| Dark-mode contrast too low to read | Yes — contrast is arithmetic on two colours | the fill-boundary walk in `contrastFailures` (`SchemeContrast.kt`) |
| Theme switching jitters | Yes — a shadow that steps on every frame of a fade is countable | `ThemeFadeTest.theShadowStepsOnceWhileTheSurfaceIsStillTravelling`, `ThemeFadeCostDiagnostic` |
| Text sizes misaligned at large type | Yes — compose `Catalog` under `Density(fontScale = 1.3f)` | `HostFontScaleTest`, `SettingsLabelFitTest`, `IndicatorTravelInterruptedTest` |
| Reduced motion reaches too few places | Yes — it *is* an amplitude, and an amplitude is a number | `ReducedMotionAmplitudeTest` |
| The status bar stays light in dark mode | Half — the wiring is testable, the Android actual is not | `AppearanceReportTest` |
| Accessibility settings ignore the device | **No** — there is no system here to read a setting from | `HostDensityTest` covers what happens *after* the read |

So the useful distinction is not "phone defects" versus "JVM defects". It is
**out of reach** versus **nobody looked**, and out of reach is the rarer of the
two. A platform read has no system to read from and an `expect`'s Android actual
has no test source set; almost everything else — contrast, amplitude, layout
under a font scale, a token that steps out of time with its neighbours — is a
number this machine can produce, and did produce, once somebody asked for it.

When the next device report arrives, ask which it is before reaching for the fix.
"Nothing here could have seen this" says build an instrument, or get a device
into somebody's hands. "Nothing here happened to look" says write the test the
defect should have failed — and that is the answer five times out of six.

---

## The four sweeps that vary what nothing else varies

Every other sweep in this repository drives `ComponentSpec.content`, which is a
fixed specimen with hard-coded literals inside it. Between them they cover width,
density and type size, and they cannot vary a single argument, a second pointer,
an accessibility action, or a frame after the first. These four do.

| Sweep | Varies | Found |
|---|---|---|
| `DegenerateInputTest` | the arguments a real app produces on a bad day | seven crashes |
| `StateLifecycleTest` | state changing after the component has drawn | one crash |
| `SemanticsActionSweepTest` | actions only assistive technology can reach | nothing yet; the surface the slider crash hid in |
| `TwoFingerTest` | a second pointer | nothing yet |

### Every one of them has a control, and two of them needed it

A sweep whose assertion is "nothing threw" passes just as well when nothing
happened. That is not a hypothetical:

* **`StateLifecycleTest` was built on `Scene` and could not see its own subject.**
  `ImageComposeScene.render` does not propagate an exception thrown during
  *recomposition* — only the initial composition, which happens in its
  constructor. Six tests passed while catching nothing. `runDesktopComposeUiTest`
  rethrows from `waitForIdle`, and one of the six failed immediately.
* **`SemanticsActionSweepTest` walked the merged tree** and reported zero actions
  on nine of eleven pages. Unmerged finds 31.

So each carries a test that asserts something *should* break:
`aMutationThatShouldFailDoes` drives a page count to −1, which the library
refuses by name; `theHarnessReallySendsTwoFingers` counts pressed pointers in one
event and requires two. If those pass while the sweep is broken, nothing else in
the file can tell you.

The same idea, in the same words, as the control in front of
`SheetFramePressureTest` — whose first draft passed with every counter at zero on
a sheet that never moved.

### What "passing" means in a stability sweep

Two shapes, and the difference is the whole design:

* **survives** — the input has a sensible reading, so the component renders it. An
  empty carousel is a carousel with nothing in it.
* **refuses** — the input has no sensible reading, so the component throws
  `IllegalArgumentException` naming **both itself and the parameter**. Both halves
  matter: the first version of `DegenerateInputTest` only asked for the parameter
  name, and `Stepper(range = 0 until 0)` passed it, because the standard library's
  own "Cannot coerce value to an empty range" contains the word "range". A
  precondition has to be distinguishable from the failure it replaces.

## The documentation is checked too

```sh
python3 docs/checks/check-links.py
```

Resolves every relative link and `#anchor` in **every markdown file in the
repository**, module READMEs included. A dead link in a document about how to
use something is the same class of defect as a dead callback in the catalog, and
just as checkable.

It used to walk `docs/` alone, which is how `compose/ui/README.md` came to spend the
whole extraction pointing at a directory that no longer existed — and one level
outside the repository at that. Nothing failed, because nothing looked.

### The examples compile

```sh
compose/gradlew -p compose :ui-samples:compileKotlinJvm :ui-samples:checkDocSamples
```

The examples on the pages under `docs/content/` are not written in the
documentation. They live in `ui-samples/`, which depends on `:ui` the way an app
would — so an example that reaches for something `internal`, names a parameter
that has been renamed, or calls a function that no longer exists fails the build
rather than being discovered by whoever pastes it into their app. Writing the
first batch found three such: a `Carousel` scroll method, a `NavRail` parameter
and a `TopBar` one, all of them plausible and none of them real.

A page claims a sample with a comment before the fence:

```
<!--sample:ButtonBasics-->
```

`checkDocSamples` then requires the fenced block to be that function's body,
verbatim. To update the pages after editing a sample:

```sh
python3 docs/checks/sync-samples.py --write
```

Compare by default, rewrite behind a flag — the same shape as the screenshot
goldens, and for the same reason.

**A fence with no marker is left alone**, deliberately. Plenty of blocks in
these pages are not examples: a signature under discussion, a fragment with an
ellipsis, a shell command. Requiring every one to compile would mean inventing a
context for each, and the useful examples would drown in the scaffolding.

`:ui:checkKdocSamples` covers what the compiler cannot see: the snippets
inside KDoc, and the unmarked `kotlin` fences in these pages. It parses rather
than compiles, so it catches three things only — a wrong or missing argument
name on a component or a `Modifier` extension, and a builder lambda calling
another scope's member (`supporting { }` inside a `Banner`, whose scope says
`message`). The weaker check, kept for the places the strong one cannot reach;
it is what found `DatePicker(selected = …)` still on the date picker page after
the rename.

### The API reference is a gate

```sh
compose/gradlew -p compose :ui:dokkaGenerateHtml     # compose/ui/build/dokka/html
```

The API reference, from the KDoc that is already there. It is not published
anywhere yet, and generating it in CI regardless is what stops it rotting before
it is: Dokka fails on a malformed `@param` or a `[Link]` to a symbol that no
longer exists, which is a class of KDoc defect nothing else here sees. The run
uploads the site as a build artifact.

It earns its place by being **complete** in the one way the hand-written pages
are not — every public symbol appears, whether or not anybody remembered to
write it up. The two do different jobs: Dokka knows every signature and no
reasons; `docs/content/` carries the comparisons, the "reach for this instead" and
the bug histories. `compose/ui/Module.md` is the module and package overview, and it
says so on the reference's own landing page.

`failOnWarning` is on, so this is a **gate and not a report**. It is in the list
at the top of this page for a reason: it used to run in CI only, and six broken
`[Link]`s accumulated before anyone saw them — `[Fab]` for a component called
`FloatingActionButton`, `[Select]` for a symbol in another package, and
`[WindowInsets.sheetEdges]` for an extension that is actually on the companion.
Every one of them was written by somebody who ran the whole local list and got a
clean pass.

A link to a symbol in another package needs the path, and the display form keeps
the page readable: `[Select][io.kontour.ui.components.text.Select]`.

### Every page of the site is opened

```sh
cd svelte && scripts/browsers.sh --docs
```

Builds the site and opens every page of it in Chromium, in both libraries, at 360
and 1,280 wide. Each has to draw, say nothing in the console, and fit. Those are
the three that are never intentional, and each has shipped: the old site went out
with a front page that threw on a narrow window and half its pages showing nothing,
while every gate in this file was green. The switch between the libraries, the old
`#/` addresses and the search are tried in WebKit and Firefox as well, and axe
reads five pages in light and dark.

**There are a few pictures and not one of each page.** A documentation page changes
every time somebody improves a sentence, and a review of 165 changed pictures is a
rubber stamp within a fortnight.

What a build of the site finds by itself: a link to a page or a heading that isn't
there, Markdown it can't draw, and a demo on no page.

### Every component has a page

```sh
python3 docs/checks/check-components.py
```

Ten rules.

1. Every component in `componentRegistry` has a page whose title names it.
2. No symbol is the subject of two pages.
3. Every component page is linked from a category index.
4. Every page has an interactive demo, and every demo has a page.
5. **Every public `@Composable` in `:ui` is claimed by some page.**
6. Every page shows an example that compiles.
7. Every page says what is particular about its accessibility.
8. Every page title names a declaration that exists in `:ui`.
9. The README's component count is the tree's component count.
10. Every name an accessibility section mentions exists in `:ui`.

The fifth is the one that matters, and it exists because the first four were all
green while a fifth of the library was undocumented. Rules 1–4 chain
`registry → pages → indexes → demos`, and every link in that chain is a *list* —
so nineteen overlays and sheets, five foundation primitives and six adaptive
components, none of which anybody had added to the registry, were invisible to
every gate in the repository at once. Round 16 found them by hand.

Rule 5 is anchored to the compiled surface instead. The public composables in
`:ui` are the source of truth and the pages have to cover them, so adding a
component and forgetting to document it now fails the build. A symbol is
"claimed" by being in a page's title or in its `*Also on this page: …*` line, and
the search runs over all of `docs/content` rather than only `components/` —
`KontourTheme` is a theme rather than a component, and `theming.md` is where
anyone would look for it.

The three ways to satisfy it are the three honest answers: give the component a
page, name it on the page of the thing it accompanies, or make it `internal`
because callers were never meant to reach it.

Rules 4, 6 and 7 are **ratchets**. Not every page had a demo the day rule 4
arrived, and a list of exempted names is how a defect becomes permanent — so
what is recorded is a ceiling that only ever goes down. You cannot exempt your
own page, only make the total worse.

The three ceilings say quite different things, and the numbers are the point:

| | Ceiling | Reads as |
|---|---|---|
| `MAX_WITHOUT_DEMO` | 1 | `LocaleFormats` writes numbers and dates; there is nothing to press |
| `MAX_WITHOUT_SAMPLE` | 0 | reached — every page shows compiled code |
| `MAX_WITHOUT_ACCESSIBILITY` | 0 | reached, in the round the ceiling arrived at 102 |

The accessibility ceiling is worth a note, because it is the one that moved
furthest. Writing it down as 102 was not an excuse to leave it there: the
sections were then written from what each component's source actually does —
which role it reports, what it announces, what its live region says — and doing
it that way is what turned up two real defects. `TimeField` drew its label as a
sibling `Text`, so the control's announced name was its own value; and
`MultiSelect` reported `Role.RadioButton` per option, telling every screen-reader
user that choosing a second mode of transport would clear the first.

Rules 6 and 7 are what "every page is the same shape" is enforced by, and the
shape is only half enforced — the other half is generated. The site writes a
`## API` section on every page from
[each library's source](#the-parameter-tables-are-generated), so a page that never
grows another paragraph still carries a working demo, a compiled example and a
complete parameter table.

Rules 9 and 10 are the anti-fiction pair. The README said "138 components" for
four rounds and matched nothing measurable — not the registry (49), not the pages
(103) — so the number now lives between `<!--counts-->` markers and fails the
build when it stops being true. Rule 10 does the same job for the accessibility
sections, which are dense with parameter names by design: a name renamed in
`:ui` while the prose describing it stayed put is exactly how those pages would
rot fastest.

Rule 8 is the cheapest of the ten and the only one pointing this direction.
Rules 1-4 ask whether everything in the library has a page; this asks whether the
page is about anything, which catches a component renamed in `:ui` whose page
kept the old spelling. Nothing here could detect that before.

### Every component honours the reader's settings

```sh
python3 docs/checks/check-settings.py
```

Three settings the reader chooses and a component has to answer to without
being asked: high contrast, reduced motion, and where they are. Each has suites
that render and measure — the contract suite at both tiers, the reduced-motion
sweep, the pseudo-locale sweep. This is the other half: the source patterns
that break each promise one reasonable call site at a time.

| Rule | What it finds |
|---|---|
| H1 | A quiet ground (`surfaceSunken`, `surfaceRaised`, `accent.container`) in a file with no edge and no read of the tier |
| H2 | An ink faded with `copy(alpha = …)` in a file that never reads the tier |
| H3 | A ring, tick or hairline drawn from a constant rather than from `Sizing` |
| H4 | `ButtonColours(…)` built by hand, skipping the variant's high-contrast edge |
| H5 | A `Sizing` token nothing reads |
| M | Movement — a transform, a slide or scale transition, an animated scroll, a spec-less `animateTo` — in a *function* that never reads `reduceMotion` |
| L1 | An English phrase assembled in a component, or a list joined with an English comma |
| L2 | `uppercase()` or `lowercase()` with no locale |
| L3 | A number put on screen with `toString()` |
| L4 | A table of month or weekday names |
| L5 | Absolute placement in a file that never asks which way the layout runs |

Every rule has a named allow-list, each entry with its reason, and a ceiling on
what is left that only goes down. An exemption the detector no longer finds is
a failure too, so the list cannot outlive its code. Rule M was rule 24 of
`check-components.py`, and it moved because counting per file had let one read
of `reduceMotion` excuse every transform beside it.

### The parameter tables are generated

```sh
compose/gradlew -p compose :ui:writeApiReference
```

Every component page on the site carries a full parameter table for each library —
name, type and default — and none of them is written by hand. For Compose,
`KotlinSignatures` reads `:ui`'s own source and writes
`compose/ui/build/api-reference/compose.json`. For Svelte,
`svelte/scripts/api-manifest.mjs` reads the types of each component's props. The
site is built from the two. Without the first it makes do with the names in
`design/parity/compose.json`, which is enough to write a page by, and it refuses
to be published like that.

The Kotlin parser lives in `buildSrc` rather than in a build script because three
tasks use it: `checkApiConventions`, `checkKdocSamples`, and this. One reader means
the table on the page cannot disagree with the rules the conventions check
enforces, and a renamed parameter changes the page on the next build rather than on
the day somebody notices.

Before this the tree contained no parameter table at all — not one, on any page.
That is not an oversight anybody made: 103 hand-written tables are 103 things to
keep in step with a library that changes every round, and the first stale one
makes all of them suspect.

## The Svelte library

From `svelte/`, after `npm ci`:

```sh
npm run check                       # types, in the library and the catalog
npm run test:unit                   # contrast, group corners, variable names
npm run build -w @kontour-labs/ui   # the package, and whether its exports resolve
node scripts/sizes.mjs              # what an app on the built packages weighs
scripts/browsers.sh                 # everything below, in three browsers
```

`sizes.mjs` builds the seven tiny apps in `svelte/probes`, as `compose/probes` does for
the other library, and each has a ceiling. The theme's is what every app pays. The
button's says that unused components are still being left out. Raise one with `--update`,
where the growth is the point of the change.

`scripts/browsers.sh` runs Playwright in its own Linux container, and takes about
twenty minutes for all of it. `npm run test:browser` runs the same tests, without the pictures, in
the browsers on this machine, and is the quicker one to work with.

| Test | Asks |
|---|---|
| `contract.spec.ts` | Of every specimen: does the caller's `class` land on the outside, does axe find a fault in any of four themes, does it fit 320px right to left at 200% type with nothing cut, is it named, does disabled mean disabled, is it big enough to press? |
| `components.spec.ts` | What each component does that the contract can't know: focus, loading, typing before JavaScript arrives, themes inside themes |
| `screenshots.spec.ts` | Did anything change how it looks? Chromium only |

A specimen in the catalog's `specimens.ts` is all it takes for the contract and
the pictures to cover a component.

**The pictures use the names, words, size and density of the Compose goldens**, so
the two can be laid side by side. They aren't compared by a machine: the text is
drawn by two different engines and never matches to the pixel. Sizes should, to
within half a pixel. Record with
`scripts/browsers.sh --project=screenshots --update-snapshots` and look at each
one. An arm64 container and an amd64 one draw the same picture.

## The two libraries agree

| Gate | Asks |
|---|---|
| `design-tokens.py --check` | Do both libraries hold the values in `design/`? |
| `export-strings.py --check` | Does every string have its English there? |
| `:ui:checkParityManifest`, `api-manifest.mjs` | Is each library's list of its own API up to date? |
| `check-parity.py` | Is every component, parameter, default and variant in both, or exempted with a reason? |
| `design/fixtures/` | Given the same colours, do both work out the same contrast? Given the same anchor, does a menu open in the same place? Each library's own unit tests read it |

[`parity.md`](parity.md) says what to do when one of them fails.
