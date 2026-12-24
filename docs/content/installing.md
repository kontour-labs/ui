# Installing

How to get kui into an app: which modules there are, what each needs, and
what to set up once they resolve.

<!--compose-->

Everything is published to Kontour's Maven repository, **`https://maven.kontour.io`**,
from [`kontour-labs/ui`](https://github.com/kontour-labs/ui), under the
[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0). It is public,
so it needs no token or credentials, in CI or anywhere else.

## The modules

There are four artifacts, all in the group `io.kontour`, released together under
one version number:

| Artifact | What it is | Add it when |
|---|---|---|
| `io.kontour:ui` | The design system: the theme, the tokens and every component | Always |
| `io.kontour:ui-nav3` | [Navigation 3](navigation3.md) scene strategies over the pane scaffolds, and page transitions that follow the back gesture | The app navigates with Navigation 3 |
| `io.kontour:ui-charts` | [Charts](components/charts.md): `Chart`, `SectorChart`, `Sparkline` and `ChartDataTable` | The app draws a chart. From 0.5.0 |
| `io.kontour:haptics` | [Platform haptics](haptics.md), with no Compose in it | Never beside `:ui`, which brings it. On its own, for code that wants haptics without the design system |

**Keep them on the same version.** They are built together from one commit and
call each other's internals. `ui-nav3:0.3.0` over `ui:0.4.0` can compile and then
fail at run time with a missing method. The simplest way to avoid that is one
version catalog entry for all four, as below.

Each is published for **Android** (minSdk 29), **iOS** (`iosArm64` and
`iosSimulatorArm64`, with no Intel simulator), the **desktop JVM**, and the web as
**JS** and **Wasm**.

## Requirements

- **Compose Multiplatform 1.13.0** or newer, or on Android alone, **Jetpack
  Compose 1.13.0**: see [In a Jetpack Compose app](#in-a-jetpack-compose-app).
  The library is built against it, and an app on an older Compose hits binary
  incompatibility. (The floor was 1.12 at first, because the test suite's
  screenshot harness needs `ImageComposeScene.calculateContentSize()`. 0.5.7
  moved it to 1.13.)
- **Kotlin 2.5.0** or newer for iOS and the web, because the libraries are built with
  it and an older Kotlin can't read them there. For Android and the desktop, **2.4.20**
  or newer.
- **Android minSdk 29, and compileSdk 37.1**, which Compose 1.13's Android
  artifacts ask for: `compileSdk { version = release(37) { minorApiLevel = 1 } }`.

`:ui-nav3` brings Navigation 3 1.2.0 with it
(`org.jetbrains.androidx.navigation3:navigation3-ui` and
`androidx.navigation3:navigation3-runtime`). You can declare them yourself, at
that version or newer.

## The repositories

Use `google()` and `mavenCentral()`, which nearly every project has already, and
Kontour's repository for `io.kontour`:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        exclusiveContent {
            forRepository { maven("https://maven.kontour.io") }
            filter { includeGroup("io.kontour") }
        }
    }
}
```

`google()` is for the AndroidX artifacts that Compose and Navigation 3 depend on
on Android.

**Keep `exclusiveContent`.** It makes `maven.kontour.io` the only place Gradle
looks for `io.kontour`, which is the library and the icons it is drawn with. It
also makes that the only thing Gradle asks that repository for. If you list the
repository plainly instead, Gradle tries it for every dependency in the build
first.

**From 0.4.5.** Releases up to 0.4.4 were published to GitHub Packages, which
needs a token even to read, and are not on `maven.kontour.io`. An app on one of
those moves to 0.4.5 and drops the `maven.pkg.github.com` repository and its
credentials: [migrating](migrating.md#044-to-045) has the diff.

## Adding the modules

Put one version for all four in the version catalog:

```toml
# gradle/libs.versions.toml
[versions]
kontour = "0.6.0"

