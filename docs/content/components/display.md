# Display and content

Things that show rather than take input.

| | For | Instead of |
|---|---|---|
| [`Card`](card.md) | A bounded block of related content | A `Surface`, when there is no grouping to express |
| [`Tag`](tag.md) | A status label, or a colour out of a feed | A `Chip`, which is interactive |
| [`TagGroup`](tag-group.md) | Tags that belong together, joined into one or standing as a group | A row of `Tag`s, when they only happen to sit together |
| [`Badge`](badge.md) | A count or a dot over something | — |
| [`Avatar`](avatar.md) | A person or a place | — |
| [`LinearProgress`](progress.md) | A known fraction | `Spinner`, when you do not know it |
| [`CircularProgress`](progress.md) | A known fraction, in a small space | — |
| [`StepProgress`](progress.md) | A known number of steps | `LinearProgress`, for a continuous fraction |
| [`Spinner`](spinner.md) | Work is happening, duration unknown | `LinearProgress`, when you know the fraction |
| [`Skeleton`](skeleton.md) | The shape of content that is loading | `Spinner`, when the shape is knowable |
| [`Redacted` / `Modifier.redacted`](redaction.md) | A real layout, drawn as a placeholder of itself | `Skeleton`, when there is no layout to redact yet |
| [`EmptyState`](empty-state.md) | Nothing here, and that is fine | `ErrorState`, when a request failed |
| [`ErrorState`](empty-state.md) | Something went wrong | `EmptyState`, when there is nothing to show |
| [`LoadingState`](empty-state.md#loading-and-the-move-between-them) | A region with nothing to show yet | `Skeleton`, when the shape is known |
| [`StateSwitcher`](empty-state.md#loading-and-the-move-between-them) | Loading, empty, failed and the content in one place, moving between them | An `if` or a `when`, which swaps them in a frame |
| [`DropZone`](drop-zone.md) | A place to put things down: a bin, an upload area | A plain [drop target](../drag-and-drop.md), when the target is something else already |
| [`Banner`](banner.md) | A message about the screen you are on | `Toast`, for something you just did |
| [`Callout`](callout.md) | The markdown blockquote treatment | `Banner`, for anything dismissible |
| [`Timeline`](timeline.md) | A vertical sequence, such as an itinerary | A plain list, when there is no progression |
| [`TimelineList`](timeline-list.md) | A trip's stops as list rows on the rail, each one tappable | `Timeline`, when the steps are not things to open |
| [`BranchTimeline`](branch-timeline.md) | A history that forks and merges, like `git log --graph` | `TimelineList`, when nothing branches |
| [`Accordion`](accordion.md) | Disclosure, with hoisted state | — |
| [`Stat`](stat.md) | One figure, shown large | `KeyValueList`, when none of them is the headline |
| [`KeyValueList`](key-value-list.md) | Label-and-value facts about one thing | `SelectionRow`, only if the rows are tappable |
| [`Carousel`](carousel.md) | Pages one at a time, that snap | A scrolling row, when they are not pages |
| [`PageIndicator`](page-indicator.md) | Which page of how many | — |
| [`ThumbnailStrip`](thumbnail-strip.md) | A carousel's pages as a filmstrip, dragged to scrub through them | `PageIndicator`, for a few pages that need no picture |
| [`AnimatedCounter`](animated-counter.md) | A number that changes while you watch | A `Text`, when it changes off-screen |
| [`Modifier.marquee`](modifier-marquee.md) | A label that is occasionally too long | Truncation, when the tail does not matter |
| [`Kbd`](kbd.md) | A keyboard shortcut, rendered as a key | — |
| [`Gauge`](gauge.md) | A reading on a dial | `CircularProgress`, for a fraction of work done |
| [`Meter`](meter.md) | A reading on a straight scale | `LinearProgress`, for a fraction of work done |
| [`ChatBubble`](chat-bubble.md) | One message in a conversation | A `Card`, for anything that is not a message |
| [`RelativeTimeText`](relative-time-text.md) | A self-updating "in 4 min" | — |
