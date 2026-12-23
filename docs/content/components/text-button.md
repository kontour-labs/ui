# `TextButton`

*Also on this page: `TextIconButton`.*

A button that is only its label, at the size of the text around it.

<!--sample:TextButtonBasics-->
```kotlin
TextButton(onClick = { forgot() }) {
    +"Forgot your password?"
}
```

<!--sample:TextButtonBasics-->
```svelte
<script lang="ts">
	import { TextButton } from '@kontour-labs/ui';
</script>

<TextButton onclick={forgot}>Forgot your password?</TextButton>
```

Use it where you want a word that can be pressed, such as at the end of a sentence.
The nearest [`Button`](button.md) is `ButtonVariant.Ghost`, which still has a fixed
height, horizontal padding, a shape, and a target for a finger that takes up room.
That is right under a form and too much in a line of text. A `TextButton` draws the
label and nothing else. **The target is reserved without being painted**, so it is
[full size](../accessibility.md#touch-targets) to a finger and the height of a line to
the layout.

**It is not underlined**, though an inline link is. WCAG 1.4.1 asks that a link inside
a block of text be told apart by more than its colour, because there is text either
side of it to be confused with. A label standing alone has no such neighbours, and an
underline there looks like a mistake.

**A press draws the accent's ground behind the word**, in the theme's `small` shape,
with the label in the ink made for that ground. A theme with square shapes gives a
square ground. A hover draws the ground alone, and only for a pointer that can hover,
as a [`Button`](button.md)'s does. The ground is drawn and not laid out, so the button
is the same size pressed as at rest and the words beside it do not move. A tap too
quick to see is held long enough to be seen, as on every other control.

It does not shrink, because a word that shrinks looks like the text jumping. A ghost
`Button` with a label does not shrink either. The ground is there because a second
colour on the glyphs alone is not enough to notice at a caption's size.

<!--svelte-->
In Svelte, with an `href` it is a link, a real `<a>`, which opens in a new tab and
works before the page's JavaScript has loaded.
<!--/svelte-->

---

## `TextIconButton` — a glyph the size of the text beside it

<!--sample:TextIconButtonBasics-->
```kotlin
Row(verticalAlignment = Alignment.CenterVertically) {
    Text("Perth Underground", style = Theme.typography.titleSmall)
    TextIconButton(
        icon = Tabler.Outline.InfoCircle,
        contentDescription = "About this stop",
        onClick = { explain() },
    )
}
```

<!--sample:TextIconButtonBasics-->
```svelte
<script lang="ts">
	import { Text, TextIconButton } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
</script>

<div style="display: flex; align-items: center">
	<Text textStyle="titleSmall">Perth Underground</Text>
	<TextIconButton icon={IconInfoCircle} aria-label="About this stop" onclick={explain} />
</div>
```

[`IconButton`](icon-button.md) does the same job at a control's scale, with a
`ButtonSize`, a shape, a variant, and a 40dp box it paints. That box is taller than a
line of text, so a heading with one in it grows and the baselines stop lining up. A
`TextIconButton` takes its size from the text style around it, so it matches the text
beside it. At 200% font scale it grows with that text, where a fixed icon size would
not.

It still needs an accessible name, because no text beside it says what the button
does.

A press draws the same ground as on a `TextButton`. The glyph also shrinks a little,
as it does in a ghost [`IconButton`](icon-button.md): a shape can shrink without
looking like text jumping.

---

## A link *inside* a sentence

Don't place a `TextButton` in a paragraph as a link. A button cannot wrap with the
words either side of it or be read out in the order it is written, and a screen reader
lists it with the buttons and not as a link in the text.

<!--compose-->
Use a real `LinkAnnotation`, which you build with [`richText`](text.md#rich-text).
<!--/compose-->

<!--svelte-->
In Svelte use HTML's own `<a href>`, which a [`Text`](text.md#rich-text) draws as the
theme has it.
<!--/svelte-->

<!--sample:InlineLink-->
```kotlin
Text(
    richText {
        +"Services are suspended between Perth and Midland. "
        link("See replacement buses") { replacements() }
    }
)
```

<!--sample:InlineLink-->
```svelte
<script lang="ts">
	import { Text } from '@kontour-labs/ui';
</script>

<Text>
	Services are suspended between Perth and Midland.
	<a href="/replacement-buses">See replacement buses</a>
</Text>
```

The text wraps around it, a screen reader lists it with the page's other links,
and the platform's own link focus and hit-testing apply.

**A press and a hover ground just the link, line by line.** [`Text`](text.md) draws
the ground a `TextButton` has, in the same shape, behind each line the link is on. A
link that wraps is grounded on both of its lines and nothing else in the paragraph is
touched: no word moves and no line is laid out again.

<!--compose-->
A tap is held long enough to be seen. A finger that lands on a link to scroll the page
does not light it up on the way past, which is how a `clickable` treats a touch too.
<!--/compose-->

<!--compose-->
**Why this exists, when there is `buildAnnotatedString`.** `LinkAnnotation.Clickable`
compares by tag, styles and `linkInteractionListener`, and it compares the listener by
identity. A lambda written at the call site is a new object on every composition, so
the `AnnotatedString` never equals its previous self and `BasicText` runs full text
layout every time. Text shaping is the most expensive thing the renderer does, and the
cost showed on this documentation site, with its 320 link-bearing spans. `richText`
remembers one listener per call site, shared by every link in the string. It finds the
right handler by the link's tag, so the string stays equal to the one before it. The
handlers are still replaced on every composition, so they can close over whatever they
like.

`LinkDefaults.styles()` is accent-coloured and underlined, with the accent's own
container tint behind the words when the link has focus. For a link on a coloured
ground, pass your own through `RichTextDefaults.styles(links = …)`. `Text` draws its
hover and press ground for any link whose styles have a `pressedStyle`, as the
default's do. A `TextLinkStyles(style = …)` of your own without one is drawn just as
it asks. `link(text, url)` opens an address with the platform's own handler and needs
no lambda.
<!--/compose-->

<!--svelte-->
In Svelte the link is accent-coloured and underlined by a rule with no specificity, so
any rule of your own wins, for a link on a coloured ground say. For a link that does
something here and goes nowhere, use a `TextButton` on a line of its own: an `<a>`
without an `href` can't be reached by the keyboard.
<!--/svelte-->

---

## Accessibility

Both are buttons to a screen reader, and both reserve a finger's full target without
painting it, so a caption-sized button is still easy to press. The reserved room
overlaps its neighbours and doesn't push them apart, so one can sit inside a line of
text.

A link in a sentence has link semantics, not button semantics. Prefer it in prose for
that reason: a screen reader's link rotor is how a reader finds where a paragraph can
take them, and buttons are not in it.

<!--compose-->
`contentDescription` is read in place of the label, for a label that doesn't say
enough on its own.
<!--/compose-->

<!--svelte-->
In Svelte an `aria-label` is read in place of the label, for a label that doesn't say
enough on its own. Start it with the words that are seen.
<!--/svelte-->

When its label is the only thing naming a `TextButton`, make the label say where it
goes: "See replacement buses", not "See more". A screen often has several of these, so
they are often read out of context.

At high contrast it gains no edge, unlike a ghost [`Button`](button.md): the label is
the whole control, in the enhanced scheme's colours. **A press inverts**: it draws the
accent's solid behind the label and its `onSolid` on it, where the standard tiers use
the container and its ink. At this tier the container is a tint about 1.25:1 off
white, and its two inks are both a deep violet, so a pressed button would look much
like one at rest. The solid and its `onSolid` are a pair the tier holds to its own
contrast. A hover stays the tint. The focus ring is thicker.

<!--compose-->
A link pressed in a paragraph inverts the same way.
<!--/compose-->

Under reduced motion a `TextIconButton` keeps its ground and does not shrink. A
`TextButton` and a link never shrink, so nothing changes for them.
