# Agents

How an agent reads this documentation: Claude Code, or anything else that
fetches a URL and reads what comes back.

## Not the site

The site is one Compose canvas. Fetch `https://docs.kontour.io/ui/` and what
comes back is an HTML shell and a script tag, with none of the text in it, so
there is nothing to read. Every page is also published as the Markdown it was
built from, and that is the version to read:

| | What it is |
|---|---|
| `https://docs.kontour.io/ui/llms.txt` | The index: every page, one line each, with its first sentence. Start here |
| `https://docs.kontour.io/ui/md/<path>.md` | One page, samples included, e.g. `md/components/button.md` or `md/tokens.md` |
| `https://docs.kontour.io/ui/llms-full.txt` | Every page in one file, about 700 KB, for searching rather than reading |
| `https://docs.kontour.io/ui/api/` | The API reference, generated from the KDoc. Already HTML text |

The path in a Markdown URL is the path in the site's own address, so
`#/components/nav-bar` on the site is `md/components/nav-bar.md` here. Links
between pages are relative and resolve the same way.

## No sign-in

The site and the Markdown are public: any fetch tool reads them, Claude Code's
`WebFetch` included, with no token and no headers. An environment with
restricted network access has to allow `docs.kontour.io`.

The source is public too, at `https://github.com/kontour-labs/ui`: the KDoc on
every declaration is the most detailed account of what it does, and an agent
that has the library's sources jar in its Gradle cache can read the same there.

An agent working in this repository needs none of this: `ui-docs/content` is
the same Markdown, and reading it there is faster.

## Upgrading

`md/changelog.md` lists what each release changed, newest first, and
`md/migrating.md` has what an upgrade has to change, as code before and after.
Moving an app from one version to another is:

1. Read every entry after the version the app is on, up to and including the
   one it is moving to.
2. Make each **Breaking** change it lists, as its section in `md/migrating.md`
   writes it.
3. Check each **Changed** line against the screens that use it.

The compiler finds the rest.

## A `CLAUDE.md` for an app built on the library

Paste this into the app's `CLAUDE.md`:

> **Kontour UI.** This app's components come from `io.kontour:ui`. Its
> documentation is at `https://docs.kontour.io/ui/`, and the site itself cannot
> be read by an agent: read the Markdown instead.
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
