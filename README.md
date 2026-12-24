# kui

kui is Kontour Labs' design system: components, a theme and design tokens for Compose apps and SvelteKit sites.
There are two libraries, with the same components under the same names:

- Compose, for Android, iOS, desktop and the web. It works in a Compose Multiplatform project and in an Android
  app that uses Jetpack Compose.
- Svelte, for SvelteKit. The components are HTML elements that render on the server.

<!--counts-->180 public components across 138 pages<!--/counts-->, each with a live demo:
[docs.kontour.io/ui](https://docs.kontour.io/ui/).

A list row in Compose:

```kotlin
ListItem(onClick = { open(stop) }) {
    +stop.name
    supporting { +stop.detail }
    leading { +Tabler.Outline.Bus }
    trailing { Switch(saved, onCheckedChange = ::save) }
}
```

The same row in Svelte:

```svelte
<ListItem label={stop.name} supporting={stop.detail} onclick={() => open(stop)}>
	{#snippet leading()}<Icon icon={IconBus} />{/snippet}
	{#snippet trailing()}<Switch bind:checked={saved} aria-label="Saved" />{/snippet}
</ListItem>
```

## Install it in a Compose app

You need Compose 1.13.0 and Kotlin 2.5.0, or newer. For Android and the desktop alone,
Kotlin 2.4.20 is enough. On Android, set `minSdk` to at least 29 and `compileSdk` to 37.1.

Add Kontour's Maven repository. It's public, so you don't need a token.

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

In a multiplatform project, add the library to `commonMain`. In an Android app, add the same line to
`dependencies`.

```kotlin
// build.gradle.kts
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.kontour:ui:0.6.0")
        }
    }
}
```

Then wrap your app in the theme, once:

```kotlin
KontourTheme {
    // Dialogs, sheets, menus and toasts are drawn here.
    OverlayHost {
        App()
    }
}
```

[Installing](https://docs.kontour.io/ui/installing) has the setup for each platform.

| Artifact | Contents |
|---|---|
| `io.kontour:ui` | The components, the theme and the tokens |
| `io.kontour:ui-nav3` | [Navigation 3](https://docs.kontour.io/ui/navigation3) layouts and page transitions |
| `io.kontour:ui-charts` | [Charts](https://docs.kontour.io/ui/components/charts) |
| `io.kontour:haptics` | [Haptics](https://docs.kontour.io/ui/haptics), for an app without the components. `ui` already includes it |

Use the same version of each.

## Install it in a SvelteKit app

You need SvelteKit 3 and Svelte 5.57.1, or newer.

```sh
npm install @kontour-labs/ui @kontour-labs/ui-kit
```

Then add the theme to your root layout, as in
[Installing](https://docs.kontour.io/ui/installing?library=svelte).

| Package | Contents |
|---|---|
| [`@kontour-labs/ui`](svelte/packages/ui) | The components, the theme and the tokens |
| [`@kontour-labs/ui-kit`](svelte/packages/ui-kit) | Page transitions, forms and the back button in SvelteKit |
| [`@kontour-labs/ui-charts`](svelte/packages/ui-charts) | [Charts](https://docs.kontour.io/ui/components/charts?library=svelte) |
| [`@kontour-labs/haptics`](svelte/packages/haptics) | [Haptics](https://docs.kontour.io/ui/haptics?library=svelte), for a site without the components. `ui` already includes it |

Use the same version of each.

## Documentation

- [Components](https://docs.kontour.io/ui/components)
- [Theming](https://docs.kontour.io/ui/theming)
- [Accessibility](https://docs.kontour.io/ui/accessibility)
- [Changelog](https://docs.kontour.io/ui/changelog) and [migrating](https://docs.kontour.io/ui/migrating), for
  when you upgrade
- [`llms.txt`](https://docs.kontour.io/ui/llms.txt), the same pages as Markdown for coding agents

## Contributing

[`CONTRIBUTING.md`](CONTRIBUTING.md) explains how to run the gallery and the checks. A change goes into both
libraries, with the exceptions in [`parity.md`](docs/building/parity.md).

## Licence

kui is under the [Apache License 2.0](LICENSE). It includes the Outfit and JetBrains Mono fonts, icons from
Tabler and data from Unicode CLDR, which have their own licences. [`NOTICE`](NOTICE) lists them.
