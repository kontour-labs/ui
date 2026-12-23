# Localisation

What changes between readers in different places, and where the library lets you
change it: the locale, how numbers and dates are written, the words, the script and
its fonts, and the direction a page reads in.

The library ships in English only, with no translations and no fonts for other
scripts. It lets you replace every word, writes every number and date the reader's
own way, and keeps every layout safe for scripts and directions that are not Latin
and left to right.

---

## The locale

<!--compose-->

`KontourTheme` takes a `locale`. By default it is the device's, followed while the
app runs: Android reports a change through its configuration, iOS through
`NSCurrentLocaleDidChangeNotification`, a browser through `languagechange`. A desktop
JVM reads its locale once.

```kotlin
// The device's language, the usual case: nothing to pass.
KontourTheme { App() }

// An in-app language setting.
KontourTheme(locale = Locale("de-DE")) { App() }
```

A locale written in the other direction from the device's sets the layout
direction too, so `Locale("ar")` on an English phone lays out right to left. A
nested theme inherits the enclosing theme's locale, as it inherits contrast and
reduced motion.

<!--/compose-->

<!--svelte-->

In Svelte, `KontourTheme` takes a `locale`, a tag such as `'de-DE'`. **Give it wherever
the page isn't in Australian English**, the same one as `<html lang>`. A server draws
the page before there is an `<html>` to read, so without a `locale` the first paint has
English numbers. If you leave it out, the outermost theme reads `<html lang>` once it is
running, and follows it.

<!--sample:LocaleTheme-->
```svelte
<script lang="ts">
	import { KontourTheme, type Strings } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children, locale }: { children: Snippet; locale: string } = $props();

	const german: Partial<Strings> = {
		peopleCount: (n) => n.select({ one: `${n.formatted} Person`, other: `${n.formatted} Personen` }),
		pageOfCount: (page, count) => `Seite ${page.formatted} von ${count.formatted}`,
	};
</script>

<KontourTheme {locale} strings={locale.startsWith('de') ? german : undefined}>{@render children()}</KontourTheme>
```

A locale written in the other direction from the page's sets the direction too, so
`locale="ar"` lays out right to left. A theme inside another has the outer one's locale
unless it is given its own.

<!--/svelte-->

## Numbers, dates and times

The theme's `formats` is a [`LocaleFormats`](components/locale-formats.md). It covers
integers grouped the reader's way, decimals, percentages and money, month and weekday
names, dates in four lengths, times on the reader's clock, relative times, lists and
plurals. Every component that puts a number or a date on screen reads it: pagination,
badges, ratings, steppers, counters, calendars, time pickers. So a German reader gets
`1.234` and `14:05`, and a reader in Cairo gets Arabic-Indic digits.

<!--compose-->

```kotlin
val formats = Theme.formats
Text(formats.date(departure, DateStyle.Medium))   // 5 Jun 2026 · 5. Juni 2026 · 2026/06/05
Text(formats.integer(riders))                      // 12,345 · 12.345 · ١٢٬٣٤٥
Text(formats.relativeTime(-5, RelativeUnit.Minute)) // 5 min ago · vor 5 Min.
```

The names and patterns are the platform's CLDR: ICU on Android, Foundation on
iOS, `Intl` in a browser, the JDK on a desktop. English is the library's own
table, with the region's conventions still read from the platform. That way the
pictures in these docs and the goldens in its tests do not change between
machines. `LocaleFormats.english()` is that table on its own. Pin a test to it.

<!--/compose-->

<!--svelte-->

<!--sample:LocaleNumbers-->
```svelte
<script lang="ts">
	import { Text, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
</script>

<Text>{theme.formats.date({ year: 2026, month: 6, day: 5 }, 'medium')}</Text>
<Text>{theme.formats.integer(12345)}</Text>
<Text>{theme.formats.relativeTime(-5, 'minute')}</Text>
```

In Svelte the names and patterns are `Intl`'s, on the server as in the browser. English
is the library's own table, so that it doesn't change between browsers. Pin a test to
`localeFormats('en-AU')`.

<!--/svelte-->

### Changing one thing

The three conventions people change most are the hour cycle, the order of a date's
parts and the first day of the week. Each can change without touching the rest:

<!--compose-->

