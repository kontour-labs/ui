# `IndexScroller`

*Also on this page: `IndexAlphabet`.*

A rail of letters beside a long list, as in a contacts list. Press a letter, or run a
finger down them, and the list jumps to the section that starts there.

<!--sample:IndexScrollerBasics-->
```kotlin
val formats = Theme.formats
val alphabet = IndexAlphabet.forLocale(Theme.locale)
// Grouped under the reader's alphabet, with where each group starts in
// the list: one header item and its rows.
val indexed = remember(stops, alphabet, formats) { stops.indexedBy(alphabet, formats) { it.name } }
val list = rememberLazyListState()

Box {
    // Room at the end for the letters, so no row runs under them.
    LazyColumn(state = list, contentPadding = PaddingValues(end = IndexScrollerDefaults.Width)) {
        // A section a letter: a header item and its rows, grouped, which
        // is what `indexedBy` counted.
        indexed.groups.forEach { group ->
            listSection(group.items, key = { it.name }, title = { +group.label }) { stop, position ->
                ListItem(position = position) { +stop.name }
            }
        }
    }
    IndexScroller(list, indexed.sections, Modifier.align(Alignment.CenterEnd), alphabet = alphabet)
}
```

**`indexedBy` does the grouping.** It files each item under a label of an
`IndexAlphabet` and puts the groups in the alphabet's order. Its `sections` say where
each group starts in a `LazyColumn` laid out from them, and the rail jumps to those.
It counts a header item at the start of each group, as above. Pass `headers = false`
for a list without them, and `leadingItems` for a search field or a pinned row above
the first group.

**Every label is on the rail**, and the ones with nothing under them are dimmed. A
press on an empty one goes to the next section that has something. If letters came and
went as names were added and deleted, every letter below the change would move.

**On a short window the rail folds.** A dot stands for each run of letters it has no
room for, and the first and last letters always show. The finger still reaches every
letter: running down a dot passes through the letters it stands for, with a tick for
each, and the bubble beside the finger says which one it is on.

**The list jumps and does not scroll.** Nobody needs to watch a hundred rows go past,
and the finger is still moving.

The rail is a touch target wide, for a finger, with the letters drawn against
the end edge in `IndexScrollerDefaults.Width`. Put it over the list with
`Modifier.align(Alignment.CenterEnd)` in a `Box`, and pad the list's end by that
width, as above, so no row's end runs under the letters. Add `fillMaxHeight()`
to the rail to spread the letters over the whole height.

**The rail is the list's scrollbar.** While it is there, a [scrollbar](scrollbar.md)
given the same list draws nothing, so the two don't compete for the same edge. You
don't have to remove it.

The bubble is an overlay, so an app needs an `OverlayHost`, as it does for a tooltip.
The rail itself draws without one until it is touched.

### Alphabets

`IndexAlphabet.forLocale(Theme.locale)` is the default. It is the reader's script,
then Latin, because a list in any language has some Latin names, then `#` for whatever
no letter takes: a digit, an emoji, a Chinese character.

| | Files a word under |
|---|---|
| `Latin` | Its first letter, without its accent or case: `Émile` under E |
| `Cyrillic` | Russian's letters; Ё under Е. Ukrainian gets its own, with Ґ, Є, І and Ї |
| `Greek` | Its first letter, an accented vowel under its own |
| `Hebrew` | Its first letter, a final form under its letter |
| `Arabic` | Its first letter, an alif with hamza under alif |
| `Kana` | The head of its kana row: が and カ under か |
| `Hangul` | Its first consonant, a doubled one under its single: 꽃 under ㄱ |

An alphabet of your own wins over the folding, because an exact match is tried
first:

```kotlin
val swedish = IndexAlphabet.Latin + IndexAlphabet(listOf("Å", "Ä", "Ö"))
```

files `Ödla` under Ö, where the fold alone would put it under O.

There is no alphabet for Chinese here, because Chinese is indexed by something other
than its characters, such as pinyin or stroke count. Index by that, through
`indexedBy`'s `text`, with an alphabet of its labels.

---

## Accessibility

The rail is **one adjustable control** to a screen reader, named "Section index", with
the current section as its value. `#` is said as "Other". Swiping up or down on it, or
the volume keys on Android, moves the list a section at a time. It also has "Next
section" and "Previous section" as actions. The letters are not separate stops,
because twenty-seven of them would be twenty-seven swipes to get past.

It takes keyboard focus, with a ring. The up and down arrows move a section at a
time, and Home and End go to the first and last.

The current section's letter is drawn in the accent and in bold, so it is not told
apart by colour alone. A letter with nothing under it is in the disabled grey. At high
contrast it keeps the muted ink of the others, because it can still be pressed and has
to be read. When the rail is disabled, every letter is grey, the rail does nothing,
and its actions are withheld.

A tick is felt as the finger crosses from one letter to the next.

Under reduced motion nothing changes, because nothing here moves on its own. The list
already jumps without animating, and the bubble is the tooltip's.
