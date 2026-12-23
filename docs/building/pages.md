# Writing a documentation page

The pages in [`docs/content/`](../content/) are one set for both libraries, and
the site shows a reader the half that is theirs. They are also read on GitHub,
where both halves are there one after the other, and by coding agents as plain
Markdown. So a page is ordinary Markdown with a few comments in it.

## What is about one library

| | Who sees it on the site |
|---|---|
| Anything not marked | Everybody |
| A `kotlin` fence | Compose readers |
| A `svelte` fence | Svelte readers |
| From `<!--compose-->` to `<!--/compose-->`, each on a line of its own | Compose readers |
| From `<!--svelte-->` to `<!--/svelte-->` | Svelte readers |

**Most of a page is about both**, and stays unmarked: what the component is for,
when to use another, how it behaves, what the variants mean. Reword a sentence
that names one library's way of saying something, if it can say the same without:
"the theme's `control` shape" rather than `Theme.shapes.control`. Mark a part
only when it can't be true of both. Don't write the same thing twice.

- **A Svelte part says it is one in its first words** ("In Svelte, …"), since on
  GitHub nothing else does.
- **Leave `Primary` and `ButtonVariant.Primary` as they are.** In a part for
  both, the site writes a component's own choices as each library does, from the
  two manifests, so a Svelte reader sees `primary`.
- A heading can be in a part, and then the list of headings has it for that
  library alone. The two never need the same words, and a link to a heading has to
  work for everybody, so link to one that both have.
- A `ts` or `sh` fence that is only for one library goes inside its part.
- A page with a Svelte part, or a component the Svelte library has, is a page
  Svelte readers have. Any other says that it isn't in Svelte yet and shows them
  the Compose one. **Don't add a Svelte part to a page whose component isn't
  ported**, unless it is to say what the web has in its place.

## Examples are compiled

An example is a file, and the page has a copy of it that a check keeps the same:

````markdown
<!--sample:ButtonBasics-->
```kotlin
```

<!--sample:ButtonBasics-->
```svelte
```
````

- The Compose one is `fun ButtonBasics()` in `compose/ui-samples/`, and the Svelte
  one is `ButtonBasics.svelte` in `svelte/packages/ui-samples/src/`, in the folder
  of its area. A `.ts` file is a `ts` fence.
- **The same example in both**, with the same words in it, straight after each
  other. Written as somebody at home in Svelte would, and not translated line by
  line.
- A line ending in `// not shown`, or `<!-- not shown -->` in the markup, stays out
  of the page. It is for what an app has of its own, from `stand-ins.ts`, and never
  to hide something the reader needs.
- What the example is of is imported in sight: `import { Button } from
  '@kontour-labs/ui'`.

```sh
python3 docs/checks/sync-samples.py --write              # copies them into the pages
npm run check -w @kontour-labs/ui-samples                # in svelte/: compiles them
```

## Where a page is

A component's page is in the family whose own page links to it first, in the
order it does. [`tree.json`](../content/tree.json) has the order of the families
and the guides, and gives a page any demo that its names don't: a page has the
catalog's demos of what its title and its "Also on this page" line name.

The tables of parameters and props are written from the source, so a page never
lists them.

## Looking at it

`npm run docs` in `svelte/` runs the site on <http://localhost:5182/ui/>, and a page
is drawn again as it is saved. A build fails for a link to a page or a heading
that isn't there.
