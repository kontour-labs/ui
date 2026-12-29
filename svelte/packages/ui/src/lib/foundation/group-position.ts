/**
 * Where something sits in a run of things that read as one: the first and last
 * keep their outer corners, and the corners that meet are nearly square.
 */
export type GroupPosition = 'only' | 'first' | 'middle' | 'last';

/**
 * Where the thing at `index` of `count` sits.
 *
 * @param index The item's place in the group, from 0.
 * @param count How many are in the group.
 */
export function groupPosition(index: number, count: number): GroupPosition;
/**
 * Where the item at `index` of `items` sits, where a run is the items next to
 * each other that `runOf` says belong together: the same sender, for a chat.
 *
 * @param items The whole list.
 * @param index The item's place in `items`, from 0.
 * @param runOf What an item belongs to. Neighbours with the same answer are one run.
 */
export function groupPosition<T>(items: readonly T[], index: number, runOf: (item: T) => unknown): GroupPosition;
export function groupPosition<T>(first: number | readonly T[], second: number, runOf?: (item: T) => unknown): GroupPosition {
	let before: boolean;
	let after: boolean;
	if (typeof first === 'number') {
		before = first > 0 && second > 1;
		after = first < second - 1;
	} else {
		const at = (index: number) => runOf!(first[index] as T);
		const who = at(second);
		before = second > 0 && at(second - 1) === who;
		after = second < first.length - 1 && at(second + 1) === who;
	}
	if (before) return after ? 'middle' : 'last';
	return after ? 'first' : 'only';
}

/**
 * Where each of `count` things sits, for a list that asks once and not for each.
 *
 * @param count How many things there are.
 */
export const listPositions = (count: number): GroupPosition[] => Array.from({ length: count }, (_, index) => groupPosition(index, count));
