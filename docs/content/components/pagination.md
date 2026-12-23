# `Pagination`

Numbered pages, with an ellipsis for the numbers left out. The row collapses only
when that saves room. A short range is listed in full, because "1 2 … 5" is exactly
as wide as "1 2 3 4 5" and shows two fewer pages. A gap that would stand for a
single page is replaced by that page.

<!--sample:PaginationBasics-->
```kotlin
var page by remember { mutableStateOf(0) }

// `window` is how many numbers sit either side of the current one. A gap
// stands for the rest.
Pagination(value = page, pageCount = 40, onValueChange = { page = it })
```

<!--sample:PaginationBasics-->
```svelte
<script lang="ts">
	import { Pagination } from '@kontour-labs/ui';

	let page = $state(0);
</script>

<!-- `window` is how many numbers sit either side of the current one. A gap
     stands for the rest. -->
<Pagination aria-label="Pages of results" bind:value={page} pageCount={40} />
```

<!--compose-->
`paginationSlots()` is the pure, tested function that works out which numbers to
show.
<!--/compose-->

**`window` is a maximum.** `« 1 … 19 20 21 … 40 »` needs about 410dp once every
button reserves Android's 48dp touch target, and a 360dp phone offers roughly 310.
So the window narrows to what there is room for, down to first, current and last,
which always fit. Where there is room you get the `window` you ask for.

<!--svelte-->
In Svelte, give it an `href` wherever the page is in the address, which is nearly
always right: a reader can then send the address to somebody, and go back. Every
number is a link, and `value` is whatever the open page says it is.

```svelte
<Pagination aria-label="Pages of results" value={data.page} pageCount={40} href={(page) => `?page=${page + 1}`} />
```
<!--/svelte-->

**Use [`LoadMore`](load-more.md) instead** in an app. Numbered pages are a web
pattern, and a phone list pages by scrolling.

---

## Jumping to a page you cannot see

```kotlin
Pagination(value = page, pageCount = 40, onValueChange = { page = it }, allowJump = true)
```

```svelte
<Pagination aria-label="Pages of results" bind:value={page} pageCount={40} allowJump />
```

`allowJump` makes the ellipsis a control: tapping it opens a box to type a page
number into. The ellipsis stands for the pages you cannot reach by tapping, which
are the ones you would type a number for.

It is off by default, because it changes what the ellipsis is. With it on, the gap
gets a press, a focus ring and a name a screen reader reads out. With it off, the
ellipsis is punctuation and is not announced. A forty-page result set wants it on. A
five-page one has no ellipsis to tap.

**Turning it on does not move the row.** Either way a gap is 24dp wide, the pointer
minimum WCAG asks of a target, and as tall as a page button. Reserving a whole touch
target, 44dp on iOS and the web and 48 on Android, would spread the row out and
leave a phone room for fewer pages. A finger that lands just beside the ellipsis
still reaches it, since touch hit-testing extends a small target wherever no other
control is hit.

The number is typed **one-based**: "3" is the third page, as the row shows and each
button announces. A number out of range is clamped, not rejected, since someone
typing 99 into a forty-page set means the end. A long row has an ellipsis at each
end, and they are separate controls: opening one closes the other.

---

## Accessibility

Each page number has its own name. The previous and next buttons are icons, so their
names come from `previousLabel` and `nextLabel`.

Fewer numbers are shown near either end than in the middle. The number of nodes
therefore changes as the user pages, and a screen reader's position
in the row is not stable. Give the surrounding page a heading or a live region that
says which page is now shown.

For a feed with no known end, use [`LoadMore`](load-more.md): pagination implies a
countable set.

At high contrast the current page keeps an accent edge round its tint. The previous
and next arrows gain the edge every ghost button takes at this tier, as the other
page numbers do.

Under reduced motion the page numbers and arrows do not shrink when pressed, and the
jump box fades in place without scaling up. The current page's tint moves to the new
page at once at every setting. It does not travel.
