package io.kontour.ui.theme

import androidx.compose.runtime.Immutable
import io.kontour.ui.components.selection.ColourChannel
import io.kontour.ui.components.selection.ColourFormat
import io.kontour.ui.locale.Quantity

/**
 * Every word this library puts on screen that the caller did not supply.
 *
 * Forty-seven of these used to be English literals in parameter defaults —
 * `dismissLabel: String = "Dismiss"`, `pullLabel: String = "Pull to refresh"`.
 * That is fine for one app that ships in one language and wrong for a library,
 * because the only way to change one was to pass it at every call site, and
 * missing a call site is invisible until somebody reads the screen in Welsh.
 *
 * They are a token group now, like [Spacing] or [Motion]:
 *
 * ```kotlin
 * KontourTheme(strings = Strings(dismiss = "Schließen", back = "Zurück")) {
 *     AppRoot()
 * }
 * ```
 *
 * Each component still takes the parameter, defaulted from here — so a one-off
 * override at a call site works exactly as it did, and an app-wide one is a
 * single argument instead of a sweep.
 *
 * ### One field per idea, not per parameter
 *
 * `SheetHeader`, `SideSheet` and `ModalBottomSheet` all say "Close", and all
 * three read [close]. Translating a library where the same word appears three
 * times under three names is how a translation ends up saying three different
 * things.
 *
 * ### Plurals and word order
 *
 * A phrase with a number in it takes a [Quantity], not an `Int`: the number
 * already written in the reader's digits, and the plural form it takes in their
 * language. So a translation puts the number wherever its grammar wants it and
 * picks the right word for it:
 *
 * ```kotlin
 * Strings(
 *     peopleCount = { n -> n.select(one = "${n.formatted} Person", other = "${n.formatted} Personen") },
 *     pageOfCount = { page, count -> "Seite ${page.formatted} von ${count.formatted}" },
 * )
 * ```
 *
 * ### Where translations come from
 *
 * The library ships English and nothing else, and has no resource system of its
 * own: an app already has one. [from] reads every field from whichever it uses —
 * Android resources, Compose Multiplatform resources, moko-resources, a map —
 * through a [StringLookup], and `docs/checks/export-strings.py` writes the English as
 * an Android `strings.xml`, plurals included, for a translator to start from.
 * `localisation.md` has the recipe for each.
 */
