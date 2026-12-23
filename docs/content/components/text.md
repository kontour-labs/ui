# `Text`

*Also on this page: `ProvideTextStyle`, `richText`, `markdownText`.*

Draws text. It takes its style and its colour from the theme, so a paragraph inside a
`Card` on a dark scheme needs neither set.

<!--sample:TextBasics-->
```kotlin
Text("Perth Underground", style = Theme.typography.titleMedium)

Text(
    "Platform 2 · Joondalup line",
    style = Theme.typography.bodySmall,
    colour = Theme.colours.contentMuted,
)

// The `AnnotatedString` overload is why there are two: a route number in
// the accent's text colour inside a sentence, without a second component
// and without breaking the line box.
Text(
    richText {
        +"The "
        tone(Tone.Accent, "950")
        +" leaves in 4 minutes."
    },
)
```

<!--sample:TextBasics-->
```svelte
<script lang="ts">
	import { Span, Text } from '@kontour-labs/ui';
</script>

<Text textStyle="titleMedium">Perth Underground</Text>

<Text textStyle="bodySmall" colour="contentMuted">Platform 2 · Joondalup line</Text>

<!-- A route number in the accent's text colour, inside a sentence. -->
<Text>The <Span tone="accent">950</Span> leaves in 4 minutes.</Text>
```

<!--compose-->
There are two overloads, `String` and `AnnotatedString`. The second carries spans,
such as a route number in the accent colour inside a sentence, without a second
component or a second style.
<!--/compose-->

<!--svelte-->
In Svelte the words go between the tags, with elements among them. It is a `<span>`
unless `as` says otherwise: a heading is `as="h2"` and a paragraph `as="p"`, and
`textStyle` is how it looks, so the two can be chosen separately.
<!--/svelte-->

The colour is the content colour round it, which [`Surface`](surface.md) sets. That is
why a component can be dropped on a dark card and stay legible without telling every
child where it is.

## `autoSize` — a line that shrinks to fit

**For text whose room is fixed and whose words are not**: a figure in a box of its own
size, a small window's title, a stop's name on a narrow card. It tries sizes from its
largest down, a step at a time, until the text fits in `maxLines` and its bounds. It
stops at its smallest, and there `overflow` takes over.

<!--compose-->
It is Compose's `TextAutoSize`, and `StepBased` is the one that does that.
<!--/compose-->

```kotlin
Text(
    stopName,
    style = Theme.typography.titleSmall,
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    autoSize = TextAutoSize.StepBased(
        minFontSize = 11.sp,
        maxFontSize = Theme.typography.titleSmall.fontSize,
        stepSize = 0.5.sp,
    ),
)
```

<!--sample:TextAutoSize-->
```svelte
<script lang="ts">
	import { Text } from '@kontour-labs/ui';
</script>

<Text textStyle="titleSmall" maxLines={2} overflow="ellipsis" autoSize={{ min: 11, max: 14, step: 0.5 }}>
	{stopName}
</Text>
```

<!--svelte-->
In Svelte the sizes are in pixels at the browser's normal text size, and grow with
the reader's own. It takes JavaScript, so until that has loaded the words are the
size of their style.
<!--/svelte-->

Give it the style's own size as its largest, as above. A line then keeps its role and
its size wherever it fits, and shrinks only where it must. Everything else about the
style stays: the weight, the line height's proportion, the colour from what is round
it, and a redacted line's shape.

Use it sparingly. A reader at a large font scale asked for larger text, and this
shrinks it. Keep the smallest size close to the style, and let the container grow
where it can.

<!--compose-->
It does not work on a string with gradients across its words, which keeps its style's
size. Added for 0.5.13.
<!--/compose-->

---

## Rich text

<!--compose-->
`richText { }` builds the `AnnotatedString`, and its verbs draw from the theme:
<!--/compose-->

<!--svelte-->
In Svelte rich text is HTML: a `Text` draws the elements that mean something as the
theme has them, and `Span` has the rest.
<!--/svelte-->

<!--sample:RichTextBasics-->
```kotlin
// Each verb draws from the theme: the bold the type scale ships, the mono
// face on the sunken ground, a tone's own text colour.
Text(
    richText {
        +"The "; bold("950"); +" is running "; tone(Tone.Warning, "12 minutes late"); +". "
        +"Scan at the "; code("SmartRider"); +" reader as usual. "
        link("Replacement buses") { replacements() }
    },
)

// A string that already carries its emphasis — a translated one, most of
// all, where another language puts the bold word somewhere else.
Text(
    markdownText(
        "Services on the **Midland** line are *suspended* until 6pm. " +
            "[Timetables](https://transperth.wa.gov.au)",
    ),
)
```

