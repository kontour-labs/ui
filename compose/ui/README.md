# :ui — Kontour UI

The design system. A component library built directly on Compose Foundation,
with no Material dependency.

**Documentation lives in
[`docs/`](../../docs/README.md).** Start
there — this file is only a pointer.

- [Tokens](../../docs/content/tokens.md) — colour, type, spacing, shape, elevation, motion, sizing
- [Theming](../../docs/content/theming.md) — building a theme
- [Accessibility](../../docs/content/accessibility.md) — the contract, and how it is enforced
- [Contributing](../../docs/building/contributing.md) — adding a component

## Quick start

```kotlin
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import io.kontour.ui.foundation.Text

KontourTheme {
    Text("Departures", style = Theme.typography.titleMedium)
}
```

## Checks

```sh
compose/gradlew -p compose :ui:jvmTest             # contract, behaviour and contrast tests
compose/gradlew -p compose :ui:checkNoMaterial     # fails if Material reaches the classpath
compose/gradlew -p compose :ui:checkApiConventions # the eighteen API-shape rules
compose/gradlew -p compose :ui:checkKotlinAbi      # the public API against api/
compose/gradlew -p compose :ui-catalog:jvmTest     # the goldens and behaviour; -Pkontour.tests.full=true adds the sweeps
compose/gradlew -p compose :ui-samples:compileKotlinJvm  # the documentation's examples
compose/gradlew -p compose :ui:dokkaGenerateHtml   # the API reference, into build/dokka/html
```

## Layout

```
theme/        tokens and KontourTheme
foundation/   Text, Icon, Surface, Divider
interaction/  indication, haptics
input/        input modality, focus rings
a11y/         contrast, touch targets, semantics helpers
components/   the component library
nav/ overlay/ sheet/ layout/ motion/
```

Third-party fonts: Outfit and JetBrains Mono, under the SIL OFL, and the plural
rules from Unicode CLDR, under the Unicode License — see [`licenses/`](licenses/)
and [`NOTICE`](../../NOTICE).