@Immutable
data class Strings(
    // Overlays and sheets
    /** A dismissible surface's close affordance — banners, dialogs. */
    val dismiss: String = "Dismiss",
    /** A close *control*, where what it closes is the surface around it. */
    val close: String = "Close",
    /** A back button, in a bar or a sheet. */
    val back: String = "Back",
    /** The way out of a dialog's question. */
    val cancel: String = "Cancel",
    /** A confirmation's answer where the app gives none of its own. */
    val confirm: String = "Confirm",
    /** Acknowledges a coach mark. Deliberately warmer than "Dismiss". */
    val gotIt: String = "Got it",
    /** Ends a tour of coach marks, on its last step: the way out after "Next". */
    val done: String = "Done",
    /**
     * What a drag handle does to a sheet that can be taller, for a screen
     * reader.
     */
    val expandSheet: String = "Expand sheet",
    /**
     * What a drag handle does to a sheet that is as tall as it goes, for a
     * screen reader.
     */
    val collapseSheet: String = "Collapse sheet",
    /** A menu's dismiss affordance, for assistive technology. */
    val closeMenu: String = "Close menu",

    // Loading, failure and retry
    /** What a screen reader hears while something loads. */
    val loading: String = "Loading",
    /** What a screen reader hears while the end of a list loads. */
    val loadingMore: String = "Loading more",
    /** The end of a list that couldn't load. */
    val loadMoreFailed: String = "Couldn't load more",
    /** The button that tries again after a failure. */
    val retry: String = "Try again",
    /** What pulling a list down says while it refreshes. */
    val refreshing: String = "Refreshing",
    /** What it says until it has been pulled far enough. */
    val pullToRefresh: String = "Pull to refresh",
    /** What it says once letting go will refresh. */
    val releaseToRefresh: String = "Release to refresh",

    // Disclosure
    /** The state of something that is open: an accordion, a group in a rail. */
    val expanded: String = "Expanded",
    /**
     * The state of something that is closed: an accordion, a group in a rail.
     */
    val collapsed: String = "Collapsed",

    // Moving through things
    /** What a screen reader calls a carousel's arrow back. */
    val previous: String = "Previous",
    /**
     * A carousel's arrow on, for a screen reader, and a tour's button to its
     * next step.
     */
    val next: String = "Next",
    /** What a screen reader calls a pagination's arrow back. */
    val previousPage: String = "Previous page",
    /** What a screen reader calls a pagination's arrow on. */
    val nextPage: String = "Next page",

    /** The ellipsis in a pagination row, when it can be tapped to jump. */
    val goToPage: String = "Go to page",

    /** Confirms the page typed into that box. */
    val goToPageConfirm: String = "Go",
    /** One page's button in a pagination row: "Page 3". `page` counts from one. */
    val pageNumber: (page: Quantity) -> String = { page -> "Page ${page.formatted}" },
    /**
     * Where a carousel is, said as its position rather than as a page — the
     * carousel's own state, beside [pageOfCount] for its indicator: "2 of 5".
     * `position` counts from one.
     */
    val itemOfCount: (position: Quantity, count: Quantity) -> String =
        { position, count -> "${position.formatted} of ${count.formatted}" },
    /** A page indicator's position: "Page 2 of 5". `page` counts from one. */
    val pageOfCount: (page: Quantity, count: Quantity) -> String =
        { page, count -> "Page ${page.formatted} of ${count.formatted}" },

    // Reordering
    /** A screen reader's way to move a row up a list. */
    val moveUp: String = "Move up",
    /** A screen reader's way to move a row down a list. */
    val moveDown: String = "Move down",

    // Values
    /** What a screen reader calls a stepper's "less". */
    val decrease: String = "Decrease",
    /** What a screen reader calls a stepper's "more". */
    val increase: String = "Increase",
    /**
     * The lower thumb of a range slider, and the first day of a range of dates.
     */
    val rangeStart: String = "Range start",
    /**
     * The upper thumb of a range slider, and the last day of a range of dates.
     */
    val rangeEnd: String = "Range end",
    /** A day inside a chosen range of dates, between its start and its end. */
    val inRange: String = "In range",
    /** The action that opens a control's value for typing — a knob's readout. */
    val editValue: String = "Edit value",
    /** A score against its scale: "4.5 out of 5". `value` is already written out. */
    val outOf: (value: String, count: Quantity) -> String = { value, count -> "$value out of ${count.formatted}" },
    /** A progress bar that knows neither how far it is nor how far it has to go. */
    val inProgress: String = "In progress",
    /** A step progress bar's position; `working` while the step is still under way. */
    val stepOfCount: (step: Quantity, count: Quantity, working: Boolean) -> String = { step, count, working ->
        if (working) "Step ${step.formatted} of ${count.formatted}, in progress" else "Step ${step.formatted} of ${count.formatted}"
    },
    /** A badge with no count, marking something as new. */
    val new: String = "New",
    /** A badge's count, as it is read out: "3 new". */
    val newCount: (count: Quantity) -> String = { count -> "${count.formatted} new" },
    /** A badge's count past its cap, as it is read out: the cap shows as "99+". */
    val moreThan: (count: Quantity) -> String = { count -> "More than ${count.formatted}" },
    /** A count past its cap, as it is drawn: "99+". */
    val cappedCount: (cap: Quantity) -> String = { cap -> "${cap.formatted}+" },
    /** How many more there are than are shown — an avatar group's overflow: "+3". */
    val moreCount: (count: Quantity) -> String = { count -> "+${count.formatted}" },
    /** How many options are chosen, once there are too many to list: "5 selected". */
    val selectedCount: (count: Quantity) -> String = { count -> "${count.formatted} selected" },
    /** A group of people, as a screen reader names an avatar group: "4 people". */
    val peopleCount: (count: Quantity) -> String =
        { count -> count.select(one = "${count.formatted} person", other = "${count.formatted} people") },
    /** What an avatar with a name and no letters in it shows. */
    val unknownInitials: String = "?",
    /** A tour's position, drawn small in its corner: "2 / 5". */
    val tourPosition: (position: Quantity, count: Quantity) -> String =
        { position, count -> "${position.formatted} / ${count.formatted}" },
    /**
     * Separate sentences joined into one announcement — a tooltip's title and its
     * message, a statistic's label and value. "Perth. 12 services". A part that
     * already ends its own sentence, "Perth!", is not given a second full stop.
     */
    val sentences: (List<String>) -> String = { parts -> joinSentences(parts, ". ") },

    // Fields and pickers
    /** What a search field says until something is typed. */
    val search: String = "Search",
    /** What a screen reader calls the button that empties a search field. */
    val clearSearch: String = "Clear search",
    /** What a select or a date field says until something is chosen. */
    val select: String = "Select…",
    /** What a list of choices says when nothing matches what is typed. */
    val noMatches: String = "No matches",
    /**
     * What a screen reader calls the eye on a password field while the password
     * is hidden.
     */
    val showPassword: String = "Show password",
    /**
     * What a screen reader calls the eye on a password field while the password
     * is shown.
     */
    val hidePassword: String = "Hide password",
    /** What a command palette's field says until something is typed. */
    val commandPalettePlaceholder: String = "Type a command",
    /** What a command palette says when nothing matches. */
    val noMatchingCommands: String = "No matching commands",

    // Text selection
    /** Copies the selected text, in a text field's menu. */
    val copy: String = "Copy",
    /** Cuts the selected text, in a text field's menu. */
    val cut: String = "Cut",
    /** Pastes at the cursor, in a text field's menu. */
    val paste: String = "Paste",
    /** Selects all the text, in a text field's menu. */
    val selectAll: String = "Select all",

    // Colour picker
    /** The saturation-and-value square. */
    val colourArea: String = "Saturation and brightness",
    /** A colour picker's slider of hues. */
    val colourHue: String = "Hue",
    /** A colour picker's slider of how opaque the colour is. */
    val colourOpacity: String = "Opacity",
    /** The notation the colour is written in — hex, RGB, HSV, HSL. */
    val colourFormat: String = "Colour format",
    /** Each notation's name, on its button: "Hex", "RGB", "HSV", "HSL". */
    val colourFormatName: (ColourFormat) -> String = { format ->
        when (format) {
            ColourFormat.Hex -> "Hex"
            ColourFormat.Rgb -> "RGB"
            ColourFormat.Hsv -> "HSV"
            ColourFormat.Hsl -> "HSL"
        }
    },
    /** A colour channel's field label: "R", "H", "A". */
    val colourChannel: (ColourChannel) -> String = { channel ->
        when (channel) {
            ColourChannel.Red -> "R"
            ColourChannel.Green -> "G"
            ColourChannel.Blue -> "B"
            ColourChannel.Hue -> "H"
            ColourChannel.Saturation -> "S"
            ColourChannel.Value -> "V"
            ColourChannel.Lightness -> "L"
            ColourChannel.Alpha -> "A"
        }
    },
    /** And its name, as a screen reader says it: "Red", "Hue", "Opacity". */
    val colourChannelName: (ColourChannel) -> String = { channel ->
        when (channel) {
            ColourChannel.Red -> "Red"
            ColourChannel.Green -> "Green"
            ColourChannel.Blue -> "Blue"
            ColourChannel.Hue -> "Hue"
            ColourChannel.Saturation -> "Saturation"
            ColourChannel.Value -> "Brightness"
            ColourChannel.Lightness -> "Lightness"
            ColourChannel.Alpha -> "Opacity"
        }
    },
    /** The colour picker's two modes: the continuous square and the swatches. */
    val colourSpectrum: String = "Spectrum",
    /** A colour picker's tab of colours to choose from. */
    val colourPalette: String = "Palette",

    // Dates and times
    /** A date and time picker's name for its time, on the row that opens the wheels: "Time  8:15 pm". */
    val time: String = "Time",
    /** The hours of a time picker. */
    val hour: String = "Hour",
    /** The minutes of a time picker. */
    val minute: String = "Minute",
    /** The morning-or-afternoon wheel of a 12-hour time picker. */
    val dayPeriod: String = "AM or PM",
    /** The months of a date picker, and the month view of a calendar. */
    val month: String = "Month",
    /** The years of a date picker, and the year view of a calendar. */
    val year: String = "Year",
    /** What a screen reader calls a calendar's arrow back. */
    val previousMonth: String = "Previous month",
    /** What a screen reader calls a calendar's arrow on. */
    val nextMonth: String = "Next month",
    /** Moves a calendar back to the month with today in it. */
    val returnToToday: String = "Return to today",
    /** The click label on a calendar's title, which opens the month-and-year wheels. */
    val chooseMonthAndYear: String = "Choose month and year",

    // Layout
    /** The divider between two panes a person can drag. */
    val resizePanes: String = "Resize panes",

    // Navigation
    /** What a screen reader calls the modal rail as it opens. */
    val navigation: String = "Navigation",
    /**
     * What a screen reader calls the press outside that closes the modal rail.
     */
    val closeNavigation: String = "Close navigation",
    /** What a screen reader calls the button that widens a rail. */
    val expandNavigation: String = "Expand navigation",
    /** What a screen reader calls the button that narrows a rail. */
    val collapseNavigation: String = "Collapse navigation",

    // Tables
    /** A sorted column's header, sorted smallest first. */
    val sortedAscending: String = "Sorted ascending",
    /** And largest first. */
    val sortedDescending: String = "Sorted descending",
    /** A row's checkbox, where the row has nothing better to be called. */
    val selectRow: String = "Select row",

    // Activity calendar
    /** The quiet end of an activity calendar's legend. */
    val activityLess: String = "Less",
    /** Its busy end. */
    val activityMore: String = "More",
    /**
     * One day of an activity calendar, as its tooltip and a screen reader say it
     * — a format, like [pageOfCount], because it needs the count and the date.
     */
    val activityOnDay: (count: Quantity, date: String) -> String = { count, date ->
        if (count.value == 0L) {
            "No activity on $date"
        } else {
            count.select(one = "${count.formatted} activity on $date", other = "${count.formatted} activities on $date")
        }
    },
    /** A week of an activity calendar, named by the day it starts. */
    val weekOf: (date: String) -> String = { date -> "Week of $date" },

    // Index scroller
    /** The rail of letters beside a long list, as a screen reader names it. */
    val sectionIndex: String = "Section index",
    /** The rail's last label — `#` — said aloud: whatever no letter took. */
    val otherSection: String = "Other",
    /** Moving the rail on by one section. */
    val nextSection: String = "Next section",
    /** And back. */
    val previousSection: String = "Previous section",

    // Navigation, continued: last so that nothing passed by position moves.
    /** The destination at the end of a bar that holds the ones with no room of their own. */
    val more: String = "More",

    // Text editing, continued.
    /**
     * A `SecretField`'s reveal toggle, beside the field's own label: "API key",
     * then "Show". Not "Show password", since a key is not one.
     */
    val show: String = "Show",
    /** And its other state. */
    val hide: String = "Hide",

    // Drag and drop.
    /** A drag handle's action, for a keyboard or a switch: take hold of the item. */
    val pickUp: String = "Pick up",
    /** A carried thing's move straight to a target, offered to a screen reader: "Move to Done". */
    val moveTo: (target: String) -> String = { target -> "Move to $target" },
    /** Said as something is taken hold of: "Picked up Fix the 960 timetable". */
    val dragPickedUp: (item: String) -> String = { item -> "Picked up $item" },
    /**
     * Said as a carried thing comes to a place: the target, and where in it —
     * "Doing, 3 of 5", from [itemOfCount] — or the target alone.
     */
    val dragPosition: (target: String, position: String) -> String = { target, position -> "$target, $position" },
    /** Said as it is put down: "Fix the 960 timetable dropped in Done". */
    val dragDropped: (item: String, target: String) -> String = { item, target -> "$item dropped in $target" },
    /** Said as a drag is called off and the thing goes back. */
    val dragCancelled: (item: String) -> String = { item -> "$item put back" },
    /** Said as a carried thing is let go over a target that will not take it. */
    val dragRefused: (target: String) -> String = { target -> "$target can't take this" },
    /**
     * Said as the grip of a reorderable row takes hold of it from a keyboard:
     * where the row is, "3 of 5", from [itemOfCount]. Each move after it says
     * the place alone.
     */
    val rowPickedUp: (position: String) -> String = { position -> "Picked up, $position" },
    /** Said as a row picked up from a keyboard is put down: where it is now. */
    val rowPutDown: (position: String) -> String = { position -> "Put down, $position" },
    /** Said as Escape puts such a row back: where it is again. */
    val rowPutBack: (position: String) -> String = { position -> "Put back, $position" },

    // Files.
    /** A file field's prompt while it is empty: "Choose file…". */
    val chooseFile: String = "Choose file…",
    /** And for a field that takes several. */
    val chooseFiles: String = "Choose files…",
    /** What an empty file field holds, as a screen reader is told it. */
    val noFileChosen: String = "No file chosen",
    /** How many files there are, where there are too many to name: "3 files". */
    val fileCount: (count: Quantity) -> String =
        { count -> count.select(one = "${count.formatted} file", other = "${count.formatted} files") },
    /** A file's size under a thousand bytes: "512 bytes". */
    val fileBytes: (count: Quantity) -> String =
        { count -> count.select(one = "${count.formatted} byte", other = "${count.formatted} bytes") },
    /**
     * A file's size from a thousand bytes up: the amount, already in the reader's
     * digits, and one of [kilobytes], [megabytes] or [gigabytes] — "2.4 MB".
     */
    val fileSize: (amount: String, unit: String) -> String = { amount, unit -> "$amount $unit" },
    /** The unit of [fileSize] for thousands of bytes. */
    val kilobytes: String = "KB",
    /** For millions. */
    val megabytes: String = "MB",
    /** For thousands of millions. */
    val gigabytes: String = "GB",
    /** A chosen file's remove button: "Remove timetable.pdf". */
    val removeFile: (name: String) -> String = { name -> "Remove $name" },
    /** What a file field says while a file dragged in from outside the app is over it. */
    val dropFileHere: String = "Drop file here",
    /** And for a field that takes several. */
    val dropFilesHere: String = "Drop files here",
    /** A select's last option, for an answer that is none of the others: picked, a box opens to type it in. */
    val selectOther: String = "Other",
    /** What that box says while it is empty. */
    val selectOtherHint: String = "Please specify",
    /** What a `HeroImages`' set of images is called, where a screen reader is told of it at all. */
    val images: String = "Images",
    /** An event calendar's view of one day, in its switcher. */
    val day: String = "Day",
    /** Its view of a week. */
    val week: String = "Week",
    /** An event calendar's step back a day, in the day view. */
    val previousDay: String = "Previous day",
    /** And on a day. */
    val nextDay: String = "Next day",
    /** Its step back a week, in the week view. */
    val previousWeek: String = "Previous week",
    /** And on a week. */
    val nextWeek: String = "Next week",
    /** Its step back a year, in the year view. */
    val previousYear: String = "Previous year",
    /** And on a year. */
    val nextYear: String = "Next year",
    /** The row above a day's hours for what takes the whole day, and what an all-day event is said to be. */
    val allDay: String = "All day",
    /** From one time to another: an event's "9:00 – 10:30", and a week's title across two months. */
    val timeRange: (start: String, end: String) -> String = { start, end -> "$start – $end" },
    /** How many events a day has, as a screen reader says the day. */
    val eventCount: (count: Quantity) -> String = { count ->
        count.select(one = "${count.formatted} event", other = "${count.formatted} events")
    },
    /** A day's "+N", read out: the events it has that are not shown. */
    val moreEvents: (count: Quantity) -> String = { count ->
        count.select(one = "${count.formatted} more event", other = "${count.formatted} more events")
    },
    /** What an event calendar calls one being made, and its action to make one at a time. */
    val newEvent: String = "New event",
    /** An event's action to start it a step earlier. */
    val moveEarlier: String = "Move earlier",
    /** And a step later. */
    val moveLater: String = "Move later",
    /** An event's action to move it to the day before, at the same time. */
    val moveToPreviousDay: String = "Move to the day before",
    /** And to the day after. */
    val moveToNextDay: String = "Move to the day after",
    /** An event's action to end it a step later. */
    val makeLonger: String = "Make longer",
    /** And a step sooner. */
    val makeShorter: String = "Make shorter",
    /** An event's menu item that gives its start and end handles to drag. */
    val adjustTime: String = "Adjust time",
    /** An event's menu item, and its action, that deletes it. */
    val deleteEvent: String = "Delete",
    /** What a screen reader is told when an event has been moved or made longer: "Stand-up moved to Tuesday, 9:15 – 9:30". */
    val eventMoved: (event: String, time: String) -> String = { event, time -> "$event moved to $time" },
    /** What a screen reader is told when an event has been deleted: "Stand-up deleted". */
    val eventDeleted: (event: String) -> String = { event -> "$event deleted" },

    // Overlays and date and time, continued: last so that nothing passed by
    // position moves.
    /** Skips the rest of a tour of coach marks, to its last step. */
    val skipTour: String = "Skip",
    /** A time picker's button that turns its wheels to the time now. */
    val now: String = "Now",
    /** An event calendar's month, a screen reader's action that shows fewer weeks, each taller. */
    val zoomIn: String = "Zoom in",
    /** An event calendar's month, a screen reader's action that shows more weeks, each shorter. */
    val zoomOut: String = "Zoom out",
    /** An event calendar's view of three days' hours side by side, in its switcher. */
    val threeDays: String = "3 Days",
    /** An event calendar's header button that steps back by the days a view shows, where that is not a day, a week or a month. */
    val previousDays: String = "Previous days",
    /** An event calendar's header button that steps on by the days a view shows. */
    val nextDays: String = "Next days",
    /** An event calendar's header button that opens a menu of its views, as what pressing it does. */
    val chooseView: String = "Choose a view",
    /** An event calendar's view of the days with something on, one under another, in its switcher. */
    val schedule: String = "Schedule",
    /** An event calendar's schedule, under today when today has nothing on. */
    val nothingPlanned: String = "Nothing planned",
    /** The raised "+1" after an event's end time on a later day than its start: "22:30 – 06:15⁺¹". */
    val endDayOffset: (days: Quantity) -> String = { days -> "+${days.formatted}" },
    /** That end time as a screen reader is told it, in words rather than "plus one": "06:15 the next day", "17:00, 2 days later". */
    val endDaysLater: (time: String, days: Quantity) -> String = { time, days ->
        days.select(one = "$time the next day", other = "$time, ${days.formatted} days later")
    },
    /** An event over several days in a schedule, on the last of them: "Until 17:00". */
    val untilTime: (time: String) -> String = { time -> "Until $time" },

    // Added in 0.5.0, at the end so that the fields before keep their places.
    /**
     * A label and its value, said as one: a key-value list's row, "Operator,
     * Transperth". A phrase rather than a comma written into the component,
     * because not every language joins the two with a comma, or in that order.
     */
    val labelledValue: (label: String, value: String) -> String = { label, value -> "$label, $value" },
    /**
     * A table's header checkbox, which selects every row. Not [selectAll], the
     * text editor's: some languages word the two differently.
     */
    val selectAllRows: String = "Select all rows",
    /**
     * What a tap on a sortable column's header does, as a screen reader says
     * it: "Double-tap to sort ascending". [sortedAscending] is what it is.
     */
    val sortAscending: String = "Sort ascending",
    /** The same, for a column a tap sorts largest first. */
    val sortDescending: String = "Sort descending",
    /**
     * A sortable column's header while the table is sorted by another, so that
     * a header that can be sorted says so before it is tapped.
     */
    val notSorted: String = "Not sorted",
    /**
     * What pressing a day in a calendar's schedule does, as a screen reader
     * says it: "Double-tap to show day". The day is the button's name.
     */
    val showDay: String = "Show day",
    /**
     * Moves a thing one place back along a row a screen reader reads across:
     * a document tab, a card in a row of them. [moveUp] and [moveDown] are a
     * column's. Back is left, and right to left it is right.
     */
    val moveLeft: String = "Move left",
    /** The same, one place forward: right, and right to left, left. */
    val moveRight: String = "Move right",
    /** A tab strip's "+": what a screen reader calls the button that opens another tab. */
    val newTab: String = "New tab",
    /** A document tab's ×, named for the tab it closes: "Close Timetable". */
    val closeTab: (name: String) -> String = { name -> "Close $name" },
    /**
     * What a screen reader calls the action that opens a thing's menu, the one
     * a finger held on it or a secondary click opens: a document tab's, and
     * its "+"'s.
     */
    val moreOptions: String = "More options",
    /** A stack of toasts' action, sending every one away: "Dismiss all". */
    val dismissAll: String = "Dismiss all",
    /** A stack of toasts gathered up to be sent away together: "3 notifications". */
    val toastCount: (count: Quantity) -> String =
        { count -> count.select(one = "${count.formatted} notification", other = "${count.formatted} notifications") },
    /**
     * Pull to refresh's action, for a screen reader, which cannot pull, and a
     * refresh button's label. Added for 0.5.7, at the end.
     */
    val refresh: String = "Refresh",
    /**
     * A multiple-date picker's line under its weeks, the days chosen so far:
     * "2 days chosen: Mon 14 and Tue 15 Dec". `days` is the days already
     * written as a list. Never said for none: see [noDaysChosen]. Added for
     * 0.5.11, at the end, as are the three after it.
     */
    val daysChosen: (count: Quantity, days: String) -> String = { count, days ->
        count.select(one = "${count.formatted} day chosen: $days", other = "${count.formatted} days chosen: $days")
    },
    /** Why a multiple-date picker's other days can't be chosen once it has its most: "Up to 5 days". */
    val upToDays: (count: Quantity) -> String = { count ->
        count.select(one = "Up to ${count.formatted} day", other = "Up to ${count.formatted} days")
    },
    /** The end of a list cut short to fit, as a list's last item: "Mon 14, Tue 15 and 2 more". */
    val countMore: (count: Quantity) -> String = { count -> "${count.formatted} more" },
    /**
     * The same line before any day is chosen. Its own string rather than
     * [daysChosen]'s zero, which most languages' plural forms don't have.
     */
    val noDaysChosen: String = "No days chosen",
    /**
     * A [Scrubber][io.kontour.ui.components.selection.Scrubber]'s action to
     * the start of its next labelled part. Added for 0.5.14, at the end, as is
     * the one after it.
     */
    val nextSegment: String = "Next segment",
    /** And to the start of the part it is in, or of the one before. */
    val previousSegment: String = "Previous segment",
    /**
     * Over a [Scrubber][io.kontour.ui.components.selection.Scrubber]'s
     * playhead while a drag pulled up off it moves at half speed, and said as
     * it changes. Added for 0.5.14, at the end, as are the two after it. A
     * rate, as a media player's speed button says one: the multiplication
     * sign rather than an x, so a screen reader says "times", and the number
     * as the language writes a decimal.
     */
    val halfSpeedScrubbing: String = "0.5×",
    /** The same, a little further up, at a quarter. */
    val quarterSpeedScrubbing: String = "0.25×",
    /** And further still, at the slowest. */
    val fineScrubbing: String = "0.1×",
    /**
     * The same, pulled down off it to go faster, at twice the speed, where a
     * scrubber is given faster speeds. Added for 0.5.14, at the end, as is
     * the one after it.
     */
    val doubleSpeedScrubbing: String = "2×",
    /** And further down, at four times. */
    val quadrupleSpeedScrubbing: String = "4×",
) {
    companion object {
        /**
         * Every field from [lookup], and [fallback]'s wherever it has nothing.
         *
         * The bridge to whatever an app already translates with. Each field is
         * asked for by its name — `dismiss`, `pageOfCount` — and a phrase with a
         * number in it asks for the plural form its [Quantity] takes, with
         * `%1$s`, `%2$s` for its arguments in the order the field's own
         * parameters list them:
         *
         * ```kotlin
         * // Android resources, as `docs/checks/export-strings.py` writes them.
         * val strings = Strings.from(object : StringLookup {
         *     override fun text(key: String) = resources.string("kontour_$key")
         *     override fun plural(key: String, quantity: Quantity) = resources.plural("kontour_$key", quantity.value)
         * })
         * ```
         *
         * Four keys are not field names: `stepOfCountInProgress` for a step
         * still under way, `activityOnDayNone` for a day with nothing on it,
         * `sentenceSeparator` for what joins sentences, and
         * `colourFormatName_Hex`, `colourChannel_Red` and their siblings for the
         * words an enum is shown as.
         *
         * @param lookup Where the app's translations are.
         * @param fallback What to use for a string that [lookup] has nothing
         *   for.
         */
        fun from(lookup: StringLookup, fallback: Strings = Strings()): Strings = Strings(
        dismiss = lookup.text("dismiss") ?: fallback.dismiss,
        dismissAll = lookup.text("dismissAll") ?: fallback.dismissAll,
        close = lookup.text("close") ?: fallback.close,
        back = lookup.text("back") ?: fallback.back,
        cancel = lookup.text("cancel") ?: fallback.cancel,
        confirm = lookup.text("confirm") ?: fallback.confirm,
        gotIt = lookup.text("gotIt") ?: fallback.gotIt,
        done = lookup.text("done") ?: fallback.done,
        skipTour = lookup.text("skipTour") ?: fallback.skipTour,
        expandSheet = lookup.text("expandSheet") ?: fallback.expandSheet,
        collapseSheet = lookup.text("collapseSheet") ?: fallback.collapseSheet,
        closeMenu = lookup.text("closeMenu") ?: fallback.closeMenu,
        loading = lookup.text("loading") ?: fallback.loading,
        loadingMore = lookup.text("loadingMore") ?: fallback.loadingMore,
        loadMoreFailed = lookup.text("loadMoreFailed") ?: fallback.loadMoreFailed,
        retry = lookup.text("retry") ?: fallback.retry,
        refreshing = lookup.text("refreshing") ?: fallback.refreshing,
        pullToRefresh = lookup.text("pullToRefresh") ?: fallback.pullToRefresh,
        releaseToRefresh = lookup.text("releaseToRefresh") ?: fallback.releaseToRefresh,
        refresh = lookup.text("refresh") ?: fallback.refresh,
        daysChosen = { count, days -> lookup.phrase("daysChosen", count, count.formatted, days) ?: fallback.daysChosen(count, days) },
        upToDays = { count -> lookup.phrase("upToDays", count, count.formatted) ?: fallback.upToDays(count) },
        countMore = { count -> lookup.phrase("countMore", count, count.formatted) ?: fallback.countMore(count) },
        noDaysChosen = lookup.text("noDaysChosen") ?: fallback.noDaysChosen,
        expanded = lookup.text("expanded") ?: fallback.expanded,
        collapsed = lookup.text("collapsed") ?: fallback.collapsed,
        previous = lookup.text("previous") ?: fallback.previous,
        next = lookup.text("next") ?: fallback.next,
        previousPage = lookup.text("previousPage") ?: fallback.previousPage,
        nextPage = lookup.text("nextPage") ?: fallback.nextPage,
        goToPage = lookup.text("goToPage") ?: fallback.goToPage,
        goToPageConfirm = lookup.text("goToPageConfirm") ?: fallback.goToPageConfirm,
        pageNumber = { page -> lookup.phrase("pageNumber", page, page.formatted) ?: fallback.pageNumber(page) },
        itemOfCount = { position, count -> lookup.phrase("itemOfCount", count, position.formatted, count.formatted) ?: fallback.itemOfCount(position, count) },
        pageOfCount = { page, count -> lookup.phrase("pageOfCount", count, page.formatted, count.formatted) ?: fallback.pageOfCount(page, count) },
        moveUp = lookup.text("moveUp") ?: fallback.moveUp,
        moveDown = lookup.text("moveDown") ?: fallback.moveDown,
        decrease = lookup.text("decrease") ?: fallback.decrease,
        increase = lookup.text("increase") ?: fallback.increase,
        rangeStart = lookup.text("rangeStart") ?: fallback.rangeStart,
        rangeEnd = lookup.text("rangeEnd") ?: fallback.rangeEnd,
        inRange = lookup.text("inRange") ?: fallback.inRange,
        editValue = lookup.text("editValue") ?: fallback.editValue,
        outOf = { value, count -> lookup.phrase("outOf", count, value, count.formatted) ?: fallback.outOf(value, count) },
        inProgress = lookup.text("inProgress") ?: fallback.inProgress,
        stepOfCount = { step, count, working ->
            lookup.phrase(if (working) "stepOfCountInProgress" else "stepOfCount", count, step.formatted, count.formatted)
                ?: fallback.stepOfCount(step, count, working)
        },
        new = lookup.text("new") ?: fallback.new,
        newCount = { count -> lookup.phrase("newCount", count, count.formatted) ?: fallback.newCount(count) },
        moreThan = { count -> lookup.phrase("moreThan", count, count.formatted) ?: fallback.moreThan(count) },
        cappedCount = { cap -> lookup.phrase("cappedCount", cap, cap.formatted) ?: fallback.cappedCount(cap) },
        moreCount = { count -> lookup.phrase("moreCount", count, count.formatted) ?: fallback.moreCount(count) },
        selectedCount = { count -> lookup.phrase("selectedCount", count, count.formatted) ?: fallback.selectedCount(count) },
        toastCount = { count -> lookup.phrase("toastCount", count, count.formatted) ?: fallback.toastCount(count) },
        peopleCount = { count -> lookup.phrase("peopleCount", count, count.formatted) ?: fallback.peopleCount(count) },
        unknownInitials = lookup.text("unknownInitials") ?: fallback.unknownInitials,
        tourPosition = { position, count -> lookup.phrase("tourPosition", count, position.formatted, count.formatted) ?: fallback.tourPosition(position, count) },
        sentences = lookup.text("sentenceSeparator")?.let { separator -> { parts: List<String> -> joinSentences(parts, separator) } } ?: fallback.sentences,
        search = lookup.text("search") ?: fallback.search,
        clearSearch = lookup.text("clearSearch") ?: fallback.clearSearch,
        select = lookup.text("select") ?: fallback.select,
        noMatches = lookup.text("noMatches") ?: fallback.noMatches,
        showPassword = lookup.text("showPassword") ?: fallback.showPassword,
        hidePassword = lookup.text("hidePassword") ?: fallback.hidePassword,
        commandPalettePlaceholder = lookup.text("commandPalettePlaceholder") ?: fallback.commandPalettePlaceholder,
        noMatchingCommands = lookup.text("noMatchingCommands") ?: fallback.noMatchingCommands,
        copy = lookup.text("copy") ?: fallback.copy,
        cut = lookup.text("cut") ?: fallback.cut,
        paste = lookup.text("paste") ?: fallback.paste,
        selectAll = lookup.text("selectAll") ?: fallback.selectAll,
        colourArea = lookup.text("colourArea") ?: fallback.colourArea,
        colourHue = lookup.text("colourHue") ?: fallback.colourHue,
        colourOpacity = lookup.text("colourOpacity") ?: fallback.colourOpacity,
        colourFormat = lookup.text("colourFormat") ?: fallback.colourFormat,
        colourFormatName = { format -> lookup.text("colourFormatName_${format.name}") ?: fallback.colourFormatName(format) },
        colourChannel = { channel -> lookup.text("colourChannel_${channel.name}") ?: fallback.colourChannel(channel) },
        colourChannelName = { channel -> lookup.text("colourChannelName_${channel.name}") ?: fallback.colourChannelName(channel) },
        colourSpectrum = lookup.text("colourSpectrum") ?: fallback.colourSpectrum,
        colourPalette = lookup.text("colourPalette") ?: fallback.colourPalette,
        hour = lookup.text("hour") ?: fallback.hour,
        minute = lookup.text("minute") ?: fallback.minute,
        dayPeriod = lookup.text("dayPeriod") ?: fallback.dayPeriod,
        month = lookup.text("month") ?: fallback.month,
        year = lookup.text("year") ?: fallback.year,
        previousMonth = lookup.text("previousMonth") ?: fallback.previousMonth,
        nextMonth = lookup.text("nextMonth") ?: fallback.nextMonth,
        nextSegment = lookup.text("nextSegment") ?: fallback.nextSegment,
        previousSegment = lookup.text("previousSegment") ?: fallback.previousSegment,
        halfSpeedScrubbing = lookup.text("halfSpeedScrubbing") ?: fallback.halfSpeedScrubbing,
        quarterSpeedScrubbing = lookup.text("quarterSpeedScrubbing") ?: fallback.quarterSpeedScrubbing,
        fineScrubbing = lookup.text("fineScrubbing") ?: fallback.fineScrubbing,
        doubleSpeedScrubbing = lookup.text("doubleSpeedScrubbing") ?: fallback.doubleSpeedScrubbing,
        quadrupleSpeedScrubbing = lookup.text("quadrupleSpeedScrubbing") ?: fallback.quadrupleSpeedScrubbing,
        returnToToday = lookup.text("returnToToday") ?: fallback.returnToToday,
        now = lookup.text("now") ?: fallback.now,
        zoomIn = lookup.text("zoomIn") ?: fallback.zoomIn,
        zoomOut = lookup.text("zoomOut") ?: fallback.zoomOut,
        threeDays = lookup.text("threeDays") ?: fallback.threeDays,
        previousDays = lookup.text("previousDays") ?: fallback.previousDays,
        nextDays = lookup.text("nextDays") ?: fallback.nextDays,
        chooseView = lookup.text("chooseView") ?: fallback.chooseView,
        schedule = lookup.text("schedule") ?: fallback.schedule,
        nothingPlanned = lookup.text("nothingPlanned") ?: fallback.nothingPlanned,
        endDayOffset = { days -> lookup.phrase("endDayOffset", days, days.formatted) ?: fallback.endDayOffset(days) },
        endDaysLater = { time, days -> lookup.phrase("endDaysLater", days, time, days.formatted) ?: fallback.endDaysLater(time, days) },
        untilTime = { time -> lookup.phrase("untilTime", null, time) ?: fallback.untilTime(time) },
        time = lookup.text("time") ?: fallback.time,
        chooseMonthAndYear = lookup.text("chooseMonthAndYear") ?: fallback.chooseMonthAndYear,
        resizePanes = lookup.text("resizePanes") ?: fallback.resizePanes,
        navigation = lookup.text("navigation") ?: fallback.navigation,
        closeNavigation = lookup.text("closeNavigation") ?: fallback.closeNavigation,
        expandNavigation = lookup.text("expandNavigation") ?: fallback.expandNavigation,
        collapseNavigation = lookup.text("collapseNavigation") ?: fallback.collapseNavigation,
        sortedAscending = lookup.text("sortedAscending") ?: fallback.sortedAscending,
        sortedDescending = lookup.text("sortedDescending") ?: fallback.sortedDescending,
        selectRow = lookup.text("selectRow") ?: fallback.selectRow,
        activityLess = lookup.text("activityLess") ?: fallback.activityLess,
        activityMore = lookup.text("activityMore") ?: fallback.activityMore,
        activityOnDay = { count, date ->
            (if (count.value == 0L) lookup.phrase("activityOnDayNone", count, date) else null)
                ?: lookup.phrase("activityOnDay", count, count.formatted, date)
                ?: fallback.activityOnDay(count, date)
        },
        weekOf = { date -> lookup.phrase("weekOf", null, date) ?: fallback.weekOf(date) },
        sectionIndex = lookup.text("sectionIndex") ?: fallback.sectionIndex,
        otherSection = lookup.text("otherSection") ?: fallback.otherSection,
        nextSection = lookup.text("nextSection") ?: fallback.nextSection,
        previousSection = lookup.text("previousSection") ?: fallback.previousSection,
        more = lookup.text("more") ?: fallback.more,
        show = lookup.text("show") ?: fallback.show,
        hide = lookup.text("hide") ?: fallback.hide,
        pickUp = lookup.text("pickUp") ?: fallback.pickUp,
        moveTo = { target -> lookup.phrase("moveTo", null, target) ?: fallback.moveTo(target) },
        dragPickedUp = { item -> lookup.phrase("dragPickedUp", null, item) ?: fallback.dragPickedUp(item) },
        dragPosition = { target, position -> lookup.phrase("dragPosition", null, target, position) ?: fallback.dragPosition(target, position) },
        dragDropped = { item, target -> lookup.phrase("dragDropped", null, item, target) ?: fallback.dragDropped(item, target) },
        dragCancelled = { item -> lookup.phrase("dragCancelled", null, item) ?: fallback.dragCancelled(item) },
        dragRefused = { target -> lookup.phrase("dragRefused", null, target) ?: fallback.dragRefused(target) },
        rowPickedUp = { position -> lookup.phrase("rowPickedUp", null, position) ?: fallback.rowPickedUp(position) },
        rowPutDown = { position -> lookup.phrase("rowPutDown", null, position) ?: fallback.rowPutDown(position) },
        rowPutBack = { position -> lookup.phrase("rowPutBack", null, position) ?: fallback.rowPutBack(position) },
        chooseFile = lookup.text("chooseFile") ?: fallback.chooseFile,
        chooseFiles = lookup.text("chooseFiles") ?: fallback.chooseFiles,
        noFileChosen = lookup.text("noFileChosen") ?: fallback.noFileChosen,
        fileCount = { count -> lookup.phrase("fileCount", count, count.formatted) ?: fallback.fileCount(count) },
        fileBytes = { count -> lookup.phrase("fileBytes", count, count.formatted) ?: fallback.fileBytes(count) },
        fileSize = { amount, unit -> lookup.phrase("fileSize", null, amount, unit) ?: fallback.fileSize(amount, unit) },
        kilobytes = lookup.text("kilobytes") ?: fallback.kilobytes,
        megabytes = lookup.text("megabytes") ?: fallback.megabytes,
        gigabytes = lookup.text("gigabytes") ?: fallback.gigabytes,
        removeFile = { name -> lookup.phrase("removeFile", null, name) ?: fallback.removeFile(name) },
        dropFileHere = lookup.text("dropFileHere") ?: fallback.dropFileHere,
        dropFilesHere = lookup.text("dropFilesHere") ?: fallback.dropFilesHere,
        selectOther = lookup.text("selectOther") ?: fallback.selectOther,
        selectOtherHint = lookup.text("selectOtherHint") ?: fallback.selectOtherHint,
        images = lookup.text("images") ?: fallback.images,
        day = lookup.text("day") ?: fallback.day,
        week = lookup.text("week") ?: fallback.week,
        previousDay = lookup.text("previousDay") ?: fallback.previousDay,
        nextDay = lookup.text("nextDay") ?: fallback.nextDay,
        previousWeek = lookup.text("previousWeek") ?: fallback.previousWeek,
        nextWeek = lookup.text("nextWeek") ?: fallback.nextWeek,
        previousYear = lookup.text("previousYear") ?: fallback.previousYear,
        nextYear = lookup.text("nextYear") ?: fallback.nextYear,
        allDay = lookup.text("allDay") ?: fallback.allDay,
        timeRange = { start, end -> lookup.phrase("timeRange", null, start, end) ?: fallback.timeRange(start, end) },
        eventCount = { count -> lookup.phrase("eventCount", count, count.formatted) ?: fallback.eventCount(count) },
        moreEvents = { count -> lookup.phrase("moreEvents", count, count.formatted) ?: fallback.moreEvents(count) },
        newEvent = lookup.text("newEvent") ?: fallback.newEvent,
        moveEarlier = lookup.text("moveEarlier") ?: fallback.moveEarlier,
        moveLater = lookup.text("moveLater") ?: fallback.moveLater,
        moveToPreviousDay = lookup.text("moveToPreviousDay") ?: fallback.moveToPreviousDay,
        moveToNextDay = lookup.text("moveToNextDay") ?: fallback.moveToNextDay,
        makeLonger = lookup.text("makeLonger") ?: fallback.makeLonger,
        makeShorter = lookup.text("makeShorter") ?: fallback.makeShorter,
        adjustTime = lookup.text("adjustTime") ?: fallback.adjustTime,
        deleteEvent = lookup.text("deleteEvent") ?: fallback.deleteEvent,
        eventMoved = { event, time -> lookup.phrase("eventMoved", null, event, time) ?: fallback.eventMoved(event, time) },
        eventDeleted = { event -> lookup.phrase("eventDeleted", null, event) ?: fallback.eventDeleted(event) },
        labelledValue = { label, value -> lookup.phrase("labelledValue", null, label, value) ?: fallback.labelledValue(label, value) },
        selectAllRows = lookup.text("selectAllRows") ?: fallback.selectAllRows,
        sortAscending = lookup.text("sortAscending") ?: fallback.sortAscending,
        sortDescending = lookup.text("sortDescending") ?: fallback.sortDescending,
        notSorted = lookup.text("notSorted") ?: fallback.notSorted,
        showDay = lookup.text("showDay") ?: fallback.showDay,
        moveLeft = lookup.text("moveLeft") ?: fallback.moveLeft,
        moveRight = lookup.text("moveRight") ?: fallback.moveRight,
        newTab = lookup.text("newTab") ?: fallback.newTab,
        closeTab = { name -> lookup.phrase("closeTab", null, name) ?: fallback.closeTab(name) },
        moreOptions = lookup.text("moreOptions") ?: fallback.moreOptions,
        )
    }
}