[libraries]
kontour-ui = { module = "io.kontour:ui", version.ref = "kontour" }
kontour-ui-nav3 = { module = "io.kontour:ui-nav3", version.ref = "kontour" }
kontour-ui-charts = { module = "io.kontour:ui-charts", version.ref = "kontour" }
kontour-haptics = { module = "io.kontour:haptics", version.ref = "kontour" }
```

Add them to the shared module's `commonMain`, since every module is multiplatform:

```kotlin
// build.gradle.kts
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kontour.ui)
            implementation(libs.kontour.ui.nav3)   // with Navigation 3
            implementation(libs.kontour.ui.charts) // with charts
        }
    }
}
```

Without a catalog, write `implementation("io.kontour:ui:0.6.0")`, and so on.

### In a Jetpack Compose app

An Android app that is not multiplatform uses the same artifacts. It needs no
Kotlin Multiplatform or Compose Multiplatform plugin, only the Android Gradle
plugin and Kotlin's Compose compiler, which any Jetpack Compose app has.

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

dependencies {
    implementation("io.kontour:ui:0.6.0")
    implementation("io.kontour:tabler-icons-outline:3.57.0") // to draw Tabler's icons yourself
}
```

**It is the same library, not a port of it.** On Android, the components run on
Jetpack Compose itself, from the one set of sources every platform is built from.
Every `org.jetbrains.compose` artifact the library is built against is an empty
one there, which depends on Jetpack Compose's own: `foundation-android` is a few
kilobytes with no classes, and pulls in `androidx.compose.foundation:foundation`.
The one exception is Compose resources, a small JetBrains library that loads the
bundled fonts.

