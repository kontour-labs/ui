/** What the list examples lean on that an app has of its own. */
export interface Stop {
	name: string;
	routes: number;
}
export const openStop = (_name: string) => {};
export const save = () => {};
export const stops: Stop[] = [
	{ name: 'Perth Underground', routes: 4 },
	{ name: 'Elizabeth Quay', routes: 3 },
];
export const remove = (_name: string) => {};
export const pin = (_name: string) => {};
export const refresh = () => {};
