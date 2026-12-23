# `Stat`

<!--sample:StatBasics-->
```kotlin
Stat {
    value("4 min")
    +"Next departure"
    supporting("Platform 2")
    trend(StatTrend.Positive, "2 min earlier than usual")
}
```

<!--sample:StatBasics-->
```svelte
<script lang="ts">
	import { Stat } from '@kontour-labs/ui';
</script>

<Stat
	value="4 min"
	label="Next departure"
	supporting="Platform 2"
	trend="2 min earlier than usual"
	trendDirection="positive"
/>
```

The label goes under the value. A dashboard is scanned by its numbers: the reader
finds the big figure first and then asks what it is.

**Spoken, the order is reversed.** The block merges into one announcement with the
label first: "Next departure. 4 min. Platform 2". Heard first, "4 min" would be a
number with no subject. Pass an `announcement` for a figure a screen reader would
mangle: "1.2k" is said as "one point two kay".

`StatTrend` is `Positive`, `Negative` or `Neutral`: **sentiment, not direction**. A
departure two minutes earlier is good news and points down. A fare two dollars
higher is bad news and points up. The component cannot tell which, so you say.

**Use a `KeyValueList` instead** when there are several figures and none is the
headline.

---

## Accessibility

<!--compose-->
The whole block merges into one `contentDescription`, in the order a person would
say it: label, value, change. As three separate nodes they would be facts to
reassemble, and the change, "+12%", means nothing on its own.
<!--/compose-->

<!--svelte-->
In Svelte the whole block is read as one sentence, in the order a person would say
it: label, value, supporting line, change. Read apart they would be facts to
reassemble, and the change, "+12%", means nothing on its own. This works for strings
only. A part that is a snippet is read where it is.
<!--/svelte-->

Where the value's written form does not read aloud, give the spoken form: "8m"
announced as "8 minutes".

A stat is not a control. If it opens something, it needs a role, so put it in a
clickable [`Card`](card.md).

At high contrast a positive or negative trend gets a tick or an alert before it,
so good news and bad are not told apart by green and red alone. The mark is
decorative: the trend's own words already say it.

Nothing in a stat moves, so reduced motion changes nothing.