```kotlin
val formats = Theme.formats
ProvideTokens(formats = formats.withConventions(formats.conventions.copy(hourCycle = HourCycle.H23))) {
    Timetable()
}
```

<!--/compose-->

<!--svelte-->

<!--sample:LocaleHourCycle-->
```svelte
<script lang="ts">
	import { KontourTheme, useTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
	const theme = useTheme();
</script>

<KontourTheme formats={theme.formats.withConventions({ hourCycle: 'h23' })}>{@render children()}</KontourTheme>
```

<!--/svelte-->

A locale tag can say the same in fewer words, and wins over the platform on every
target: `en-AU-u-hc-h23` is a 24-hour clock, `-u-fw-mon` a Monday week, and
`-u-nu-latn` Western digits.

<!--compose-->

On Android the reader's "Use 24-hour format" switch overrides the locale's clock,
and on iOS the 24-Hour Time switch does. Both are followed live. `LocaleFormats` is
an interface, so an app that needs one member written its own way delegates to the
one it has and overrides that member.

<!--/compose-->

<!--svelte-->

In Svelte `formats` is an object, so an app that needs one thing written its own way
spreads it: `{ ...theme.formats, time: mine }`.

<!--/svelte-->

<!--compose-->

### Where a platform cannot say

- **The JDK** has no relative-time formatter, so a desktop app in a language other
  than English says "in 5 min" in English. Before JDK 22 it has no list formatter,
  so lists are joined with commas.
- **Android before 13, and iOS**, have no "or" list and join those with commas too.

Plural rules never depend on the platform. They come from one CLDR table in the
library, generated by `docs/checks/pull-cldr-plurals.py`, so an Arabic reader gets the
same six forms on every device.

<!--/compose-->

## Words