<!--sample:RichTextBasics-->
```svelte
<script lang="ts">
	import { MarkdownText, Span, Text } from '@kontour-labs/ui';

	// A string that already carries its emphasis: a translated one, most of all,
	// where another language puts the bold word somewhere else.
	const notice =
		'Services on the **Midland** line are *suspended* until 6pm. ' +
		'[Timetables](https://transperth.wa.gov.au)';
</script>

<!-- HTML's own elements, each drawn as the theme has it. -->
<Text>
	The <strong>950</strong> is running <Span tone="warning">12 minutes late</Span>. Scan at the
	<code>SmartRider</code> reader as usual. <a href="/replacement-buses">Replacement buses</a>
</Text>

<Text><MarkdownText source={notice} /></Text>
```

<!--compose-->
| Verb | Draws |
|---|---|
| `bold`, `italic`, `underline`, `strikethrough` | the theme's bold weight (SemiBold, which the face ships), italic, a line under, a line through |
| `style(typography.x)` | a role from the type scale: its size, weight and spacing |
| `highlight` | a marker behind the words: the warning container's tint, or a colour given |
| `code` | the theme's mono face on `surfaceSunken`, never `FontFamily.Monospace` |
| `tone(Tone.X)` | the text colour a `Tag` of that tone is lettered in |
| `colour(colour)`, `gradient(brush)` | any colour, or a gradient across these words: the two that do not come from the theme |
| `link(text) { … }` | a link that calls you back |
| `link(text, url)` | a link the platform opens; only `http`, `https`, `mailto` and `tel` |
| `markdown(source)` | inline Markdown, into the same string |
| `+icon`, `icon(icon, description)` | an icon in the line, drawn by `Text` |

Each takes a `String` or a block, so `bold { +"950 "; italic("express") }` nests. The
string comes out **equal to itself** between compositions, because the link listener
is remembered and the styles are values. So a recomposition does not lay the text out
again. A string built by hand with a lambda in a `LinkAnnotation` is never equal to
the last one, and its text is shaped again every time.
<!--/compose-->

<!--svelte-->
| In Svelte | Draws |
|---|---|
| `<strong>`, `<em>`, `<u>`, `<s>` | the theme's bold weight, which the face ships, italic, a line under, a line through |
| `<mark>` | a marker behind the words: the warning container's tint |
| `<code>` | the theme's mono face on `surfaceSunken` |
| `<a href="…">` | a link |
| `<Span tone="…">` | the text colour a `Tag` of that tone is lettered in |
| `<Span textStyle="…">` | a role from the type scale: its size, weight and spacing |
| `<Span colour="…">`, `<Span gradient={[…]}>` | any colour, or a gradient across these words |
| `<MarkdownText source="…">` | inline Markdown |
| `<Icon>` | an icon in the line, at the size of the words |

They nest, and a rule of your own for any of the HTML ones wins.
<!--/svelte-->

### Size, marker, colour and gradient

<!--sample:RichTextStyles-->
```kotlin
// A size from the type scale, a marker behind what changed, an underline:
// each from the theme, as the verbs above are.
Text(
    richText {
        +"Next train in "; style(typography.titleLarge, "4 min"); +". "
        +"Tonight it leaves from "; highlight("platform 3"); +". "
        +"Tap on "; underline("and"); +" off."
    },
)

// A colour or a gradient a brand asks for, read before the builder because
// it is not composable. Nothing holds these to a contrast: for a colour that
// means something, `tone` is the one held to 4.5:1.
val brand = Theme.colours.brand
val sky = Theme.colours.info.solid
Text(
    richText { +"Meet "; gradient(listOf(brand, sky), "Kontour"); +", in "; colour(sky, "sky"); +"." },
    style = Theme.typography.headlineSmall,
)
```

<!--sample:RichTextStyles-->
```svelte
<script lang="ts">
	import { Span, Text } from '@kontour-labs/ui';
</script>

<Text>
	Next train in <Span textStyle="titleLarge">4 min</Span>. Tonight it leaves from
	<mark>platform 3</mark>. Tap on <u>and</u> off.
</Text>

<!-- Nothing holds these two to a contrast. For a colour that means something, use tone. -->
<Text textStyle="headlineSmall">
	Meet <Span gradient={['brand', 'info.solid']}>Kontour</Span>, in <Span colour="info.solid">sky</Span>.
</Text>
```

<!--compose-->
`style` takes a role from `typography`, which the scope holds because the builder is
not composable and cannot read `Theme` itself.
<!--/compose-->

A role's line height belongs to the paragraph, so a role much larger than the words
around it sits in a line spaced for them. Give a size that big a line of its own.

Every link inside a paragraph is underlined, so readers will press an underlined word
that does nothing. Use an underline where a reader knows it is not a link, such as one
word of an instruction. Use bold or a marker where they might not.

Nothing holds `colour` and `gradient` to any contrast, in either scheme or at high
contrast. Use them for display, such as a brand's name or a chart's key. Use `tone`
for meaning. A gradient starts where its words start and ends where they end.