/**
 * Where [Strings.from] gets its words: an app's own resources, through whatever
 * reads them — Android's, Compose Multiplatform's, moko's, a map in a test.
 */
fun interface StringLookup {
    /**
     * The translation of [key], or `null` to keep the English.
     *
     * @param key The name of the string's field, "dismiss".
     */
    fun text(key: String): String?

    /**
     * The translation of [key] in the form [quantity] takes, or `null` to use
     * [text]. Android's `getQuantityString` and Compose's `pluralStringResource`
     * choose by the number itself — `quantity.value` — and a lookup keyed by
     * category has `quantity.category`.
     *
     * @param key The name of the string's field, "selectedCount".
     * @param quantity The number that the form has to agree with.
     */
    fun plural(key: String, quantity: Quantity): String? = null
}

/**
 * [key]'s translation, in [quantity]'s plural form where it has one, filled with
 * [arguments] — `%1$s` and the rest, never through a platform formatter that
 * would write the numbers in its own locale's digits.
 *
 * What [Strings.from] reads every phrase with, and public so that a module with
 * words of its own — the charts' `ChartStrings` — reads its phrases the same
 * way from the same lookup.
 *
 * @param key The name of the string's field, "pageOfCount".
 * @param quantity The number that the form has to agree with, or null for a
 *   phrase with none.
 * @param arguments What goes in the phrase's gaps, in order, written as the
 *   reader should see it.
 */