Every word the library puts on screen is a field of
[`Strings`](theming.md#overriding). A phrase with a number in it takes a `Quantity`,
which is the number already in the reader's digits and the plural form it takes in
their language. So a translation can put the number anywhere and pick the right word
for it.

<!--compose-->

```kotlin
KontourTheme(
    strings = Strings(
        peopleCount = { n -> n.select(one = "${n.formatted} Person", other = "${n.formatted} Personen") },
        pageOfCount = { page, count -> "Seite ${page.formatted} von ${count.formatted}" },
    ),
) { App() }
```

### From your own resources

An app already has a way to translate its own words, and `Strings.from` reads the
library's through it. It asks for each field by name. For a phrase with a number, it
asks for the plural form with the `Quantity` itself. That holds the number, for a
resource system that chooses by number as Android's does, and its category, for one
that chooses by name. The phrase has `%1$s`, `%2$s` for its arguments:

```kotlin
// Android resources.
val strings = Strings.from(object : StringLookup {
    override fun text(key: String) =
        resources.getIdentifier("kontour_$key", "string", packageName).takeIf { it != 0 }?.let(resources::getString)

    override fun plural(key: String, quantity: Quantity) =
        resources.getIdentifier("kontour_$key", "plurals", packageName).takeIf { it != 0 }
            ?.let { resources.getQuantityString(it, quantity.value.toInt()) }
})
```

`python3 docs/checks/export-strings.py` writes the English as an Android
`strings.xml`, `<plurals>` included, for a translator to start from. It has the
library's words and the charts' together, since one lookup reads both. Compose
Multiplatform resources and moko-resources plug in the same way, because a
`StringLookup` is only two functions.

**`Strings()` is English whatever `locale` says.** The theme's `locale` changes how
numbers, dates and lists are written, and the layout direction. It changes no words:
those are the app's, built from the app's resources. So an in-app language setting
builds them again when it changes:

```kotlin
val strings = remember(locale) { Strings.from(lookupFor(locale)) }
KontourTheme(locale = locale, strings = strings) { App() }
```

A key the lookup has nothing for falls back to the English. The charts have words of
their own, `ChartStrings`. Build them the same way, with `ChartStrings.from(lookup)`
over the same lookup, remember them as you do `Strings`, and provide them with
`LocalChartStrings`:

```kotlin
val chartStrings = remember(locale) { ChartStrings.from(lookupFor(locale)) }
CompositionLocalProvider(LocalChartStrings provides chartStrings) { App() }
```

<!--/compose-->

<!--svelte-->

In Svelte `strings` is an object with as many of them as you have, as in the example
under [the locale](#the-locale). A missing one is said in English. `Strings` is its
type, so an editor lists them.

**`strings` don't follow `locale`.** The theme's `locale` changes how numbers, dates and
lists are written, and the direction. It changes no words: those are the app's, from
whatever it translates its own with. So an in-app language setting changes both.

The charts have words of their own, `ChartStrings`. Give yours to `provideChartStrings`
from `@kontour-labs/ui-charts`, in the layout, as a function that reads them each time:
`provideChartStrings(() => ({ noData: m.no_data() }))`.

<!--/svelte-->

## Scripts and fonts

The bundled faces, Outfit and JetBrains Mono, are Latin. For any other script the
reader gets their platform's own font, the one they read everything else in. By
default, the library makes its type scale safe for the locale's script:

- The text is told its locale, so the platform chooses the right glyphs and line
  breaks.
- Tracking goes to zero for scripts that join their letters or have no case.
- Lines get taller and leading untrimmed for scripts whose marks reach above and
  below a Latin line.
- No italic is synthesised where there is no italic tradition.

<!--compose-->

An app with its own face for a script gives it through `ScriptTypography`:

```kotlin
KontourTheme(
    scriptTypography = ScriptTypography(families = mapOf("Jpan" to notoSansJp, "Arab" to notoNaskh)),
) { App() }
```

On a Skia platform (iOS, desktop and web) this is the only way to choose Japanese
over Chinese forms of the same Han characters. On the web, Compose downloads Noto
from Google's font servers by itself for a script the bundled faces do not cover. A
strict content security policy or an offline app will refuse that, so supply the
faces and preload them with `rememberFontsPreloaded`.

<!--/compose-->

<!--svelte-->

In Svelte, an app with its own face for a script gives its CSS `font-family`, by the
script's code:

```svelte
<KontourTheme locale="ja-JP" scriptTypography={{ families: { Jpan: "'Noto Sans JP', sans-serif" } }}>
```

The app loads the font itself, with `@font-face`. `<html lang="ja">` makes a browser
choose Japanese over Chinese forms of the same Han characters.

<!--/svelte-->

Buttons and chips have a minimum height, not a fixed one. A label in a tall script or
at 200% type grows the control and is not cut off.

## Right to left

Everything that follows the reading direction is mirrored. Rows and bars start on the
right, the switch turns on towards the left, progress fills from the right, a half
star is lit on its right, and drags and arrow keys go the way they point. The colour
picker's hue and opacity tracks mirror. Its square does not, because it is a picture
of colour and not text. A knob keeps its clockwise turn. Numbers inside right-to-left
text read left to right, and counts like `+3` and `99+` are isolated so their plus
stays where it was written.

<!--compose-->

On Android, set `android:supportsRtl="true"` in the manifest. On iOS, list the
app's languages in `CFBundleLocalizations` so the system offers them.

<!--/compose-->

<!--svelte-->

In Svelte, set `dir="rtl"` on `<html>` beside its `lang`, so that the page's own
scrollbar and your own CSS turn with the components. In that CSS, write
`padding-inline-start` and not `padding-left`.

<!--/svelte-->

## Testing without a translation

`PseudoLocalised` runs a screen in a language that does not exist. It has three modes:

- **Accented**: every letter is accented, and every string bracketed and 40%
  longer. A word still in plain English was never routed through `Strings`. A
  bracket cut off is a label that truncates.
- **Bidi**: every string is reversed, the layout is right to left, and the digits
  are Arabic-Indic. Anything that still reads left to right was laid out by hand.
- **Tall**: marks are stacked above and below every letter. A clipped mark means a
  line height or a fixed box too small for half the world's scripts.

```kotlin
PseudoLocalised(PseudoLocale.Accented) { App() }
```

```svelte
<PseudoLocalised mode="accented">{@render children()}</PseudoLocalised>
```

<!--svelte-->

In Svelte it does this to the library's words, the numbers and the direction. Put your
own words through `pseudoLocalise(text, 'accented')` where the app looks them up.

<!--/svelte-->

<!--compose-->

The catalog's settings have all three modes, beside right to left. The library's own
tests run every component under them.

<!--/compose-->
