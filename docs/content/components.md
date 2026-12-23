# Components

The map. Every component in the library, and what family it is in.

**Each component has a page of its own.** It says what the component is for,
**what to reach for instead and when**, its API, its states, and the
accessibility notes specific to it — with a render of it alone, light and dark,
taken from the same registry the
[contract suite](../building/testing.md#the-contract-suite) runs over.

A family page is the index of its components: the "which one" table, and the
prose that is about the family rather than any one of them.

| Family | | |
|---|---|---|
| [**Actions**](components/actions.md) | Things you press | `Button` `IconButton` `TextButton` `TextIconButton` `IconToggleButton` `FloatingActionButton` `ExtendedFloatingActionButton` `FabMenu` `SplitButton` `ButtonGroup` `Toolbar` `Modifier.pressable` |
| [**Selection**](components/selection.md) | Recording a choice | `Checkbox` `TriStateCheckbox` `RadioButton` `RadioGroup` `Switch` `SelectionRow` `Chip` `SegmentedControl` `Slider` `RangeSlider` `Scrubber` `Stepper` `Rating` `ColourSwatchPicker` `ColourPicker` `Knob` |
| [**Text editing**](components/text-editing.md) | Fields and pickers | `TextField` `TextArea` `SearchField` `PasswordField` `SecretField` `NumberField` `PhoneField` `EmailField` `FileField` `Select` `WheelSelect` `MultiSelect` `Combobox` `rememberImeChain` |
| [**Date and time**](components/date-time.md) | Calendars and clocks | `ActivityCalendar` `EventCalendar` `CalendarMonth` `DatePicker` `DateRangePicker` `MultiDatePicker` `DateTimePicker` `TimePicker` `TimeField` `DateField` `WheelPicker` `RelativeTimeText` `LocaleFormats` |
| [**Display**](components/display.md) | Showing rather than taking | `Card` `Tag` `TagGroup` `Badge` `Avatar` `LinearProgress` `Spinner` `Skeleton` `Redacted` `EmptyState` `LoadingState` `StateSwitcher` `DropZone` `Banner` `Callout` `Timeline` `TimelineList` `BranchTimeline` `Accordion` `AnimatedCounter` `Modifier.marquee` `Stat` `KeyValueList` `Carousel` `PageIndicator` `ThumbnailStrip` `Kbd` `Gauge` `Meter` `ChatBubble` |
| [**Charts**](components/charts.md) | Numbers as pictures, in a package of their own | `Chart` `SectorChart` `Sparkline` |
| [**Collections**](components/collections.md) | Rows, and what happens to them | `ListItem` `ExpandingListItem` `DisclosureListItem` `SplitListItem` `TextFieldListItem` `ListSection` `SwipeActions` `ReorderableItem` `PullToRefresh` `LoadMore` `Scrollbar` `Modifier.scrollbar` `IndexScroller` `Modifier.fadingEdges` `Table` |
| [**Navigation**](components/navigation.md) | Getting between screens | `NavigationSuiteScaffold` `NavScope` `NavBar` `NavRail` `ModalNavRail` `NavSearch` `TopBar` `TabBar` `DocumentTabs` `Breadcrumbs` `Pagination` |
| [**Overlays**](components/overlays.md) | Things drawn over everything | `OverlayHost` `Dialog` `AlertDialog` `DropdownMenu` `SubMenu` `ContextMenuArea` `Popover` `Tooltip` `Modifier.coachmark` `Toast` `LoadingOverlay` `CommandPalette` |
| [**Sheets**](components/sheets.md) | Bottom and side panels | `BottomSheet` `ModalBottomSheet` `SideSheet` `ModalSideSheet` `SheetHeader` `DragHandle` |
| [**Adaptive**](components/adaptive.md) | Layout and motion by window | `Scaffold` `ListDetailPaneScaffold` `WindowSizeClass` `AspectRatioBox` `Modifier.pointerCursor` `Modifier.transformGesture` `PageTransition` `Motion.*` `Modifier.revealOnScroll` `Modifier.parallax` `Modifier.edgeVignette` `Modifier.atmosphere` |
| [**Foundation**](components/foundation.md) | What the rest is built from | `Text` `SelectableText` `Icon` `Surface` `HorizontalDivider` `VerticalDivider` `Scrim` `SelectionIndicatorBox` `Modifier.clearFocusOnTap` |

<!--svelte-->

In Svelte the names are the same, with a few differences. `Modifier.marquee` is an
attachment, `{@attach marquee()}`, and so are the others like it. `Motion.*` is
`useTransitions()`. `NavScope` is components, `NavItem` and `NavGroup` among them. A
few are the browser's own and need nothing: selecting text, a pointer's cursor, going
from field to field on a phone's keyboard. **The Svelte library is still being filled
in**, and the page of a component it doesn't have yet has no Svelte example.

<!--/svelte-->

Cross-cutting reading:
[tokens](tokens.md) ·
[theming](theming.md) ·
[the `+` vocabulary](dsls.md) ·
[accessibility](accessibility.md)

---

## Picking between the close calls

The comparisons that get made wrongly, and where each is argued:

| | |
|---|---|
| `ListItem` vs `SelectionRow` | [`SelectionRow`](components/selection-row.md#a-row-that-opens-a-choice) |
| `Select` vs `Combobox` vs `MultiSelect` vs `RadioGroup` | [`Select`](components/select.md) |
| `SegmentedControl` vs `TabBar` vs `ButtonGroup` | [`ButtonGroup`](components/button-group.md#not-a-segmentedcontrol) |
| `Toolbar` vs `TopBar` | [`Toolbar`](components/toolbar.md) |
| `Banner` vs `Toast` | [`Banner`](components/banner.md) |
| `Dialog` vs `ModalBottomSheet` | [overlays](overlays.md) |
| `Chip` vs `Tag` | [`Tag`](components/tag.md) |
| `Skeleton` vs `Spinner` | [`Skeleton`](components/skeleton.md) |
| `CommandPalette` vs `Combobox` | [overlays](overlays.md#commandpalette) |
| `Stat` vs `KeyValueList` vs `SelectionRow` | [`KeyValueList`](components/key-value-list.md) |
| `EmptyState` vs `ErrorState` | [`EmptyState`](components/empty-state.md) |
| `Pagination` vs `LoadMore` | [navigation](components/pagination.md) |
| The six sheet entry points | [sheets](components/sheets.md) |

---

## Status

Per phase — see [README](../README.md#status). Everything above is built.

## Not yet built

Listed so the shape of the finished system is visible.

**Date and time, remaining** — `DurationPicker`, and a multi-month scrolling
calendar that shows several months at once

**Text editing, remaining** — `OtpField`, `TagInput`, `CurrencyField`

**Display, remaining** — `Marquee`

### Deliberately not being built

`CodeBlock` and `TreeList` are admin-web patterns with no usage in the mobile
app, and are not being built on spec.
