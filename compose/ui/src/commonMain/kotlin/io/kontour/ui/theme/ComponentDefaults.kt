package io.kontour.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The geometry a brand adjusts, for the components that have some of their own.
 *
 * Colour and type in this library always come from the theme. Geometry did not:
 * it sat as hardcoded `val`s in forty-odd `*Defaults` objects, each overridable
 * at one call site and none of them app-wide. A design that wants tighter
 * buttons everywhere had to pass `contentPadding` at every call or give up, and
 * `ButtonDefaults.metrics()` is the sharpest version — three of its five fields
 * read [Sizing] and [Typography] and two were `10.dp` and `4.dp` written into
 * the function body.
 *
 * ### What earns a field here
 *
 * A constant belongs on this object when **a different design system would
 * plausibly change it** and **no existing token family can carry it**. Most
 * apparent per-component constants fail one of those:
 *
 *  - A menu's minimum width, a rating's five stars, the seven columns of a
 *    calendar and every fraction in `Toast`'s drag are *facts about the
 *    component*. Moving them here would offer a caller a dial that only breaks
 *    things.
 *  - A control's corner is [Shapes.control], its border weight is
 *    [Sizing.borderWidth], its spring is [Motion] and its screen margin is
 *    [Spacing]. Anything an existing family carries belongs in that family, not
 *    duplicated here.
 *
 * A third way a constant fails is that it cannot be *reached*.
 * `SliderDefaults.ThumbAspect` is a plausible brand dial and stayed where it is:
 * a top-level `SliderThumbReach` derives from it, and four gesture and draw
 * lambdas across `Slider` and `RangeSlider` read that at pointer time rather
 * than in composition. Threading a theme value through them is a rewrite of the
 * slider's hit geometry, which is a different change. Better a constant that
 * says so than a field wired through half of them.
 *
 * Two more failed a fourth way, and it is worth recording because the obvious
 * reading of them is wrong. `ListItem`'s 48dp minimum row height and the
 * nav item's 48dp inline glyph look like Android's touch target hardcoded past
 * [Sizing.minTouchTarget] — which varies by platform. They are not:
 * `minTouchTarget` is **24dp on the JVM**, so pointing them at it would halve
 * every desktop list row. They are density, they coincide with 48, and they are
 * fields here rather than a fix.
 *
 * ### Nothing here is unwired
 *
 * A wide object of defaulted fields is the shape of API that ships dead: at its
 * default a field that is read nowhere is indistinguishable from one that is.
 * Three checks cover that, and each is blind to what the next one sees:
 *
 *  - **Every field is read by something.** `docs/checks/check-components.py` counts the
 *    readers of each field across `:ui` and fails on any that has none. That is
 *    what makes the heading above true, and it also catches a forward dropped
 *    during a rename — the field left behind has no reader at all.
 *  - **Every value is what it was.** `ComponentDefaultsValuesTest` pins all
 *    fifty-eight as hand-written literals, transcribed from the `*Defaults`
 *    objects rather than from this file, so a mis-transcription fails even where
 *    no picture would show it.
 *  - **The plumbing reaches pixels.** `ComponentDefaultsReachTest` renders a
 *    component under an overridden `ComponentDefaults` and requires the render to
 *    change. It covers the gap the other two cannot: two fields that share a
 *    default and are wired to each other's component read once each and hold
 *    their values, so only a render can tell them apart.
 *
 * What none of them prove is that *every* field individually moves a pixel — the
 * reader check is a count, not a render. If you add a field, add its literal to
 * the values test; add a render case only if it shares a default with another
 * field, which is the case worth the cost.
 *
 * @property uppercaseLabels Whether the label of a control is set in capitals.
 *
 *   Casing is not something a [androidx.compose.ui.text.TextStyle] can carry, so
 *   there is nowhere else for this to live. It is applied where the library
 *   turns a caller's `String` into text on a *control* — the row-shaped slots
 *   (`Button`, `TextButton`, the extended FAB, `Tag`, the three `Chip` variants, a
 *   `TabBar` tab and an expanding slot in a nav bar), a `SegmentedControl`'s options and a field's label — and
 *   nowhere else. Dialog titles, banner
 *   messages, list rows and menu items go through a different slot helper and
 *   are prose, not labels.
 *
 *   A caller who writes `Text("Save")` inside a slot instead of `+"Save"` opts
 *   out, exactly as they opt out of the slot's `maxLines` and its text style.
 *   That is the documented shape of the `+` vocabulary rather than a hole in
 *   this flag.
 */