fun StringLookup.phrase(key: String, quantity: Quantity?, vararg arguments: String): String? =
    (quantity?.let { plural(key, it) } ?: text(key))?.let { fillArguments(it, arguments) }

/**
 * `%1$s`, `%2$s` — and plain `%s` and `%d`, taken in order — replaced by
 * [arguments]; `%%` is a percent sign. The subset of `String.format` a
 * translated resource uses, without the platform formatter that would
 * re-write the numbers in its own locale's digits.
 */
internal fun fillArguments(template: String, arguments: Array<out String>): String = buildString {
    var next = 0
    var index = 0
    while (index < template.length) {
        val char = template[index]
        if (char != '%' || index + 1 >= template.length) {
            append(char)
            index++
            continue
        }
        val following = template[index + 1]
        when {
            following == '%' -> {
                append('%')
                index += 2
            }
            following == 's' || following == 'd' -> {
                append(arguments.getOrElse(next++) { "" })
                index += 2
            }
            following.isDigit() -> {
                var end = index + 1
                while (end < template.length && template[end].isDigit()) end++
                if (end + 1 < template.length && template[end] == '$' && (template[end + 1] == 's' || template[end + 1] == 'd')) {
                    val position = template.substring(index + 1, end).toInt() - 1
                    append(arguments.getOrElse(position) { "" })
                    index = end + 2
                } else {
                    append(char)
                    index++
                }
            }
            else -> {
                append(char)
                index++
            }
        }
    }
}

