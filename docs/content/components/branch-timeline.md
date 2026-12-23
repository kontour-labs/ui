# `BranchTimeline`

*Also on this page: `branchTimeline`, `BranchTimelineScope`, `BranchProgress`, `BranchTimelineColours`.*

<!--sample:BranchTimelineBasics-->
```kotlin
// Only which commit comes from which: the lanes are laid out from that. The
// merge's second parent opens a lane of its own, which closes back into the
// commit it forked from.
BranchTimeline(
    items = commits,
    key = { it.sha },
    parents = { it.parents },
) { commit ->
    // Each commit is a row declared like a TimelineList stop.
    item(onClick = { openCommit(commit) }) {
        +commit.message
        supporting { +"${commit.author} · ${commit.sha}" }
    }
}
```

<!--sample:BranchTimelineBasics-->
```svelte
<script lang="ts">
	import { BranchTimeline, TimelineRow } from '@kontour-labs/ui';
</script>

<!--
	Only which commit comes from which: the lanes are laid out from that. The
	merge's second parent opens a lane of its own, which closes back into the
	commit it forked from.
-->
<BranchTimeline items={commits} key={(commit) => commit.sha} parents={(commit) => commit.parents}>
	{#snippet children(commit)}
		<!-- Each commit is a row, as a TimelineList's stop is. -->
		<TimelineRow label={commit.message} supporting="{commit.author} · {commit.sha}" onclick={() => openCommit(commit)} />
	{/snippet}
</BranchTimeline>
```

`BranchTimeline` draws a history that branches and merges, the way `git log --graph`
does. Each commit is a list row, and the lanes run beside the rows for the branches.
Use it for a repository's commits, a document's versions, or a plan's revisions.

**You say only which items come from which, and the lanes are laid out for you.**
`key` names each item, and `parents` names the items it comes from, first parent
first:

- **A commit continues the lane of its first parent.** A straight history is one
  lane, top to bottom.
- **Each further parent is a merge.** The branch it brings in gets a lane of its own
  to the right, in the palette's next colour. That lane runs down until the branch
  closes into the commit it forked from.
- **Tips that share a parent run side by side** and meet at it.
- **A lane that closes is free again.** The next branch to open takes the leftmost
  free lane, so the graph stays as narrow as the history allows.

A lane closing into a commit bends toward it across the row above and arrives at it
straight down, so the curve has a whole row's height.

## Each commit is a timeline stop

<!--compose-->
The builder declares each commit's row with `item`, the same `item` a `TimelineList`
stop takes, so a commit gets everything a timeline's stop does.
<!--/compose-->

<!--svelte-->
In Svelte each commit's row is a `TimelineRow`, the same as a `TimelineList`'s stop,
so a commit gets everything a timeline's stop does.
<!--/svelte-->

- **A press, `selected` and `role`**: the row is a `ListItem`, and presses, selects
  and reads like one.
- **`nodeColour`**: the node's colour.
- **`filled`**: whether the node is a dot or a ring.
- **`loading`**: a spinner in the node's place while the commit is being built or
  checked.
- **`icon`, `iconColour`**: a small icon inside the node, for a release or a merge,
  and the icon's colour, where it says something of its own. A node with an icon is
  20dp across, which fills a default lane. Give the timeline a wider `laneWidth` if
  commits off the first lane have them.
- **`connector`, `connectorColour`, `connectorWidth`**: how the commit's lines down
  to its parents are drawn, in every row they pass. Use a dashed line for a branch
  that only exists locally, a dotted one for work nobody has committed to, or one
  colour for all of a release branch's commits.

**A node group stands for several commits in one row**, "12 more commits". Its node
is a few nodes bunched down the lane, as a `TimelineList`'s is. The commit's
`parents` still say where its lines go.

**A merge is a ring unless it says otherwise.** Left out, `filled` is false for a
commit with more than one parent, so a merge looks different from a commit of work.
Set it for a solid one.

The nodes are the size and weight of a `Timeline`'s, and one lane is laid out
exactly like a `TimelineList`: the text starts the same distance past the last lane
as a list's does past its rail.

Two commits can share a line. When a merge brings in a branch another lane is
already waiting on, both run down that lane to the parent. The bend across is the
merge's own. Below it, the shared stretch takes the style of the commit that opened
the lane.

## The order it needs

**Newest first, and every commit above its parents.** This is the order `git log`
prints. A parent missing from the list keeps its lane running to the bottom. That is
right for a history cut off at a page boundary, and wrong for a list that is out of
order.

## Colour

Lanes take the colours of `colours.lanes` in turn as they open: `primary` first,
then the status colours. A commit's
`connectorColour` gives its own lines a colour of their own. To keep a release
branch green however many branches opened before it, give every commit on it the
same one.

## Progress

`progress` is a `BranchProgress`, which marks how far a history has got: `reached` is
the commit a deploy has reached, the last one reviewed. The commit reached pulses, and
everything it descends from keeps its colours. The commits it has not reached, and
their lines, are muted. An explicit `nodeColour` or `connectorColour` keeps its
colour whatever the progress.

For a deploy that is on its way, name `towards`, one of the reached commit's
children. The line from one to the other turns faint while a band sweeps up it. The
band shows on a line with its own colour too, since the line under it is faint.
With `progressMotion`, `TimelineMotion.Arrow` sends an arrow up that line instead of a
band, and `TimelineMotion.Arrows` a run of them.

Under reduced motion the pulse stands still and there is no band, and arrows stand
where they are.

<!--compose-->
## In a `LazyColumn`

`branchTimeline(items, key, parents)` draws the same history inside a `LazyColumn`,
keyed by `key`. The lanes are laid out for the whole list up front, because a row
cannot know which lanes pass it without every commit above it. The rows themselves
stay lazy, and they move into place as the history changes, as a `timelineList`'s
do.

**Leave the column's `verticalArrangement` alone.** The lanes are unbroken because
the rows touch.
<!--/compose-->

The graph is only as wide as the most lanes any one row uses, and every row leaves
that much room, so the rows' text lines up. There is no limit on lanes, but a
history that needs many at once gets too wide to read on a phone.

---

## Accessibility

<!--compose-->
Every commit is a `ListItem`: one merged node carrying its row's words. With
`onClick` it is a button. With `selected` true it is tinted, and it announces as
selected when it is also a button.
<!--/compose-->

<!--svelte-->
In Svelte the commits are an `<ol>`, and in each is a `ListItem`. With an `onclick` it
is a button and with an `href` a link. With `selected` it is tinted, and it announces
as selected when it can be pressed.
<!--/svelte-->

**The graph is drawn, not announced.** A screen reader hears nothing of the lanes,
the colours, the rings for merges, the muting or the pulse. Put what they show in
the words: "Merge feature/maps into main", "Branched from Fix stop search", "Release
2.1". Put a branch's name in its commits' text, so that colour is never the only
thing that says which branch a commit is on. A commit that is `loading` or reached
should say so: "Building", "Deployed".

At high contrast, with `progress`, the commits not yet reached are hollow and the
halo round the reached one is a solid ring, not a wash. Lines and rings are thicker
at this tier, and a selected row keeps an edge in the accent round its tint. The
rows take no other edge, having no ground of their own.

Under reduced motion the reached commit's halo holds still and no band sweeps the
line up to `towards`. A still stub the band's length marks its start, so it reads as
the line being travelled. A `loading` commit's spinner keeps turning, with its
breathing stilled.