@Immutable
data class ComponentDefaults(
    // --- Casing ---
    val uppercaseLabels: Boolean = false,

    // --- Buttons ---
    // Ten of these were inside `ButtonDefaults.metrics()`, beside three fields
    // that already read the theme. A brand's button density is the single most
    // asked-for adjustment in any design system.
    /** The room at each end of an extra small button. */
    val buttonPaddingXSmall: Dp = 10.dp,
    /** The room at each end of a small button. */
    val buttonPaddingSmall: Dp = 14.dp,
    /** The room at each end of a medium button. */
    val buttonPaddingMedium: Dp = 20.dp,
    /** The room at each end of a large button. */
    val buttonPaddingLarge: Dp = 24.dp,
    /** The room at each end of an extra large button. */
    val buttonPaddingXLarge: Dp = 32.dp,
    /** Between an extra small button's icon and its label. */
    val buttonGapXSmall: Dp = 4.dp,
    /** Between a small button's icon and its label. */
    val buttonGapSmall: Dp = 6.dp,
    /** Between a medium button's icon and its label. */
    val buttonGapMedium: Dp = 8.dp,
    /** Between a large button's icon and its label. */
    val buttonGapLarge: Dp = 8.dp,
    /** Between an extra large button's icon and its label. */
    val buttonGapXLarge: Dp = 10.dp,
    /** How far a small control shrinks on press. 28 and 36dp can take 7%. */
    val pressScaleSmall: Float = 0.93f,
    /** The same for 44dp. Large and XLarge use `IndicationDefaults.PressScale`. */
    val pressScaleMedium: Float = 0.95f,

    // --- Controls ---
    /** Between a segmented control's edge and its thumb. */
    val segmentedTrackPadding: Dp = 6.dp,
    /** Between a toolbar's edge and its buttons. */
    val toolbarPadding: Dp = 6.dp,
    /**
     * How wide a detent mark on a slider's track is drawn.
     *
     * 3dp, on a 4dp track. It was `trackHeight * 0.22f` — a literal, and one
     * that worked out at **1.76dp across**, which is under two pixels at 1x and
     * is why the report was that the ticks are not obvious enough. A mark that
     * says "the value stops here" has to be findable while a thumb is covering
     * part of the track.
     *
     * Three quarters of the track rather than all of it: a tick as tall as the
     * bar it sits in stops reading as a mark on the track and starts reading as
     * a break in it.
     */
    val sliderTickSize: Dp = 3.dp,

    // --- Rows and lists ---
    /** The least height of a list row with one line. */
    val listItemMinHeight: Dp = 48.dp,
    /**
     * The least height of a list row with two lines, and the tallest that a
     * swipe action gets.
     */
    val listItemTwoLineMinHeight: Dp = 64.dp,
    /** Between a row's label and its supporting line. */
    val listItemSpacing: Dp = 2.dp,
    /**
     * How far into a swipe row's actions a slow release has to be to open them,
     * and how far back out to close them.
     *
     * 0.35, down from 0.55. At 0.55, with a commit beyond it that wanted four
     * fifths of the rest of the row, a swipe was reported as "way too hard to do"
     * on iOS. A flick decides by direction and the commit by a point of no return,
     * so this is only the slow case now. Here rather than in
     * `SwipeActionsDefaults` because how hard a row is to swipe is a feel a
     * design system picks, not a fact about the component.
     */
    val swipePositionalThreshold: Float = 0.35f,
    /** How thick a scrollbar is. */
    val scrollbarThickness: Dp = 6.dp,
    /** How thick a scrollbar is while a pointer is over it. */
    val scrollbarHoveredThickness: Dp = 10.dp,
    /** How wide one action behind a swiped row is. */
    val swipeActionWidth: Dp = 88.dp,

    // --- Display ---
    /** How big a page indicator's dot is. */
    val pageIndicatorDotSize: Dp = 8.dp,
    /** How wide the current page's dot is. */
    val pageIndicatorActiveWidth: Dp = 20.dp,
    /**
     * Between two dots, and between the widened one and its neighbours.
     *
     * Eight rather than six, which is where it sat while the indicator reserved
     * 48dp of row for every dot and the gap it drew was not the gap you saw. It
     * stopped doing that and six read as cramped, which it always was — this is
     * the same ratio to the dot that a platform indicator uses.
     */
    val pageIndicatorGap: Dp = 8.dp,
    /**
     * How much of the next page a hero carousel shows beside the current one.
     *
     * **None, by default**: one page at a time, the frame holding the hero alone and
     * the gap opening between two boxes only while a swipe is in flight. Asked for
     * as the default, and it is also the case in which a hero's picture holds
     * perfectly still while its box wipes over it — with a peek, a page arriving
     * slides the last gap-and-a-peek of its way home.
     *
     * A brand's dial, which is why it is here: how much of the next thing to show
     * is a decision about the *pictures*. Around 96dp reads as a picture with
     * something in it rather than a stripe, narrow enough that the page being
     * looked at is plainly the subject, and a comfortable target — a tap on it
     * turns the page.
     */
    val carouselHeroPeek: Dp = 0.dp,
    /** The narrowest that a key and value list's labels get. */
    val keyValueLabelWidth: Dp = 108.dp,
    /**
     * The narrowest that a key and value list's values get before they go under
     * their labels.
     */
    val keyValueMinValueWidth: Dp = 96.dp,
    /** The blank between the end of a marquee's text and its repeat. */
    val marqueeGap: Dp = 48.dp,

    // --- Navigation ---
    /** How wide the box round an icon in a rail is. */
    val navInlineGlyph: Dp = 48.dp,
    /** How big the marker behind a bar's selected icon is. */
    val navCircleSize: Dp = 40.dp,
    /** How much the selected destination's icon grows: `1f` is not at all. */
    val navSelectedIconScale: Float = 1.08f,
    /** Between a bar's destinations when they are gathered in the middle. */
    val navBarItemGap: Dp = 12.dp,
    /** How wide a rail of icons is. */
    val navRailCollapsedWidth: Dp = 88.dp,
    /** How wide a rail with labels is. */
    val navRailExpandedWidth: Dp = 280.dp,
    /** How far a group's destinations sit in from the group. */
    val navNestIndent: Dp = 24.dp,
    /** How tall a top bar is. */
    val topBarHeight: Dp = 56.dp,
    /** How tall a large top bar is before it collapses. */
    val topBarLargeHeight: Dp = 112.dp,
    /**
     * A [io.kontour.ui.nav.TopBarStyle.Hero] bar open: its picture's height, the
     * status bar included. About half a phone's height, which leaves 300dp of
     * picture under an iPhone's status bar.
     */
    val topBarHeroHeight: Dp = 360.dp,
    /** How tall a tab bar is. */
    val tabBarHeight: Dp = 48.dp,

    // --- Overlays and surfaces ---
    /** Between a menu and what it opens from. */
    val menuGap: Dp = 4.dp,
    /** How wide a tooltip gets before its text wraps. */
    val tooltipMaxWidth: Dp = 280.dp,
    /** How wide a command palette is at most. */
    val commandPaletteWidth: Dp = 560.dp,
    /** How tall a command palette's results get before they scroll. */
    val commandPaletteMaxHeight: Dp = 360.dp,
    /** How far from the top of the window a command palette opens. */
    val commandPaletteTopInset: Dp = 96.dp,
    /** How far a coach mark's light reaches past the control it is about. */
    val coachmarkSpotlightPadding: Dp = 8.dp,
    /** How far the page behind a modal is blurred. */
    val backdropBlurRadius: Dp = 24.dp,
    /**
     * How far the content behind a modal is inset while it is open.
     *
     * A **distance**, where it used to be a scale of `0.94`, and the swap is the
     * whole of "the insets around the screen are not uniform". A uniform scale
     * insets a rectangle by a fraction of each *axis*, so on a 390x844 phone
     * 0.94 left 11.7dp at the sides and 25.3dp at the top — more than double,
     * and it reads as a gap above the receded screen rather than a frame around
     * it.
     *
     * 12dp, and `overlayBackdrop` makes the **top** land on it exactly and holds
     * the other three at *at least* it. The sides are exactly 12 whenever nothing
     * is docked along the bottom of the window — every gesture-navigation phone,
     * every desktop window — and grow a few dp when something is, because a
     * three-button navigation bar would otherwise swallow the bottom frame whole.
     * The arithmetic and the measurement are with the scale itself.
     */
    val backdropInset: Dp = 12.dp,
    /**
     * How far a `SheetPresentation.Floating` sheet sits from the window's edges.
     *
     * Even all round, from what can be seen: taken from the window's edge under
     * a home indicator or a gesture handle, which draw over the app, and kept
     * beyond anything opaque — Android's three buttons, the keyboard — so a
     * sheet over three buttons floats this far above the bar, not on it. It was
     * the larger of this and the window insets, which put an iPhone's sheet
     * 34dp off the bottom against 12 at the sides.
     *
     * The same number as [backdropInset], and for the same reason — both are the
     * frame a surface leaves around what is behind it, and two frames a couple of
     * dp apart on one screen read as a mistake. Separate fields because a brand
     * that wants a wider float does not necessarily want the receded screen to
     * move with it.
     */
    val sheetFloatingInset: Dp = 12.dp,
    /**
     * The widest a bottom sheet gets, on a window wider than that.
     *
     * The width of a side sheet, [sideSheetWidth]: on a wide window the two are
     * one kind of panel, and two widths a few dp apart read as a mistake. It was
     * 640dp, Material's number, and on a modest desktop that was half the screen
     * — reported as *"it still takes up like half the screen"*.
     */
    val sheetMaxWidth: Dp = 480.dp,
    /** How wide a side sheet is. */
    val sideSheetWidth: Dp = 480.dp,
    /** How much of the toast beneath the top one shows. */
    val toastPeek: Dp = 12.dp,
    /** How wide a toast gets before its text wraps. */
    val toastMaxWidth: Dp = 420.dp,
    /** How wide a toast waiting behind the front one is drawn at most. */
    val toastPillWidth: Dp = 72.dp,
    /** How tall a toast waiting behind the front one is drawn at most. */
    val toastPillHeight: Dp = 36.dp,
    /**
     * A scrollbar under touch, where it is an indicator rather than a handle:
     * thinner, as every phone's is.
     *
     * Last, rather than beside the other scrollbar widths, because it came
     * after them: a `Dp` added in the middle would have taken the place of the
     * one after it in a call that gave these by position.
     */
    val scrollbarTouchThickness: Dp = 4.dp,
    /**
     * How tall an hour is in an event calendar's day and week views. Events
     * are drawn as tall as their time, so a quarter-hour is a quarter of this:
     * 16dp, a line of small text, and a half-hour a title and its padding. A
     * brand with roomier type wants it taller.
     */
    val eventCalendarHourHeight: Dp = 64.dp,
    /**
     * The widest a modal bottom sheet gets, on a window wider than that: wider
     * than [sheetMaxWidth], which a sheet beside the page keeps.
     *
     * A modal sheet is the whole of what the reader is doing, over a page pushed
     * back and dimmed, and at a panel's 480dp it stood in the middle of a tablet
     * or a desktop window as a narrow strip: *"it looks a bit daft"*. Not the
     * 640dp a sheet once had, which took half a modest desktop.
     *
     * Last, rather than beside [sheetMaxWidth], for the reason
     * [scrollbarTouchThickness] is: it came in 0.5.0, and a `Dp` added in the
     * middle would have taken the place of the one after it in a call that gave
     * these by position, so a 0.4.5 theme would have built with every later
     * width one along.
     */
    val modalSheetMaxWidth: Dp = 560.dp,
)
