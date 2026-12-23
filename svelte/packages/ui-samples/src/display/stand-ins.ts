import { DragType } from '@kontour-labs/ui';

/** What the display examples lean on that an app has of its own. */
export const nearby = () => {};
export const openStop = (_name: string) => {};
export const attach = (_files: readonly unknown[]) => {};

export interface Stop {
	name: string;
}
export const stop: Stop = { name: 'Elizabeth Quay Bus Station' };
export const stops: Stop[] = [{ name: 'Perth Underground' }, { name: 'Elizabeth Quay' }];

/** Nothing yet, which is what the redaction example is about. */
export const departures = null as { name: string; detail: string }[] | null;

/** A line's colour, as a transit feed hands it over. */
export const routeColour = '#1b5e20';
export const minutesAway = 4;

/** What is carried to the archive. */
export interface Task {
	id: number;
	title: string;
}
export const taskType = new DragType<Task>('task');

/** A history's commits, newest first, each naming its parents. */
export interface Commit {
	sha: string;
	message: string;
	author: string;
	parents: string[];
}
export const commits: Commit[] = [
	{ sha: 'e41', message: 'Merge feature/maps', author: 'Sam', parents: ['c32', 'b17'] },
	{ sha: 'b17', message: 'Map tiles', author: 'Kai', parents: ['a09'] },
	{ sha: 'c32', message: 'Fix stop search', author: 'Ari', parents: ['a09'] },
	{ sha: 'a09', message: 'Add journey planner', author: 'Sam', parents: [] },
];
export const openCommit = (_commit: Commit) => {};
/** A photo of the app's own, with the size it was taken at. */
export const photos = [
	{ url: '/photos/platform.jpg', alt: 'The platforms at Elizabeth Quay', width: 1600, height: 1200 },
	{ url: '/photos/entrance.jpg', alt: 'The entrance from the Esplanade', width: 900, height: 1200 },
	{ url: '/photos/stand-e.jpg', alt: 'Stand E, with a shelter', width: 1600, height: 900 },
];