/** What a sentence can already end with, in any of the scripts an app may be in. */
private const val SentenceEnds = ".!?\u2026\u3002\uFF61\uFF01\uFF1F\u061F\u06D4\u0964\u0965\u0589\u17D4\u104B\u1362"

/**
 * What can come after that and still be the end of it: a quotation mark, a bracket,
 * and the marks nobody sees that keep words of another direction to themselves.
 */
private const val SentenceClosers = "\"'\u201D\u2019\u00BB\u203A)]}\u300D\u300F\uFF09\u3011\u300B\u3009\u200E\u200F\u202C\u2069"

/**
 * [parts] with [separator] between them, but for its full stop after a part that has
 * one of its own: a tooltip's title is an app's words, and "Saved.. 3 stops" is read
 * out as it is written. The space after it stays.
 *
 * What [Strings.sentences] is made of, and public for an app that writes that itself.
 *
 * ```kotlin
 * joinSentences(listOf("Saved.", "3 stops"), ". ") // "Saved. 3 stops"
 * ```
 *
 * @param parts The sentences, in order, each with a full stop of its own or without.
 * @param separator What goes between two of them, `". "` in English and `"。"` in
 *   Japanese.
 */
fun joinSentences(parts: List<String>, separator: String): String = buildString {
    val space = separator.substring(separator.trimEnd().length)
    parts.forEachIndexed { index, part ->
        val ended = part.trimEnd()
        val end = ended.lastOrNull { it !in SentenceClosers && !it.isWhitespace() }
        when {
            index == parts.lastIndex -> append(part)
            // "Saved.3" is one word where the separator has no space of its own.
            end != null && end in SentenceEnds -> append(ended).append(if (space.isEmpty() && end in ".!?") " " else space)
            else -> append(part).append(separator)
        }
    }
}

