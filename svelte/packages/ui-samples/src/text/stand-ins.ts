// What the text editing examples have of an app's own.

export const plan = () => {};
export const openStop = (_name: string) => {};
export const upload = async (_name: string, _bytes: Uint8Array | ArrayBuffer) => {};

export const stops = [{ name: 'Perth Underground' }, { name: 'Elizabeth Quay' }];

/** The people a trip can be booked for. */
export const household = [
	{ name: 'Ana Lima', home: 'Perth Underground' },
	{ name: 'Sam Okafor', home: 'Elizabeth Quay' },
	{ name: 'Kai Tanaka', home: 'Fremantle' },
];
