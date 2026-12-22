# Design

What both libraries are made from, belonging to neither:

| | |
|---|---|
| `tokens/` | Colours, type, spacing, shapes, elevation, motion, sizing |
| `strings/` | The English a component says on its own |
| `fixtures/` | Test cases that both libraries run |
| `parity/` | The mapping between the two APIs, and the written exemptions |

**None of it exists yet.** It arrives in phase 1 of
[the Svelte port](../docs/building/svelte-port.md). Until then the tokens are in
`compose/ui/src/commonMain/kotlin/io/kontour/ui/theme/`, and that is the place to
change one. [`parity.md`](../docs/building/parity.md) has the rule this folder is for.