<!--compose-->
Compose sizes a span's gradient to the whole paragraph, so a gradient word in a
sentence would show only the slice under it. `Text` draws these words itself to avoid
that. A gradient that wraps lies across the box around all of its lines.
<!--/compose-->

### Icons in the line

Put an icon among the words and it wraps with the sentence, which an `Icon` in a row
beside the text cannot do.

<!--compose-->
Put it in the string and `Text` draws it. There is no `inlineContent` map to write:
<!--/compose-->

<!--sample:RichTextIcons-->
```kotlin
// `+icon` for an icon the words beside it already explain: it wraps with
// them, takes their size and colour, and a screen reader skips it.
Text(richText { +Tabler.Outline.Clock; +" Every 15 minutes until 7pm" })

// `icon(…)` for one that says something they do not. Its description is
// read in its place in the sentence. Inside a tone, it takes the tone.
Text(
    richText {
        +"Route 950 "
        tone(Tone.Warning) { icon(Tabler.Outline.AlertTriangle, "disrupted"); +" 12 minutes late" }
    },
)
```

<!--sample:RichTextIcons-->
```svelte
<script lang="ts">
	import { Icon, Span, Text } from '@kontour-labs/ui';
	import { IconAlertTriangle, IconClock } from '@tabler/icons-svelte-runes';
</script>

<!-- The words already explain this one, so a screen reader skips it. -->
<Text><Icon icon={IconClock} /> Every 15 minutes until 7pm</Text>

<!-- This one says something they don't, and is read in its place in the sentence. -->
<Text>
	Route 950
	<Span tone="warning"><Icon icon={IconAlertTriangle} aria-label="disrupted" /> 12 minutes late</Span>
</Text>
```

It is the text's height by default, so it grows with the reader's font scale as the
words do. It is drawn in the colour of the words around it unless `tint` says
otherwise.

<!--compose-->
That height is `size = 1.em`. A caller's own `inlineContent` still works beside it,
for a key cap or a badge.
<!--/compose-->

**Inline Markdown is for strings that already carry their emphasis**, above all
translated ones. Another language puts the bold word somewhere else, and a bold span
built from joined fragments cannot follow it. It reads the inline half of
Markdown: `**bold**`, `*italic*`, `` `code` ``,
`~~struck~~`, `[links](https://…)` and backslash escapes. A `#` or a `-` at the
start of a line is left as written, because headings and lists are layout. A
delimiter that never closes is shown as itself, and `snake_case` keeps its
underscores. Its links go only to `http`, `https`, `mailto` and `tel`.

<!--compose-->
It is `markdownText(source)`, and the parse is remembered against the string.

**Text cannot be selected on its own.** Put text a user may want to copy, such as an
address, a reference number or an article, inside a
[`SelectableText`](selectable-text.md).
<!--/compose-->

<!--svelte-->
In Svelte it is `<MarkdownText source={…} />`, inside a `Text`. It writes elements
and never HTML from the string, so a string from anywhere is safe. `onLinkClick`
hears a link that is followed, in place of the browser going there.
<!--/svelte-->

---

## Accessibility

`Text` is the accessible content of nearly every component, so what matters most is
what it is inside. A component should draw its label with `Text` and put the name on
the control. Drawing a label beside an unnamed control is a bug.

<!--compose-->
Compose has no `labelledBy`, so a label near a field is an unrelated node however
close it is on screen.

Links inside an `AnnotatedString` use `LinkAnnotation`, so the platform gets real link
semantics: focusable, announced as a link, activated by the keyboard. A tap handler
that works out which range was hit gives none of that.
<!--/compose-->

<!--svelte-->
In Svelte a `Text` that looks like a heading is not one until `as` makes it one,
and a screen reader finds its way about a page by its headings.

A link among the words is a real `<a>`: focusable, announced as a link, activated by
the keyboard.
<!--/svelte-->

A press or a hover on a link grounds just that link, line by line, as a
[`TextButton`](text-button.md#a-link-inside-a-sentence) is grounded. Nothing in the
paragraph moves for it.

<!--compose-->
A tap on one is held long enough to be seen. At high contrast a pressed link
inverts, its words in the accent's `onSolid` on the accent's solid.
<!--/compose-->

The theme's type styles scale with the user's text setting, and a literal size does
not. The [accessibility page](../accessibility.md) promises to work at 200%.

<!--compose-->
Never size type in `sp` computed from a `Dp`.
<!--/compose-->

<!--svelte-->
In Svelte, size type of your own in `rem` or `em` and never in `px`.
<!--/svelte-->

At high contrast `Text` takes the enhanced scheme's colours from what is round it and
from the theme, and nothing else about it changes. A colour passed by hand is drawn as
given. Links are underlined at every tier, so a link is never told apart by colour
alone.

`Text` does not move, so reduced motion changes nothing about it. Inside
[`Redacted`](redaction.md) its lines become a shimmering placeholder, and under
reduced motion the shimmer stops and leaves a still block.
