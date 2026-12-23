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

`ButtonVariant.Ghost` is the nearest thing a [`Button`](button.md) has, and it is
still a button: a fixed height, horizontal padding, a shape, and a target for a
finger that takes up room. That is right under a form and wrong at the end of a
sentence, where what is wanted is a word you can press. This draws the label and
nothing else — **the target is reserved without being painted**, so it is
[full size](../accessibility.md#touch-targets) to a finger and the height of a line
to the layout.

**It is not underlined, and that is a difference from an inline link rather than
an inconsistency with it.** WCAG 1.4.1 asks that a link *inside a block of text*
be told apart by more than its colour, because there is text either side of it to
be confused with. A standalone label has no neighbours, and an underline there
reads as a mistake — which is why every platform's own "Forgot password?" is a
coloured word without one.

**A press is the accent's ground behind the word**, in the theme's `small`
shape, with the label in the ink made for that ground. A hover is the ground
alone, and only for a pointer that can hover, as a [`Button`](button.md)'s is.
All of it is drawn rather than laid out: the button is the same size pressed as
at rest, and the words beside it do not move. A tap too quick to see is held
long enough to be seen, by the same floor every other control's press has, so a
thumb gets the answer a mouse does. A square theme grounds it in a square.

It does not shrink. A word that shrinks reads as the text jumping, which is why
a ghost `Button` with a label does not shrink either, and a second colour on the
glyphs alone is not enough to notice at a caption's size.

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

[`IconButton`](icon-button.md) is the same idea at a control's scale — a
`ButtonSize`, a shape, a variant, and a 40dp box it paints. Next to a line of
text that box is taller than the line, so a heading with one in it grows and the
baselines stop lining up. This takes its size from the text style around it, so it
matches whatever it is standing beside, **including at 200% font scale** where a
fixed icon size would be the one thing on the line that did not grow.

It still needs an accessible name: an icon with no text beside it is the only
thing saying what the button does.

A press grounds it as it does a `TextButton`, and it also shrinks a little, as a
ghost [`IconButton`](icon-button.md) does: a glyph is a shape rather than a line
of type, and shrinking one reads as it should.

---

## A link *inside* a sentence

A button cannot wrap with the words either side of it, cannot be read out in the
order it is written, and is announced as a button in a list of buttons rather
than as a link in the flow of the text. So a link in a paragraph is not a
`TextButton` placed next to one.

<!--compose-->
It is a real `LinkAnnotation`, and [`richText`](text.md#rich-text) is how you
build one.
<!--/compose-->

<!--svelte-->
In Svelte it is HTML's own `<a href>`, which a [`Text`](text.md#rich-text) draws
as the theme has it.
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

**A press and a hover ground just the link, line by line.** [`Text`](text.md)
draws the same ground a `TextButton` has behind each line the link is on, in the
same shape, so a link that wraps is grounded on both of its lines and nothing
else in the paragraph is touched: no word moves and no line is laid out again.

<!--compose-->
A tap is held long enough to be seen, and a finger that lands on a link to scroll
the page does not light it up on the way past, which is how a `clickable` reads
a touch too.
<!--/compose-->

<!--compose-->
**Why this exists rather than `buildAnnotatedString` at the call site.**
`LinkAnnotation.Clickable` compares by tag, styles **and**
`linkInteractionListener` — and the listener *by identity*. A lambda written at
the call site is a new object on every composition, so the `AnnotatedString` is
never equal to its previous self and `BasicText` re-runs full text layout every
time. Text shaping is the most expensive thing the renderer does; this
documentation site found it the hard way across 320 link-bearing spans. So the
listener here is one remembered object per call site, shared by every link in the
string, which finds the right handler by the tag it was given rather than by
capturing it — and the handlers are still replaced on every composition, so they
close over whatever they like. The string comes out value-equal to the one before
it, and no caller has to know any of this.

`LinkDefaults.styles()` is accent-coloured and underlined, with the accent's own
container tint behind the words when the link has focus. Pass your own, through
`RichTextDefaults.styles(links = …)`, for a link that has to sit on a coloured
ground. `Text` draws its hover and press ground for any link whose styles have a
`pressedStyle`, as the default's do; a `TextLinkStyles(style = …)` of your own
without one is drawn just as it asks. `link(text, url)` opens an address with
the platform's own handler and needs no lambda at all.
<!--/compose-->

<!--svelte-->
In Svelte the link is accent-coloured and underlined by a rule with no specificity,
so for a link that has to sit on a coloured ground, any rule of your own for it
wins. For a link that does something here and goes nowhere, use a `TextButton` on a
line of its own: an `<a>` without an `href` can't be reached by the keyboard.
<!--/svelte-->

---

## Accessibility

Both are buttons to a screen reader, and both reserve a finger's full target
without painting it, so a caption-sized affordance is still reachable by a thumb.
The reserved slack overlaps its neighbours rather than pushing them apart, which is
what lets one sit inside a line of text at all.

A link in a sentence has link semantics rather than button semantics. That is the
whole reason to prefer it in prose: a screen reader's link rotor is how a reader
finds where a paragraph can take them, and a button is not in it.

<!--compose-->
`contentDescription` is read in place of the label where the label cannot say
enough on its own.
<!--/compose-->

<!--svelte-->
In Svelte an `aria-label` is read in place of the label where the label cannot say
enough on its own. Start it with the words that are seen.
<!--/svelte-->

A `TextButton` whose label is the only thing naming it needs
that label to say where it goes — "See replacement buses", not "See more". This is the control
most likely to be read out of context, because it is the one most likely to be
one of several on a screen.

At high contrast it gains no edge, unlike a ghost [`Button`](button.md): the
label is the whole control, in the enhanced scheme's colours. **A press
inverts**: the accent's solid behind the label and its `onSolid` on it, where the
standard tiers have the container and its ink. The container is a tint about
1.25:1 off that tier's white, and its two inks are both a deep violet, so a
pressed button looked much like one at rest; the solid and its `onSolid` are a
pair the tier holds to its own contrast. A hover stays the tint. The focus ring is
thicker.

<!--compose-->
A link pressed in a paragraph inverts the same way.
<!--/compose-->

Under reduced motion a `TextIconButton` keeps its ground and does not shrink. A
`TextButton` and a link never shrink, so reduced motion changes nothing for
them.
