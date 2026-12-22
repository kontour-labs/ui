import { IconBell, IconCalendar, IconHome, IconMap, IconPin, IconSearch, IconStar, IconTicket, IconUser } from '@tabler/icons-svelte-runes';

/** The destinations the demos draw. Nine, because a rail's overflow is only shown by more than it is tall. */
export const all: { key: string; label: string; icon: typeof IconHome; badge?: number }[] = [
	{ key: 'home', label: 'Home', icon: IconHome },
	{ key: 'map', label: 'Map', icon: IconMap },
	{ key: 'plan', label: 'Plan', icon: IconCalendar, badge: 2 },
	{ key: 'profile', label: 'Profile', icon: IconUser },
	{ key: 'nearby', label: 'Nearby', icon: IconPin },
	{ key: 'search', label: 'Search', icon: IconSearch },
	{ key: 'alerts', label: 'Alerts', icon: IconBell },
	{ key: 'saved', label: 'Saved', icon: IconStar },
	{ key: 'tickets', label: 'Tickets', icon: IconTicket },
];

/** What dragging the marker does, in words. */
export const drags = { 'Choose on lift': 'selectOnRelease', 'Choose while dragging': 'selectWhileDragging', Off: 'off' } as const;