Gradle takes the newer of two versions, so the library raises Compose to 1.13.0
in an app on an older Compose BOM, as any library built on it would. Kotlin,
`minSdk` and the rest are as under [Requirements](#requirements). This was checked
in November 2026 with an app on the Android Gradle plugin 9.3 and Kotlin 2.4.10,
on a Pixel: the theme, the fonts, a sheet and the icons.

---

## Setting up `:ui`

Put two wrappers at the root, once:

```kotlin
KontourTheme {
    OverlayHost {
        AppRoot()
    }
}
```

- **`KontourTheme`** provides the tokens every component reads, and follows the
  system's dark mode, contrast and reduced-motion settings live. See
  [theming](theming.md).
- **`OverlayHost`** is where dialogs, sheets, menus, popovers and toasts draw.
  It takes the back gesture while one is open. See [overlays](overlays.md).

If either is missing, the library **throws**, with "No KontourTheme found" or "No
OverlayHost found". It does not fall back, because a component in the wrong
palette, or a dialog drawing nowhere, is a bug that looks like a missing feature.

Then read [patterns](patterns.md) once, before the first screen. It shows how to
put together a scrolling screen, a group of rows and an overlay, and the mistakes
that are easy to make with each.

**Icons are yours.** Components take an `ImageVector`, so the app chooses its
set, and any `ImageVector` works. The documentation and the gallery use Tabler, as
Kontour Labs builds it: `io.kontour:tabler-icons-outline` and `-filled`, every icon
of the release, with `Tabler.Outline.*` under `io.kontour.icons.tabler`. The library
draws its own few system icons from it, so it comes with the library, from the same
repository. The site's Icons page, in its top bar, searches every one of them by
name, by Tabler's tags and by the everyday word for it, and copies the property and
its import.

**Fonts are included.** The default type is Outfit, with JetBrains Mono for code
and figures, and both are bundled. There is nothing to add unless you reskin, which
[theming](theming.md) covers.

### Per platform

- **Android.** The back gesture can animate: a sheet or dialog follows the
  finger, or a page slides under it. On Android 13 to 15, set
  `android:enableOnBackInvokedCallback="true"` on the `<application>` for this. An
  app targeting 16 has it already. For right-to-left languages, set
  `android:supportsRtl="true"`. `android.permission.VIBRATE` arrives from
  `:haptics`, below.
- **iOS.** Nothing is required. List the app's languages in
  `CFBundleLocalizations` so the system offers them. See
  [localisation](localisation.md).
- **The web.** **An app whose main home is the web is better built as a
  SvelteKit app**, with the Svelte library, than on Compose for web's canvas.
  Its pages are real HTML, so the browser's own text selection, find and zoom,
  screen readers and search engines all work on them, and there is far less to
  download. Compose for web stays supported, and is the right choice for an app
  that is mainly on phones and wants to be on the web too.

  Nothing is required. The bundled fonts are downloads there, so on a first visit
  `KontourTheme` shows nothing of the app until they are in. Otherwise the text
  would be drawn in the browser's fallback face and all move when the fonts land.
  A page that wants something on screen sooner puts it in the HTML around the
  canvas.

  For text in a script the bundled fonts do not cover, Compose fetches Noto from
  Google Fonts on its own. That matters to an app with a strict content security
  policy, or one that works offline. [Localisation](localisation.md) has the
  preload helper.

  Two things in the browser are Compose's and not the library's:

  - A headless Chromium can log "Failed to execute 'put' on 'Cache'" while the
    bundled fonts load. That is Compose Resources' own font cache, which the
    library never touches.
  - Compose 1.13 gives the browser's accessibility tree most roles and states
    itself, but marks a radio `aria-selected` where ARIA wants `aria-checked`. The
    library puts its own radios and menu items right, and
    [In the browser](accessibility.md#in-the-browser) has what it does not reach.

  On an iPhone or iPad, every browser is WebKit, which opens the keyboard only
  for a tap that lands on an input, as that tap's own default action. Compose
  draws its fields on the canvas, and its own input is there only once a field
  has the focus. So a first tap on a field would land on the canvas and get no
  keyboard. To prevent that, `KontourTheme` keeps a transparent input over each
  text field while nothing is being typed in it. The tap lands on that input, the
  keyboard opens, and the focus goes straight on to Compose's input with the
  keyboard still up. The touches go on to Compose too, so the caret goes where the
  finger was, and a drag that starts on a field still scrolls. The field's own
  buttons are left out of it.

  Some fields focus themselves a moment later: a combobox's editor, a nav bar's
  search, the box under a select's "Other". Others are dragged by a finger, such as
  an editable knob. For these, a hidden input is focused as the finger lifts, and
  holds the keyboard until Compose's own input takes it. Nothing is added off iOS.

  On a phone or a tablet, in any browser, **a focused text field's selection,
  its handles and its menu are the browser's own**, with Copy, Paste, Look Up and
  the rest where the reader expects them. Compose's input is laid over the
  field's text while it has the focus, in the same face at the same size, and
  takes the touches on it. Compose still draws the text and the caret, and the
  browser draws its selection over it. A swipe that starts on a focused field's
  text selects, and does not scroll the page.

  A field whose text is drawn as something else, such as a phone number grouped as
  it is typed, keeps Compose's selection and menu, because the browser's letters
  would not be under Compose's. The faces are the library's Outfit and JetBrains
  Mono. A theme in a face of its own has the browser's sans-serif under it, which
  is close but not exact.

  Neither of these reaches a text field of your own on `BasicTextField`.
- **The desktop.** Nothing is required. See `:haptics` for a Mac's trackpad.
  For a Mac's trackpad pinch and twist to reach
  [`transformGesture`](components/modifier-transform-gesture.md), add
  `--add-exports=java.desktop/com.apple.eawt.event=ALL-UNNAMED` to the
  application's `jvmArgs`.

  **Start faster with Compose 1.13's ahead-of-time cache.** Packaged with one,
  the gallery's desktop window drew its first frame in a median of 446ms
  against 984ms without, over ten starts each on a Mac (2026-12-04, Compose 1.13.0,
  OpenJDK 26). Packaging with it needs JDK 25 or later, and a training run: the
  plugin launches the app while it packages and keeps what it loaded.

  ```kotlin
  // build.gradle.kts
  import org.jetbrains.compose.desktop.application.dsl.AotMode

  compose.desktop {
      application {
          buildTypes.release.aot { mode = AotMode.AotPrebuild }
      }
  }
  ```

  ```kotlin
  // The training run: let the window draw, then leave.
  fun main() = application {
      Window(onCloseRequest = ::exitApplication) {
          App()
          if (System.getProperty("compose.aot.training-run") == "true") {
              LaunchedEffect(Unit) {
                  delay(10_000)
                  exitApplication()
              }
          }
      }
  }
  ```

  `createReleaseDistributable` and the release packages then carry it. Three
  things to know:

  - **It is large**: the gallery's app went from 133MB to 222MB.
  - **It is thrown away, without a word, if a file it was built from changes.**
    The app still starts, at the slower speed. A copy that does not keep files'
    times counts as a change: `cp -R` of the packaged app was enough. Copy with
    `ditto` or `cp -Rp`, and run with `-Xlog:aot` once to see it used.
  - **It is built on the machine that packages**, so a CI job that packages
    needs a display for the training run.

## Setting up `:ui-nav3`

Pass the strategies to `NavDisplay`, inside the `OverlayHost` the app already
has. It has to be inside because the supporting pane becomes a sheet on a narrow
window, and a sheet draws in the host:

```kotlin
NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(rememberListDetailSceneStrategy()),
    sceneDecoratorStrategies = listOf(rememberPageTransitionStrategy()),
    entryProvider = entryProvider { … },
)
```

`rememberPageTransitionStrategy()` is the page transition and the back gesture's
motion on every screen. The list-detail and supporting-pane strategies are for
the screens that use those layouts. [Navigation 3](navigation3.md) covers all of
it. The predictive back gesture needs the Android manifest flag above to animate
here too.

## Setting up `:haptics`

Beside `:ui`, there is nothing to set up: the theme plays through it, and every
component that answers with a haptic already does.

On its own, make a player and play effects:

```kotlin
val haptics = Haptics(context, view)      // Android
val haptics = Haptics()                   // iOS, the desktop, the web

haptics.play(HapticEffect.Selection(fine = true))
```

- **Android.** The module's manifest declares `android.permission.VIBRATE`,
  which merges into the app. It is a normal permission, granted at install and
  never prompted for. If you remove it (`tools:node="remove"`), the system's
  feedback constants are left, which need no permission.
- **iOS.** A static framework may need `-framework CoreHaptics` in the app's
  linker flags.
- **The desktop.** Works on a Mac's Force Touch trackpad, on Java 22 or later. Run
  with `--enable-native-access=ALL-UNNAMED` to keep Java from warning about the
  native call. The jar ships the ProGuard rule a minified build needs.
- **The web.** Uses the Vibration API, where a browser has one: Chrome on
  Android. Firefox and Safari have none.

[Haptics](haptics.md) has the effects, and what each platform can play.

---

## Older browsers

Kotlin/Wasm needs a browser with WebAssembly garbage collection: Safari 18.2,
Chrome and Edge 119, Firefox 120, or newer. Anything older shows the loading
page and goes no further. That includes every iPhone and iPad below iOS 18.2,
so every iPhone 8 and X, and a Mac that cannot update past Monterey.

**An app that has to reach them builds in compatibility mode**, which
Compose Multiplatform has had since 1.9. The app is compiled for both `js` and
`wasmJs`. The page loads the Wasm build where the browser can run it, and the
JavaScript build where it cannot.

```kotlin
// The web app's build.gradle.kts
kotlin {
    js {
        browser()
        binaries.executable()
    }
    wasmJs {
        browser()
        binaries.executable()
    }
}
```

```sh
./gradlew :webApp:composeCompatibilityBrowserDistribution
```

The page to deploy is in `webApp/build/dist/composeWebCompatibility/productionExecutable`.
Each browser downloads only the build it runs.

Every library the app uses has to be published for `js` as well as `wasmJs`, or
the app cannot use compatibility mode at all. Kontour's modules are, and will stay
so for this reason. Dropping `js` was considered in November 2026, for 0.5.4, since
it costs the library a second compile. It was kept because without it a Kontour app
had no way to open on an older iPhone.

**The JavaScript build is the slower of the two**, noticeably so for an
interface drawn on a canvas, and it runs on the devices that are already the
slowest. It gives those readers the app instead of a blank page, but not at the
same speed.

---

## The page's script

**An app's page needs one script**, in its `<head>` before the app's own script,
for two things Compose's web build does not do for itself:

```html
<script>
    (function () {
        // Skia's drawing context, one for each canvas, for the life of the page.
        var contexts = new Map(), kept = new Set(), lastCanvas = null;
        var getContext = HTMLCanvasElement.prototype.getContext;
        HTMLCanvasElement.prototype.getContext = function (type) {
            if (type === "webgl2" || type === "webgl") lastCanvas = this;
            return getContext.apply(this, arguments);
        };
        function viaJs(imports) {
            if (!imports || typeof imports !== "object") return imports;
            var out = {}, changed = false;
            Object.keys(imports).forEach(function (name) {
                var module = imports[name];
                if (name.indexOf("skiko") < 0 || !module || typeof module !== "object") { out[name] = module; return; }
                var wrapped = {};
                Object.keys(module).forEach(function (key) {
                    var f = module[key];
                    wrapped[key] = typeof f === "function" ? function () { return f.apply(null, arguments); } : f;
                });
                var make = module.org_jetbrains_skia_DirectContext__1nMakeGL;
                var finalize = module.org_jetbrains_skia_impl_Managed__invokeFinalizer;
                if (typeof make === "function" && typeof finalize === "function") {
                    wrapped.org_jetbrains_skia_DirectContext__1nMakeGL = function () {
                        var canvas = lastCanvas, context = canvas && contexts.get(canvas);
                        if (context) return context;
                        context = make.apply(null, arguments);
                        if (canvas && context) { contexts.set(canvas, context); kept.add(context); }
                        return context;
                    };
                    wrapped.org_jetbrains_skia_impl_Managed__invokeFinalizer = function (finalizer, pointer) {
                        if (kept.has(pointer)) return;
                        return finalize.apply(null, arguments);
                    };
                }
                out[name] = wrapped;
                changed = true;
            });
            return changed ? out : imports;
        }
        var instantiate = WebAssembly.instantiate;
        WebAssembly.instantiate = function (source, imports) { return instantiate.call(WebAssembly, source, viaJs(imports)); };
        var streaming = WebAssembly.instantiateStreaming;
        if (streaming) WebAssembly.instantiateStreaming = function (source, imports) { return streaming.call(WebAssembly, source, viaJs(imports)); };
    })();
</script>
```

**Safari on iOS 27.2 needs it to draw at all.** Compose draws with Skia. There, a
Kotlin/Wasm app's calls into Skia start arriving with their floating-point
arguments wrong after a few hundred of them. A shadow's blur fails with
`RuntimeException: Can't wrap nullptr`, text measures to nothing, and the
screen's controls pile up in its top left corner. This was found in November 2026
on an iPhone, and only there: Chrome, Firefox and Safari on a Mac do not do it.
The calls go wrong only when they pass straight from the app's WebAssembly module
into Skia's, so the script puts a plain JavaScript call in between.

**Every browser resizes faster with it.** Compose web makes a new Skia context
each time the window changes size. It leaves the old one to the garbage collector,
with everything Skia had built: its compiled GPU programs, its glyph atlas, its
cached paths. In Chrome on a Mac, a step of a window being dragged wider cost
15–21ms, and Skia's memory went from 18MB to 54MB over a hundred of them. The
script keeps one context for each canvas instead. A step then costs 0–8ms, and the
memory stays where it was.

The script runs in every browser, so there is nothing to detect. The library
cannot do either job for itself, because the module is already linked by the time
any Kotlin runs. The Compose gallery's page on this site has the script, and each part can come out
once Compose or Safari no longer needs it.

**Test on an iPhone over HTTPS.** Safari on iOS 27 runs a page served over plain
HTTP without its JavaScript and WebAssembly compiler, which makes it some thirty
times slower. That includes a development server on the local network. Timings
from a `http://` page say nothing about the app.

---

### Printing, and a lost canvas

**Cmd+P can take a Compose page down for good.** A second script and a print
stylesheet stop it. Two things go wrong:

- A print lays the page out again at the paper's size. Compose follows its
  container there and redraws its canvas for the printer, which reads it back
  empty, so the printout is blank.
- The browser may drop the canvas's WebGL context over a print, or when the GPU is
  reset. Nothing brings it back: Compose does not ask for the context to be
  restored, so the browser refuses, and the page is frozen until it is reloaded.

This was found on the docs site in Chrome, 2026-12-04, on Compose 1.13.

The script keeps the page at its on-screen size while the browser prints. It also
asks for a lost context back, and reloads the page when it comes:

```html
<script>
    (function () {
        var kept = null;
        window.addEventListener("beforeprint", function () {
            var html = document.documentElement, body = document.body;
            kept = [html.style.width, html.style.height, body.style.width, body.style.height];
            var w = window.innerWidth + "px", h = window.innerHeight + "px";
            html.style.width = w; html.style.height = h; body.style.width = w; body.style.height = h;
        });
        window.addEventListener("afterprint", function () {
            if (!kept) return;
            var html = document.documentElement, body = document.body;
            html.style.width = kept[0]; html.style.height = kept[1]; body.style.width = kept[2]; body.style.height = kept[3];
            kept = null;
        });
        var getContext = HTMLCanvasElement.prototype.getContext;
        var watched = new WeakSet();
        HTMLCanvasElement.prototype.getContext = function (type) {
            if ((type === "webgl2" || type === "webgl") && !watched.has(this)) {
                watched.add(this);
                this.addEventListener("webglcontextlost", function (e) { e.preventDefault(); });
                this.addEventListener("webglcontextrestored", function () { window.location.reload(); });
            }
            return getContext.apply(this, arguments);
        };
    })();
</script>
```

The stylesheet prints a line of your own instead of the app. It is on the root
element because Compose replaces the body's children with its own as it starts,
so a note in the body is gone by the time anyone prints:

```css
@media print {
    html, body { overflow: visible; background: #ffffff; }
    body { visibility: hidden; }
    html::before {
        content: "This page is an app, and does not print.";
        display: block;
        padding: 48px;
        font: 15px/1.5 system-ui, sans-serif;
        color: #121212;
    }
}
```

A reload starts the app again. Keep what matters in the address, such as the page
the reader was on, and the app comes back where it was. An app whose state is
worth more than a reload can listen for `webglcontextlost` itself and save it
first.

## The size of an app

The library is large, and an app ships only the part of it that it uses.

**On the web and on iOS, nothing needs turning on.** A production Kotlin/Wasm
or Kotlin/JS build is compiled as a whole program: the compiler starts from
`main` and keeps only what it can reach, and Binaryen then optimises what is left.
Kotlin/Native links an iOS app the same way. A component the app never calls, or a
Tabler icon it never names, is not in the binary at all. For this reason each icon
is its own declaration, built the first time it is drawn.

**On Android, R8 does the same**, with `isMinifyEnabled = true` in the release
build type. The library needs no keep rules of its own there.

**On the desktop, nothing is shrunk unless you ask.** A JVM app ships every
class of every dependency, and the icons alone are some six thousand. Compose
Desktop shrinks with ProGuard in its release build:

```kotlin
// build.gradle.kts
compose.desktop.application {
    buildTypes.release.proguard {
        isEnabled = true
        configurationFiles.from("proguard-rules.pro")
    }
}
```

The library needs one rule there, for the class `:haptics` loads by name on a
Mac (see [Haptics](haptics.md)). Its jar carries the rule in
`META-INF/proguard/kontour-haptics.pro`. If your shrinker does not read rules out
of dependencies, copy it into the app's own file. Without it the app still runs,
and the trackpad silently stops tapping:

```
# proguard-rules.pro
-keep class io.kontour.haptics.MacTrackpadFfm { <init>(); }
-dontwarn java.lang.foreign.**
```

**Every app pays for** whatever `KontourTheme` itself refers to: the type scale's
fonts, the default English of every component, and the locale data for formatting
numbers and dates. The fonts are about 350 KB. They ship with the app on every
platform but the web, where they are fetched as they are first drawn. `probes/` in
the repository weighs this, an app at a time.

---

## When it fails

| What you see | What it is |
|---|---|
| `Could not find io.kontour:ui:0.4.4` | Versions up to 0.4.4 are only on GitHub Packages. Move to 0.4.5 or newer |
| `Could not find io.kontour:…` for a version that exists | `maven.kontour.io` is missing from the repositories, or is not the one `exclusiveContent` names for `io.kontour` |
| `401 Unauthorized` from `maven.pkg.github.com` | The old GitHub Packages repository is still in `settings.gradle.kts`. Remove it |
| AndroidX artifacts will not resolve | `google()` is missing from the repositories |
| Resolution succeeds but the classes are missing on one platform | A variant did not publish. Each module should have seven per version: the module itself, and one each for `-android`, `-iosarm64`, `-iossimulatorarm64`, `-js`, `-jvm`, `-wasm-js` |
| `NoSuchMethodError` or a linkage error from inside `io.kontour` | The modules are on different versions, or Compose Multiplatform is older than 1.13.0 |
| "No KontourTheme found" or "No OverlayHost found" | The root wrappers under [Setting up `:ui`](#setting-up-ui) are missing, or the screen is composed outside them, in a separate window or a dialog of the platform's own |

## Working from source

An app that has this repository checked out beside it can use the sources in place
of the published artifacts, to change the library and the app together. Do it with
a conditional `includeBuild`, which swaps all four modules at once:

```kotlin
// settings.gradle.kts
if (providers.gradleProperty("kontour.ui.local").orNull.toBoolean()) {
    includeBuild("../ui")
}
```

Keep it off by default. CI and a fresh clone should build with the published
artifacts, or only the release job ever tests them.

<!--/compose-->

<!--svelte-->

In Svelte, the library is npm packages for a SvelteKit app, from 0.6.0. They are the
design system of the Compose Multiplatform library, as real HTML elements, from
[`kontour-labs/ui`](https://github.com/kontour-labs/ui), under the
[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

## The packages

```sh
npm install @kontour-labs/ui @kontour-labs/ui-kit
```

| Package | What it is | Add it when |
|---|---|---|
| `@kontour-labs/ui` | The design system: the theme, the tokens and every component | Always |
| `@kontour-labs/ui-kit` | [What ties it to SvelteKit](navigation3.md): page transitions, the way back, overlays the back button closes, forms, and the reader's choice of theme | The app is a SvelteKit one |
| `@kontour-labs/ui-charts` | [Charts](components/charts.md): `Chart`, `SectorChart`, `Sparkline` and `ChartDataTable` | The app draws a chart |
| `@kontour-labs/haptics` | [Haptics](haptics.md) for the browser, with no Svelte in it | Never beside `ui`, which brings it. On its own, for code without the design system |

**Keep them on the same version.** `ui-kit` and `ui-charts` use `ui`'s internals, so
each asks for exactly its own version of it, and npm refuses a mixture. Upgrade them in
one command: `npm install @kontour-labs/ui@latest @kontour-labs/ui-kit@latest`.

They need **Svelte 5.57.1** or newer, and `ui-kit` needs **SvelteKit 3**. They are for browsers from about the last two years. Where
newer CSS is missing, such as a smoothed corner, a plainer drawing takes its
place.

## The root layout

<!--sample:InstallingLayout-->
```svelte
<!-- src/routes/+layout.svelte -->
<script lang="ts">
	import '@kontour-labs/ui/fonts.css';
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import { Appearance, KontourKit, type AppearanceChoices } from '@kontour-labs/ui-kit';
	import { untrack, type Snippet } from 'svelte';

	let { children, data }: { children: Snippet; data: { appearance: AppearanceChoices } } = $props();

	// What the reader has chosen, which `appearance.choose({ darkTheme: true })` changes.
	const appearance = untrack(() => new Appearance(data.appearance));
</script>

<KontourTheme {...appearance.choices}>
	<KontourKit>
		<OverlayHost>
			<div data-k-page>{@render children()}</div>
		</OverlayHost>
	</KontourKit>
</KontourTheme>

<style>
	:global(html) {
		background-color: var(--k-colour-background);
	}
	:global(body) {
		margin: 0;
	}
</style>
```

- **`KontourTheme`** brings the tokens every component reads, as CSS variables, and
  follows the device's dark mode, contrast and reduced motion. See
  [theming](theming.md).
- **`KontourKit`** tells the library's navigation which page is open, and moves
  one page to the next. `data-k-page` goes on the one element that holds the page.
- **`OverlayHost`** is where dialogs, sheets, menus and toasts draw. See
  [overlays](overlays.md).
- **`fonts.css`** is Outfit and JetBrains Mono, served from the app itself. Leave it
  out for a typeface of your own.

A component outside the theme, or a dialog with no host, **throws** and says what is
missing.

In `app.html`, say what language the page is in, and let it reach the edges of a
phone's screen:

```html
<html lang="en-AU">
	<head>
		<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
```

**Give the theme a `locale` too, wherever the page isn't in Australian English**, the
same one as `<html lang>`. It needs one because the server draws the page before
there is an `<html>` to read. [Localisation](localisation.md) has the rest.

Then read [patterns](patterns.md) once, before the first page.

## The reader's own choice of theme

With nothing set up, the reader's device decides, in CSS, and the page is right
before any JavaScript has run. If the app lets the reader choose, the server has to
know what they chose. Otherwise a reader who asked for dark is shown a white page
first. `Appearance` keeps the choice in a cookie, and two files read it back:

<!--sample:InstallingHooks-->
```ts
// src/hooks.server.ts
import { handleAppearance } from '@kontour-labs/ui-kit';

export const handle = handleAppearance;
```

<!--sample:InstallingLayoutServer-->
```ts
// src/routes/+layout.server.ts
import { readAppearance } from '@kontour-labs/ui-kit';
import type { Cookies } from '@sveltejs/kit';

export const load = ({ cookies }: { cookies: Cookies }) => ({ appearance: readAppearance(cookies) });
```

The hook writes the choice on `<html>`, which no component can reach on the server.
If you have hooks of your own, use `sequence(handleAppearance, …)`. To change the
choice, call `appearance.choose({ darkTheme: true })`. `undefined` goes back to the
device's.

## What it adds to a page

An app ships what it uses. Compressed, scripts and styles together, and beside the 12 KB
of Svelte itself:

| | |
|---|---|
| The theme | 27 KB, once |
| A button | 3 KB more |
| A sheet, with the host it opens in | 29 KB more, some of it shared with every other overlay |
| A `Sparkline` | 2 KB more |
| A `Chart` | 48 KB more |

The fonts are files of their own. A browser fetches only the weights a page uses.

## What a server renders

The server renders everything. The HTML it sends has the components drawn, in the
right theme and the right layout for the window, and links, forms and press feedback
work before the JavaScript has loaded. Two things follow:

- **Don't choose what to draw from `useTheme().isDark`**, or `contrast` or
  `reduceMotion`. A server can't see the device, so it guesses light, standard and
  full movement. A CSS variable is right in both places.
- **Give anything that goes somewhere an `href`**, and not an `onclick` that
  navigates. The browser and the reader then both have a link.

## Icons

An icon is any Svelte component that draws an `<svg>`, so the app chooses its set. The
documentation uses Tabler's: install it with
`npm install @tabler/icons-svelte-runes`, and give an icon as
`<Icon icon={IconBus} />`. The few icons the library draws itself are built in.

<!--/svelte-->
