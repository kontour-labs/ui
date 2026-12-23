import type { LocalDate } from '@kontour-labs/ui';
import type { Specimen } from '../../specimen.ts';

const chosen: LocalDate = { year: 2026, month: 6, day: 18 };
const chosenName = 'Thursday, 18 June 2026';

/** Its days are its controls, and the one chosen stands for the rest. */
const calendar = (name: string, accessibleName = chosenName, props: Record<string, unknown> = {}): Specimen => ({
	name,
	slug: name.toLowerCase(),
	draw: name,
	props,
	role: 'gridcell',
	accessibleName,
	reportsDisabled: true,
});

export const datetime: Specimen[] = [
	calendar('CalendarMonth'),
	calendar('DatePicker'),
	// Over the end of a week, so that both ends of the band are seen, and it going on.
	calendar('DateRangePicker', `${chosenName}, Range start`),
	// Two beside each other and one apart: two circles, and no band.
	calendar('MultiDatePicker'),
	{
		name: 'DateField',
		slug: 'datefield',
		draw: 'DateField',
		props: { value: chosen },
		role: 'button',
		accessibleName: 'Post date 18 Jun 2026',
		reportsDisabled: true,
		minimumTarget: true,
	},
	calendar('DateTimePicker'),
	{
		name: 'DateTimeField',
		slug: 'datetimefield',
		draw: 'DateTimeField',
		role: 'button',
		accessibleName: 'Publish at 18 Jun 2026, 8:31 am',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'TimePicker',
		slug: 'timepicker',
		draw: 'TimePicker',
		role: 'spinbutton',
		accessibleName: 'Hour',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'WheelPicker',
		slug: 'wheelpicker',
		draw: 'WheelPicker',
		role: 'spinbutton',
		accessibleName: 'Platform',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'TimeField',
		slug: 'timefield',
		draw: 'TimeField',
		role: 'button',
		accessibleName: 'Departure 8:31 am',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{ name: 'ActivityCalendar', slug: 'activitycalendar', draw: 'ActivityCalendar', role: null },
	{ name: 'RelativeTimeText', slug: 'relativetimetext', draw: 'RelativeTimeText', role: null },
	{
		name: 'EventCalendar',
		slug: 'eventcalendar',
		draw: 'EventCalendar',
		role: 'button',
		// A day with nothing on it stands for the rest.
		accessibleName: 'Monday, 28 September 2026',
		reportsDisabled: true,
	},
];
