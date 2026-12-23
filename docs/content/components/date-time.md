# Date and time

| | For | Instead of |
|---|---|---|
| [`ActivityCalendar`](activity-calendar.md) | A year of activity, a shade a day | A chart, when the shape of each day matters |
| [`EventCalendar`](event-calendar.md) | Events in a day's or week's hours, a month of boxes, or a year | A list, when there are only a few and their order is what matters |
| [`CalendarMonth`](calendar-month.md) | Building your own picker | A picker, unless you need the grid |
| [`DatePicker`](date-picker.md) | One date | — |
| [`DateRangePicker`](date-range-picker.md) | A start and an end | Two `DatePicker`s |
| [`MultiDatePicker`](multi-date-picker.md) | Several separate days, any of which suits; `MultiDateField` for a form | A `DateRangePicker`, whose neighbouring days read as a stay |
| [`TimePicker`](time-picker.md) | An hour and a minute | — |
| [`DateTimePicker`](date-time-picker.md) | A day and a time, as one value | A `DatePicker` and a `TimePicker` kept in step by hand |
| [`TimeField`](time-field.md) | The tappable field that opens a time picker | — |
| [`DateField`](date-field.md) | The tappable field that opens a date picker; `DateTimeField` for both, and `FieldPicker` for where any of them opens its picker | A read-only text field with a calendar button |
| [`WheelPicker`](wheel-picker.md) | Any list of values, as a drum | A `Select`, in a form |
| [`RelativeTimeText`](relative-time-text.md) | A self-updating "in 4 min" | A formatted timestamp |
| [`LocaleFormats`](locale-formats.md) | Numbers, dates, clocks and plurals, app-wide | Per-call-site formatting |

<!--svelte-->
In Svelte a date is a plain object and not JavaScript's `Date`, which is a moment: the
same `Date` is Friday in Perth and Thursday in London, so a page drawn on a server and
again in a browser could disagree about the day.

| | |
|---|---|
| `LocalDate` | `{ year: 2026, month: 6, day: 5 }`, with months counted from 1 |
| `LocalTime` | `{ hour: 14, minute: 5 }`, on a 24-hour clock whatever is shown |
| `LocalDateTime` | Both at once: `{ year: 2026, month: 6, day: 5, hour: 14, minute: 5 }` |

A `Temporal.PlainDate`, `PlainTime` or `PlainDateTime` has the same properties, so it can
be passed as it is. What a picker gives back is always a plain object, which goes through
JSON and a `load` function unchanged.

`currentDate()`, `currentTime()` and `currentDateTime()` read the device's clock. On a
server that is the server's clock, which may be on another day than the reader's. For a
page drawn on one, pass a `today` that the request gives you, or leave it out until the
page is in the browser.

`compareDates`, `sameDate`, `plusDays` and `dayOfWeek` do the usual sums. `isoDate` writes
`2026-06-05` and `parseIsoDate` reads it. With a `name`, the pickers and the fields send
their value in a form the same way: `2026-06-05`, `14:05` or `2026-06-05T14:05`. Name the
field and not the picker it opens, which is drawn in the `OverlayHost` and not in the form.
<!--/svelte-->
