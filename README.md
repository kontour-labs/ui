# Kontour UI

One design system in two libraries that are kept the same:

- **Compose Multiplatform**, for Android, iOS, desktop and the web, built on
  **Foundation** with no Material. A plain Jetpack Compose app takes the same
  artifacts: see [In a Jetpack Compose app](docs/content/installing.md#in-a-jetpack-compose-app).
- **Svelte**, for SvelteKit apps: real HTML elements, drawn on the server. It is what
  we recommend for a web app.

<!--counts-->180 public components across 138 pages<!--/counts-->, every one with
a demo you can operate, a compiled example and a generated parameter table.

```kotlin
KontourTheme {
    ListItem(onClick = { open(stop) }) {
        +stop.name
        supporting { +stop.detail }
        leading { +Tabler.Outline.Bus }
        trailing { Switch(saved, onCheckedChange = ::save) }
    }
}
```

```svelte
<KontourTheme>
	<ListItem label={stop.name} supporting={stop.detail} onclick={() => open(stop)}>
		{#snippet leading()}<Icon icon={IconBus} />{/snippet}
		{#snippet trailing()}<Switch bind:checked={saved} aria-label="Saved" />{/snippet}
	</ListItem>
</KontourTheme>
```

### **[docs.kontour.io/ui](https://docs.kontour.io/ui/)**

Every component running, not pictured, with its parameters, its accessibility
and its demo. The same pages are in [`docs/content/`](docs/content), and
as Markdown for agents at
[`docs.kontour.io/ui/llms.txt`](https://docs.kontour.io/ui/llms.txt).

---

## Installing in a SvelteKit app

From 0.6.0:

```sh
npm install @kontour-labs/ui @kontour-labs/ui-kit
```

[Installing](https://docs.kontour.io/ui/installing?library=svelte) has the root layout,
which is one file.

## Installing in a Compose app

From Kontour's Maven repository, which needs no token:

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

```toml
# gradle/libs.versions.toml
[versions]
kontour = "0.5.19"

[libraries]
kontour-ui = { module = "io.kontour:ui", version.ref = "kontour" }
# Navigation 3 scene strategies over the pane scaffolds, if the app uses it
kontour-ui-nav3 = { module = "io.kontour:ui-nav3", version.ref = "kontour" }
# Charts, if the app draws any
kontour-ui-charts = { module = "io.kontour:ui-charts", version.ref = "kontour" }
```

```kotlin
// build.gradle.kts, in the shared module
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kontour.ui)
        }
    }
}
```

Releases up to 0.4.4 were on GitHub Packages and needed a token; from 0.4.5
nothing does — [migrating](docs/content/migrating.md#044-to-045) has the
change.

| Artifact | What it is |
|---|---|
| `io.kontour:ui` | The theme, the tokens and every component |
| `io.kontour:ui-nav3` | [Navigation 3](docs/content/navigation3.md) scene strategies, and page transitions that follow the back gesture |
| `io.kontour:ui-charts` | [Charts](docs/content/components/charts.md): `Chart`, `SectorChart` and `Sparkline`, in a module of their own so an app with none carries none |
| `io.kontour:haptics` | [Platform haptics](docs/content/haptics.md) with no Compose in it. `:ui` brings it; on its own for an app that wants only the effects |

Keep all four on the same version. Each is published for Android (minSdk 29),
iOS (`iosArm64`, `iosSimulatorArm64`), the desktop JVM, and the web as JS and
Wasm, built with **Kotlin 2.4.21** against **Compose Multiplatform 1.13.0**,
which is the floor: an app on 1.12 hits binary incompatibility.

## The first screen

Two wrappers at the root, once:

```kotlin
KontourTheme {
    OverlayHost {
        App()
    }
}
```

`KontourTheme` provides the tokens and follows the system's dark mode, contrast
and reduced-motion settings. `OverlayHost` is where dialogs, sheets, menus and
toasts draw. Both throw when missing, rather than drawing in the wrong palette
or nowhere. [Installing](docs/content/installing.md) has the per-platform
setup: the Android manifest flag the back gesture needs, what the web does with
the keyboard, and the rest.

Then, in this order:

- [**Components**](docs/content/components.md) — the map of all of them, by
  what they are for.
- [**Patterns**](docs/content/patterns.md) — how the pieces are meant to go
  together, and the mistakes that are easy to make: a scrollbar inside its list,
  a sheet without a host, a hand-counted group of rows.
- [**Tokens**](docs/content/tokens.md) and [**theming**](docs/content/theming.md)
  — spacing, colour, type and motion, and reskinning them.
- [**The `+` vocabulary**](docs/content/dsls.md) — how a component's content
  is written.
- [**Accessibility**](docs/content/accessibility.md),
  [**localisation**](docs/content/localisation.md),
  [**overlays**](docs/content/overlays.md),
  [**drag and drop**](docs/content/drag-and-drop.md).
- [**Changelog**](docs/content/changelog.md) and
  [**migrating**](docs/content/migrating.md) when you upgrade.

## Why no Material

Material is a design language with opinions about colour, shape, motion and
typography. Adopting it and then overriding it produces two type scales and two
elevation models fighting each other, and a component set you use a tenth of.

Foundation gives the primitives — layout, gestures, semantics, indication — with
no opinions attached. The build fails if Material arrives in the dependency
graph, transitively or otherwise, so it never ships with the library.

## Contributing

[`CONTRIBUTING.md`](CONTRIBUTING.md): running the gallery, the checks, and how a
release is cut. The conventions every component follows are in
[`docs/building/contributing.md`](docs/building/contributing.md).

## Licence

[Apache License 2.0](LICENSE). The fonts `:ui` bundles and the Unicode CLDR
plural rules it is generated from are under their own licences, listed in
[`NOTICE`](NOTICE).
