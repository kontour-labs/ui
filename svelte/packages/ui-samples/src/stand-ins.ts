/**
 * What the examples lean on that an app has of its own. An example imports one with
 * `// not shown` after it, and the page then has the call without where it came from.
 */
export const plan = () => {};
export const remove = () => {};
export const open = (_name: string) => {};
export const share = (_name: string) => {};
export const save = async () => {};

export const openService = (_service: Service) => {};

export interface Service {
	route: string;
	destination: string;
	time: string;
}

export const services: Service[] = [
	{ route: '950', destination: 'Elizabeth Quay', time: '08:04' },
	{ route: 'T1', destination: 'Fremantle', time: '08:09' },
	{ route: '103', destination: 'Joondalup', time: '08:15' },
];

/** What was counted on each day, by its date. */
export const tripsByDay: Record<string, number> = { '2026-05-29': 2, '2026-06-01': 6, '2026-06-04': 12 };
export const publicHolidays = ['2026-06-01'];
export const flights: Record<string, string> = { '2026-05-29': 'Flight to Broome' };
