# Working on Kontour UI

One design system in two libraries: Compose Multiplatform, in `compose/`, and
SvelteKit, in `svelte/`. This file is what they share. Each has a `CLAUDE.md` of
its own with its conventions and traps: read it before working in that folder.

| | |
|---|---|
| [`compose/`](compose/CLAUDE.md) | The Gradle build: `io.kontour:ui`, `ui-nav3`, `ui-charts` and `haptics`, the gallery and the samples |
| [`svelte/`](svelte/CLAUDE.md) | The npm packages, `@kontour-labs/ui` and the rest, and the documentation site for both libraries. New in 0.6.0: [`svelte-port.md`](docs/building/svelte-port.md) is how it came to be |
| [`design/`](design/README.md) | What both libraries are made from: tokens, strings, shared test cases, and the parity manifest |
| `docs/content/` | The documentation's pages, one set for both libraries |
| `docs/checks/` | The Python checks and generators. **Run them from the top of the repository** |
| `docs/building/` | How it is built, for contributors |

The full reasons are in these files, which win where a `CLAUDE.md` disagrees:

| | |
|---|---|
| [`docs/building/parity.md`](docs/building/parity.md) | Keeping the two libraries the same: the rule, the exceptions, how to add something to both |
| [`docs/building/contributing.md`](docs/building/contributing.md) | How a component is shaped: parameter order, names, tokens, state, accessibility, and its checklist |
| [`docs/building/pages.md`](docs/building/pages.md) | Writing a documentation page for both libraries, and its compiled examples |
| [`docs/building/testing.md`](docs/building/testing.md) | Every gate, what CI runs and when, the goldens, the clocks |
| [`docs/building/releasing.md`](docs/building/releasing.md) | Tags, `maven.kontour.io`, a failed release |
| [`docs/README.md`](docs/README.md) | The library's layers and the rules that follow from them |
| [`CONTRIBUTING.md`](CONTRIBUTING.md) | Running the gallery and the everyday checks |

## The parity rule

**Nothing is added to one library without the other.** A component, parameter,
variant, state, token, string or default goes into both in the same pull request,
or it doesn't go in. Changing or removing one is the same.

There are three exceptions, and no others:

1. **A fix for a fault only one framework has.** The other library never had it.
2. **A change a framework's own upgrade forces**: Compose, Svelte or SvelteKit
   broke or renamed something.
3. **Something that can't exist on the other side**, such as Android's predictive
   back.

Before you fix something, check whether the other library has the same fault. If
it does, it isn't an exception: fix both. If you are asked for a feature in one
library, do it in both, and say so. If that can't be done now, stop and ask
rather than leaving one behind.

Each library keeps its own idiom. The same thing is `onClick` in Compose and
`onclick` in Svelte, and that is not a difference: [`parity.md`](docs/building/parity.md)
has how each Compose shape is written in Svelte.

**Until 0.6.0 is released**, both take fixes only. Everything in Compose is in the
Svelte library, and what is left is the release. A fix goes into both, and Compose's
can go out sooner as 0.5.x.

## Conventions both libraries keep

- **British spelling in the API**: `colour`, `ButtonColours`, `--k-colour-surface`.
- **Tokens, not literals**, for colours, type, spacing, shapes and motion.
- **Comments and docs say why**, in plain sentences. Match the voice of the file
  you're in.
- **Commit messages** are `Area: what changed, in words`, with a body that
  explains: `SwipeActions: past the reveal the full swipe's action grows and
  pushes the others aside`.
- **A break** gets a **Breaking** line in `docs/content/changelog.md`'s Unreleased
  section and a before and after in `docs/content/migrating.md`.

## CI

[`.github/workflows/ci.yml`](.github/workflows/ci.yml), on GitHub's runners.

**CI minutes cost the owner money. Don't start a run yourself.** Check locally
instead: the JVM tests, the goldens, `checkApiConventions`, `checkKdocSamples`
and the Python checks all run in a sandbox once Gradle's cache is warm. The
Svelte library's tests and pictures run in a container, `svelte/scripts/browsers.sh`.
Use a git worktree, so you can keep editing while a build runs. What can't run
locally is the ABI dump of every target, the bundle size and Android. That is
not a reason to run CI either: say what is unchecked, and let the owner decide
when a run is worth it. If they ask for one, batch everything first and start
**one** run, without **full** unless they ask for it. Don't re-run for each
fix, and cancel a run that a newer push has made pointless. If a run is going
when you are told to stop, cancel it.

- **It runs on pushes to `main`, on `v*` tags, and when started by hand**, and
  never on a pull request or a push to another branch. Pushing a branch is
  free. Starting a run on it is the owner's call: Actions → CI → Run workflow,
  on the branch, with **full** ticked only when asked. A run started by hand
  skips nothing.
- Jobs: *Compile every target* (about 8 min), *Build the site* (about 9),
  *Test* (about 15, or 50 with full), then *Deploy* and *Publish*. Each gate
  leaves a `passed-<gate>-<fingerprint>` marker, and a push skips the gates
  whose inputs already passed.
- A failed *Test* writes *Say what failed* to the run summary, and uploads
  `screenshot-diffs` when a golden moved.
- **`Read timed out` fetching from `maven.kontour.io`** is the bucket's
  Cloudflare cache, not the code. A `.klib` that isn't cached at the edge comes
  from R2 at tens of KB/s. Fetch the file and read its `cf-cache-status`,
  `curl -sS -o /dev/null -D - <url> | grep -i cf-cache-status`: `MISS` the first
  time, then `HIT`. **Not `curl -I`:** Cloudflare answers a HEAD with `DYNAMIC`
  whether the file is cached or not, so a HEAD says nothing. `releasing.md`'s
  *Its cache* step has the rule that fixes it.
- **A new file at the top of the repository, or directly in `compose/`, counts
  for every gate** until it is placed in the `own` or `own_compose` list in
  `ci.yml`'s `changes` job. A file Gradle never reads, like this one, also goes
  in the deploy step's list of paths that don't rebuild the site.

## Releasing

Change the changelog's `## Unreleased` to the version and its date, give every
break a section in `migrating.md`, check the API dumps, and push a `vX.Y.Z` tag.
CI publishes Compose to `maven.kontour.io` (an R2 bucket that refuses a version it
already has), then the Svelte packages to npm, where the owner approves them, and deploys the docs for that version. A
`vX.Y.Z-alpha.N` tag goes to npm alone. `releasing.md` has the
rest. The icons, `io.kontour:tabler-icons-*`, come from
`kontour-labs/tabler` in the same bucket. `docs/checks/bump-tabler-icons.py` moves
the pin.
