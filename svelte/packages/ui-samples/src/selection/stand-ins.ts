import { IconArrowsRightLeft, IconBolt, IconWalk } from '@tabler/icons-svelte-runes';
import { colourFromHex } from '@kontour-labs/ui';

// What the selection examples have of an app's own.

/** The ways of choosing between trips. */
export const modes = [
	{ id: 'fastest', name: 'Fastest', explanation: 'Shortest total travel time', icon: IconBolt },
	{ id: 'fewestChanges', name: 'Fewest changes', explanation: 'Fewer transfers, possibly slower', icon: IconArrowsRightLeft },
	{ id: 'leastWalking', name: 'Least walking', explanation: 'Shortest distance on foot', icon: IconWalk },
];

export const openTheme = () => {};

/** A ride, in seconds from its start. */
export const ride = {
	seconds: 2_700,
	legs: [
		{ name: 'Climb', start: 0, end: 1_100, colour: 'warning.solid' },
		{ name: 'Descent', start: 1_100, end: 1_900, colour: 'success.solid' },
		{ name: 'Flat', start: 1_900, end: 2_700, colour: 'info.solid' },
	] as const,
	kilometreMarks: [300, 640, 1_000, 1_250, 1_480, 1_720, 2_050, 2_400],
};

export const clock = (seconds: number) => `${Math.floor(seconds / 60)}:${String(Math.floor(seconds % 60)).padStart(2, '0')}`;

export const colour = '#3355AA';
export const fallback = colourFromHex('000')!;
