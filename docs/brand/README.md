# kui logo files

| File | For |
|---|---|
| `kui-logo-on-light.svg`, `kui-logo-on-dark.svg` | The mark with the name |
| `kui-mark-on-light.svg`, `kui-mark-on-dark.svg` | The mark alone |
| `kui-mark-one-colour-black.svg` | One colour, in three strengths |
| `favicon.svg` | The browser tab. Its steps are wider, and it changes with the browser's light or dark setting |
| `favicon-16.png`, `favicon-32.png` | Browsers that don't take an SVG |
| `apple-touch-icon-180.png`, `app-icon-512.png` | App icons. For a vector, use `kui-mark-on-light.svg` |

**The mark always keeps its outer rounded shape, with clear corners. Never put it on a square.**
A phone's home screen is the exception, because it cuts every icon to a shape of its own: there the
outer violet fills the icon and the phone's mask is the outer shape.

The violets are Kontour UI's own palette. On light: `#e2cbff`, `#bb86fc`, `#7c37be`, from the outside in.
On dark: `#4a3961`, `#7c37be`, `#e2cbff`.

The letters were drawn for kui. They are outlines, so no font is needed.

The showcase's icons are made from these:

| | |
|---|---|
| Android | `compose/showcase/android/src/main/res/`, vectors, with a one-colour layer for themed icons |
| iOS | `compose/showcase/ios/KontourUI/Assets.xcassets/`, light, dark and tinted |
| Desktop | `compose/showcase/desktop/icons/` for a packaged app, `src/jvmMain/resources/kui.png` for its window |
| Web | `compose/ui-catalog/src/webMain/resources/` |
| In the app | `KuiMark.kt` in `compose/ui-catalog` |
