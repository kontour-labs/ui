import { IconMap, IconPlane, IconUser } from '@tabler/icons-svelte-runes';
import { allDayEvent, plusDays, type CalendarEvent, type LocalDate, type LocalDateTime } from '@kontour-labs/ui';

/** The day the calendar's demo is on, and its specimen: the pictures are of it. */
export const today: LocalDate = { year: 2026, month: 10, day: 14 };
export const now: LocalDateTime = { ...today, hour: 11, minute: 20 };

const at = (days: number, hour: number, minute = 0): LocalDateTime => ({ ...plusDays(today, days), hour, minute });

export const events: readonly CalendarEvent[] = [
	{ id: 1, title: 'Stand-up', start: at(0, 9), end: at(0, 9, 15) },
	{ id: 2, title: 'Design review', start: at(0, 9), end: at(0, 10, 30), tone: 'info', location: 'Room 4' },
	{ id: 3, title: 'Planning (tentative)', start: at(0, 10), end: at(0, 11), pattern: 'diagonal' },
	{ id: 4, title: 'Lunch with Sam', start: at(0, 12), end: at(0, 13), tone: 'success', icon: IconUser },
	{ id: 5, title: 'Gym', start: at(0, 18), end: at(0, 19), tone: 'neutral' },
	allDayEvent({ id: 6, title: 'Perth trip', startDate: plusDays(today, -1), endDate: plusDays(today, 2), tone: 'warning', icon: IconMap }),
	{ id: 7, title: 'Dentist', start: at(1, 15, 30), end: at(1, 16), tone: 'danger' },
	{ id: 8, title: 'Stand-up', start: at(1, 9), end: at(1, 9, 15) },
	allDayEvent({ id: 9, title: 'Release', startDate: plusDays(today, 6), endDate: plusDays(today, 6), tone: 'accent' }),
	{ id: 10, title: 'Flight to Sydney', start: at(7, 22), end: at(8, 6), tone: 'info', icon: IconPlane },
	{ id: 11, title: 'Retro', start: at(-2, 14), end: at(-2, 15) },
	allDayEvent({ id: 12, title: 'Public holiday', startDate: plusDays(today, 12), endDate: plusDays(today, 12), tone: 'warning', editable: false, pattern: 'dots' }),
];
