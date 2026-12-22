import type { Tone } from '@kontour-labs/ui';

/** Compose's Transit app's board, and its stops. */
export interface Departure {
	route: string;
	towards: string;
	mode: 'train' | 'bus';
	platform: string;
	minutes: number;
	/** Minutes late, or `null` for one that isn't coming. */
	late: number | null;
}

const board: [string, string, Departure['mode'], string, number, number | null][] = [
	['JDP', 'Joondalup', 'train', '1', 2, 0],
	['950', 'Elizabeth Quay', 'bus', 'Stand C', 4, 3],
	['MAN', 'Mandurah', 'train', '2', 6, 0],
	['Blue CAT', 'Northbridge', 'bus', 'Stand A', 7, 0],
	['JDP', 'Clarkson', 'train', '1', 12, 0],
	['960', 'Mirrabooka', 'bus', 'Stand D', 14, null],
	['MAN', 'Cockburn Central', 'train', '2', 16, 2],
	['935', 'Kings Park', 'bus', 'Stand B', 19, 0],
	['JDP', 'Yanchep', 'train', '1', 22, 0],
	['910', 'Fremantle', 'bus', 'Stand C', 25, 0],
	['MAN', 'Mandurah', 'train', '2', 26, 0],
	['Red CAT', 'East Perth', 'bus', 'Stand A', 28, 0],
];

export const departures: readonly Departure[] = board.map(([route, towards, mode, platform, minutes, late]) => ({ route, towards, mode, platform, minutes, late }));

export const running = ({ late }: Departure): { label: string; tone: Tone } =>
	late === null ? { label: 'Cancelled', tone: 'danger' } : late ? { label: `${late} min late`, tone: 'warning' } : { label: 'On time', tone: 'success' };

export const stops: readonly string[] = [
	'Armadale', 'Beaconsfield', 'Bull Creek', 'Butler', 'Claremont', 'Clarkson', 'Cockburn Central', 'Cottesloe', 'Edgewater',
	'Elizabeth Quay', 'Fremantle', 'Glendalough', 'Joondalup', 'Leederville', 'Mandurah', 'Midland', 'Perth Underground',
	'Rockingham', 'Stirling', 'Subiaco', 'Warwick', 'Wellard', 'Whitfords', 'Yanchep',
];
