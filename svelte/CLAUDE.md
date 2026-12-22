# Working on the Svelte library

The SvelteKit half of Kontour UI: native web components, with no canvas and no
runtime UI dependency. **Nothing is here yet.** It is being ported from the
Compose library for 0.6.0, in the phases of
[`svelte-port.md`](../docs/building/svelte-port.md).

**Read [`../CLAUDE.md`](../CLAUDE.md) first**, for the rule that keeps the two
libraries the same, and [`parity.md`](../docs/building/parity.md) for how each
Compose shape is written in Svelte.

## What is decided

- SvelteKit 3 and Svelte 5.57.1 or newer. Runes only: no legacy stores, no
  `export let`, no slots.
- Native HTML first: a real `<button>`, `<input>`, `<dialog>` or `<a>` before
  anything with a role on it.
- Browsers from about the last two years. Newer CSS needs a fallback that works.
- CSS variables (`--k-…`) and scoped styles. No Tailwind, no CSS framework.
- Only `ui-kit` imports SvelteKit's `$app` modules. `ui`, `ui-charts` and
  `haptics` need Svelte alone.
- Everything renders on the server and reads correctly before JavaScript runs.

## Porting a component

The Compose source is the specification: its KDoc and its page in
`docs/content/components/` say why it behaves as it does, and its tests say what
was once broken. Read all three before writing. If something there looks wrong,
raise it rather than quietly doing it differently here: a change to the design
goes into both.