/**
 * These strings with every word passed through [transform] — the phrases' too,
 * after they are filled in. What a pseudo-locale is made of.
 */
internal fun Strings.mapped(transform: (String) -> String): Strings = Strings(
    dismiss = transform(dismiss),
    dismissAll = transform(dismissAll),
    close = transform(close),
    back = transform(back),
    cancel = transform(cancel),
    confirm = transform(confirm),
    gotIt = transform(gotIt),
    done = transform(done),
    skipTour = transform(skipTour),
    expandSheet = transform(expandSheet),
    collapseSheet = transform(collapseSheet),
    closeMenu = transform(closeMenu),
    loading = transform(loading),
    loadingMore = transform(loadingMore),
    loadMoreFailed = transform(loadMoreFailed),
    retry = transform(retry),
    refreshing = transform(refreshing),
    pullToRefresh = transform(pullToRefresh),
    releaseToRefresh = transform(releaseToRefresh),
    refresh = transform(refresh),
    daysChosen = { a0, a1 -> transform(daysChosen(a0, a1)) },
    upToDays = { a0 -> transform(upToDays(a0)) },
    countMore = { a0 -> transform(countMore(a0)) },
    noDaysChosen = transform(noDaysChosen),
    expanded = transform(expanded),
    collapsed = transform(collapsed),
    previous = transform(previous),
    next = transform(next),
    previousPage = transform(previousPage),
    nextPage = transform(nextPage),
    goToPage = transform(goToPage),
    goToPageConfirm = transform(goToPageConfirm),
    pageNumber = { a0 -> transform(pageNumber(a0)) },
    itemOfCount = { a0, a1 -> transform(itemOfCount(a0, a1)) },
    pageOfCount = { a0, a1 -> transform(pageOfCount(a0, a1)) },
    moveUp = transform(moveUp),
    moveDown = transform(moveDown),
    decrease = transform(decrease),
    increase = transform(increase),
    rangeStart = transform(rangeStart),
    rangeEnd = transform(rangeEnd),
    inRange = transform(inRange),
    editValue = transform(editValue),
    outOf = { a0, a1 -> transform(outOf(a0, a1)) },
    inProgress = transform(inProgress),
    stepOfCount = { a0, a1, a2 -> transform(stepOfCount(a0, a1, a2)) },
    new = transform(new),
    newCount = { a0 -> transform(newCount(a0)) },
    moreThan = { a0 -> transform(moreThan(a0)) },
    cappedCount = { a0 -> transform(cappedCount(a0)) },
    moreCount = { a0 -> transform(moreCount(a0)) },
    selectedCount = { a0 -> transform(selectedCount(a0)) },
    toastCount = { a0 -> transform(toastCount(a0)) },
    peopleCount = { a0 -> transform(peopleCount(a0)) },
    unknownInitials = transform(unknownInitials),
    tourPosition = { a0, a1 -> transform(tourPosition(a0, a1)) },
    sentences = { parts -> transform(sentences(parts)) },
    search = transform(search),
    clearSearch = transform(clearSearch),
    select = transform(select),
    noMatches = transform(noMatches),
    showPassword = transform(showPassword),
    hidePassword = transform(hidePassword),
    commandPalettePlaceholder = transform(commandPalettePlaceholder),
    noMatchingCommands = transform(noMatchingCommands),
    copy = transform(copy),
    cut = transform(cut),
    paste = transform(paste),
    selectAll = transform(selectAll),
    colourArea = transform(colourArea),
    colourHue = transform(colourHue),
    colourOpacity = transform(colourOpacity),
    colourFormat = transform(colourFormat),
    colourFormatName = { a0 -> transform(colourFormatName(a0)) },
    colourChannel = { a0 -> transform(colourChannel(a0)) },
    colourChannelName = { a0 -> transform(colourChannelName(a0)) },
    colourSpectrum = transform(colourSpectrum),
    colourPalette = transform(colourPalette),
    hour = transform(hour),
    minute = transform(minute),
    dayPeriod = transform(dayPeriod),
    month = transform(month),
    year = transform(year),
    previousMonth = transform(previousMonth),
    nextMonth = transform(nextMonth),
    nextSegment = transform(nextSegment),
    previousSegment = transform(previousSegment),
    halfSpeedScrubbing = transform(halfSpeedScrubbing),
    quarterSpeedScrubbing = transform(quarterSpeedScrubbing),
    fineScrubbing = transform(fineScrubbing),
    doubleSpeedScrubbing = transform(doubleSpeedScrubbing),
    quadrupleSpeedScrubbing = transform(quadrupleSpeedScrubbing),
    returnToToday = transform(returnToToday),
    now = transform(now),
    zoomIn = transform(zoomIn),
    zoomOut = transform(zoomOut),
    threeDays = transform(threeDays),
    previousDays = transform(previousDays),
    nextDays = transform(nextDays),
    chooseView = transform(chooseView),
    schedule = transform(schedule),
    nothingPlanned = transform(nothingPlanned),
    endDayOffset = { a0 -> transform(endDayOffset(a0)) },
    endDaysLater = { a0, a1 -> transform(endDaysLater(a0, a1)) },
    untilTime = { a0 -> transform(untilTime(a0)) },
    time = transform(time),
    chooseMonthAndYear = transform(chooseMonthAndYear),
    resizePanes = transform(resizePanes),
    navigation = transform(navigation),
    closeNavigation = transform(closeNavigation),
    expandNavigation = transform(expandNavigation),
    collapseNavigation = transform(collapseNavigation),
    sortedAscending = transform(sortedAscending),
    sortedDescending = transform(sortedDescending),
    selectRow = transform(selectRow),
    activityLess = transform(activityLess),
    activityMore = transform(activityMore),
    activityOnDay = { a0, a1 -> transform(activityOnDay(a0, a1)) },
    weekOf = { a0 -> transform(weekOf(a0)) },
    sectionIndex = transform(sectionIndex),
    otherSection = transform(otherSection),
    nextSection = transform(nextSection),
    previousSection = transform(previousSection),
    more = transform(more),
    show = transform(show),
    hide = transform(hide),
    pickUp = transform(pickUp),
    moveTo = { a0 -> transform(moveTo(a0)) },
    dragPickedUp = { a0 -> transform(dragPickedUp(a0)) },
    dragPosition = { a0, a1 -> transform(dragPosition(a0, a1)) },
    dragDropped = { a0, a1 -> transform(dragDropped(a0, a1)) },
    dragCancelled = { a0 -> transform(dragCancelled(a0)) },
    dragRefused = { a0 -> transform(dragRefused(a0)) },
    rowPickedUp = { a0 -> transform(rowPickedUp(a0)) },
    rowPutDown = { a0 -> transform(rowPutDown(a0)) },
    rowPutBack = { a0 -> transform(rowPutBack(a0)) },
    chooseFile = transform(chooseFile),
    chooseFiles = transform(chooseFiles),
    noFileChosen = transform(noFileChosen),
    fileCount = { a0 -> transform(fileCount(a0)) },
    fileBytes = { a0 -> transform(fileBytes(a0)) },
    fileSize = { a0, a1 -> transform(fileSize(a0, a1)) },
    kilobytes = transform(kilobytes),
    megabytes = transform(megabytes),
    gigabytes = transform(gigabytes),
    removeFile = { a0 -> transform(removeFile(a0)) },
    dropFileHere = transform(dropFileHere),
    dropFilesHere = transform(dropFilesHere),
    selectOther = transform(selectOther),
    selectOtherHint = transform(selectOtherHint),
    images = transform(images),
    day = transform(day),
    week = transform(week),
    previousDay = transform(previousDay),
    nextDay = transform(nextDay),
    previousWeek = transform(previousWeek),
    nextWeek = transform(nextWeek),
    previousYear = transform(previousYear),
    nextYear = transform(nextYear),
    allDay = transform(allDay),
    timeRange = { a0, a1 -> transform(timeRange(a0, a1)) },
    eventCount = { a0 -> transform(eventCount(a0)) },
    moreEvents = { a0 -> transform(moreEvents(a0)) },
    newEvent = transform(newEvent),
    moveEarlier = transform(moveEarlier),
    moveLater = transform(moveLater),
    moveToPreviousDay = transform(moveToPreviousDay),
    moveToNextDay = transform(moveToNextDay),
    makeLonger = transform(makeLonger),
    makeShorter = transform(makeShorter),
    adjustTime = transform(adjustTime),
    deleteEvent = transform(deleteEvent),
    eventMoved = { a0, a1 -> transform(eventMoved(a0, a1)) },
    eventDeleted = { a0 -> transform(eventDeleted(a0)) },
    labelledValue = { a0, a1 -> transform(labelledValue(a0, a1)) },
    selectAllRows = transform(selectAllRows),
    sortAscending = transform(sortAscending),
    sortDescending = transform(sortDescending),
    notSorted = transform(notSorted),
    showDay = transform(showDay),
    moveLeft = transform(moveLeft),
    moveRight = transform(moveRight),
    newTab = transform(newTab),
    closeTab = { a0 -> transform(closeTab(a0)) },
    moreOptions = transform(moreOptions),
)
