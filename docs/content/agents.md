# Agents

How an agent reads this documentation, whether that is Claude Code or anything else
that fetches a URL and reads what comes back.

## The Markdown, not the page

Every page of the site is a real page, at `https://docs.kontour.io/ui/<path>`,
with its text in the HTML. Every page is also published as the Markdown it was
built from. Read that version: it has the same words and both libraries' examples,
and none of the site around them.

| | What it is |
|---|---|
| `https://docs.kontour.io/ui/llms.txt` | The index: every page, one line each, with its first sentence. Start here |
| `https://docs.kontour.io/ui/md/<path>.md` | One page, samples included, e.g. `md/components/button.md` or `md/tokens.md` |
| `https://docs.kontour.io/ui/llms-full.txt` | Every page in one file, about 1.8 MB. Search it, don't read it |
| `https://docs.kontour.io/ui/api/` | The API reference, generated from the KDoc: Compose's, as HTML |

The path in a Markdown URL is the path in the site's own address, so
`/ui/components/nav-bar` on the site is `/ui/md/components/nav-bar.md` here. Links
between pages are relative and resolve the same way. The site's old addresses,
`/ui/#/components/nav-bar`, still work in a browser.

## Two libraries on one page

Every page is for both libraries, Compose Multiplatform and SvelteKit. On the site
a reader picks one, and `?library=svelte` on a page's address shows its Svelte half.
The Markdown has both, marked:

- a `kotlin` example is Compose's and a `svelte` one is Svelte's;
- what is between `<!--svelte-->` and `<!--/svelte-->` is Svelte's alone, and between
  `<!--compose-->` and `<!--/compose-->` Compose's;
- everything else is true of both.

A page with nothing marked for Svelte, and no `svelte` example, may be for something
the Svelte library doesn't have yet.

## No sign-in

The site and the Markdown are public. Any fetch tool reads them, Claude Code's
`WebFetch` included, with no token and no headers. An environment with
restricted network access has to allow `docs.kontour.io`.

The source is public too, at `https://github.com/kontour-labs/ui`. The comment on
every declaration is the most detailed account of what it does. An agent that has
the Compose library's sources jar in its Gradle cache can read the same there, and
the Svelte packages carry theirs in `node_modules/@kontour-labs`.

An agent working in this repository needs none of this: `docs/content` is
the same Markdown, and reading it there is faster.

## Upgrading

`md/changelog.md` lists what each release changed, newest first, and
`md/migrating.md` has what an upgrade has to change, as code before and after.
To move an app from one version to another:

1. Read every entry after the version the app is on, up to and including the
   one it is moving to.
2. Make each **Breaking** change it lists, as its section in `md/migrating.md`
   writes it.
3. Check each **Changed** line against the screens that use it.

The compiler finds the rest, or `svelte-check` in a Svelte app.

## A `CLAUDE.md` for an app built on the library

Paste this into the app's `CLAUDE.md`:

<!--compose-->

> **Kontour UI.** This app's components come from `io.kontour:ui`. Its
> documentation is at `https://docs.kontour.io/ui/`: read the Markdown it is
> built from, where a `svelte` example or a part between `<!--svelte-->` comments
> is for the other library.
> `https://docs.kontour.io/ui/llms.txt` lists every page, and
> `https://docs.kontour.io/ui/md/<path>.md` returns one.
> Before writing a screen, find the component for it in the index and read its
> page, and read `md/patterns.md` once: prefer the library's component to a
> hand-built one, and its tokens (`Theme.spacing`, `Theme.colours`,
> `Theme.typography`) to literal values.
> Layout rules that are easy to get wrong, each explained in
> `md/patterns.md#space-what-a-component-gives-and-what-you-add`:
> rows in a `LazyColumn` come through `listSection` (no `verticalArrangement`)
> or a single `listGroup` (`spacedBy(ListItemDefaults.Spacing)`), never a bare
> `ListItem` per item with a spacing step between; a scroller fills the screen
> and takes the `Scaffold`'s padding plus `Theme.spacing.md` as its
> `contentPadding`, with no `safeDrawingPadding()` on top; sections on a page
> are `lg` apart, form fields `md`, buttons side by side `xs` with `weight(1f)`;
> `Card`, `Dialog`, `SheetHeader` and `EmptyState` pad themselves, while a
> card's children and a sheet's body are spaced and inset by you.
> When the app moves to a newer `io.kontour` version, read `…/ui/md/changelog.md`
> for every release in between, and make each **Breaking** change it lists, as
> `…/ui/md/migrating.md` writes it.

<!--/compose-->

<!--svelte-->

> **Kontour UI.** This app's components come from `@kontour-labs/ui`, and what ties
> them to SvelteKit from `@kontour-labs/ui-kit`. Its documentation is at
> `https://docs.kontour.io/ui/`: read the Markdown it is built from, where a `kotlin`
> example or a part between `<!--compose-->` comments is for the other library.
> `https://docs.kontour.io/ui/llms.txt` lists every page, and
> `https://docs.kontour.io/ui/md/<path>.md` returns one.
> Before writing a page of the app, find the component for it in the index and read
> its page, and read `md/patterns.md` once: prefer the library's component to a
> hand-built one, and its tokens (`var(--k-spacing-md)`, `var(--k-colour-surface)`,
> `textStyle="titleSmall"`) to literal values.
> Layout rules that are easy to get wrong, each explained in
> `md/patterns.md#space-what-a-component-gives-and-what-you-add`:
> a group of rows is a `ListGroup`, or a `ListSection` with a title, round an
> `{#each}` with a key, which spaces the rows and works out their corners, never a grid
> with a spacing step between them; the page itself scrolls inside a `Scaffold`, which keeps it clear of
> the bars, and its margin is `var(--k-spacing-md)`; sections on a page are `lg`
> apart, form fields `md`, buttons side by side `xs` and the same width; `Card`,
> `Dialog`, `SheetHeader` and `EmptyState` pad themselves, while a card's children
> and a sheet's body are spaced and inset by you.
> Somewhere to go is an `href`, not an `onclick`.
> When the app moves to a newer `@kontour-labs/ui`, read `…/ui/md/changelog.md`
> for every release in between, and make each **Breaking** change it lists, as
> `…/ui/md/migrating.md` writes it.

<!--/svelte-->
