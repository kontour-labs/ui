/** What the adaptive examples lean on that an app has of its own. */
export const add = () => {};
export const openStop = (_name: string) => {};

export interface Stop {
	name: string;
	routes: number;
}
export const stops: Stop[] = [
	{ name: 'Perth Underground', routes: 4 },
	{ name: 'Elizabeth Quay', routes: 3 },
];
export const story = { coverUrl: '/cover.jpg', coverDescription: 'A train crossing the river at dusk' };
