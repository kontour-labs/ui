import { getContext, setContext } from 'svelte';

/**
 * How the parts of a `TagGroup` meet: `straight` across, on a `diagonal` that
 * leans as a forward slash does, or to a point, each an arrow into the next, for
 * `flow`.
 */
export type TagJoin = 'straight' | 'diagonal' | 'flow';

/** Which way a flow's arrows point: from the first part to the last, or back. */
export type TagFlow = 'forward' | 'backward';

/** What a group decides for every part of it. */
export interface TagGroupContext {
	readonly disabled: boolean;
	readonly join: TagJoin;
	readonly flow: TagFlow;
	/**
	 * The ground of the part before the one asking, which gives its own in return.
	 * Parts are set up in order, so this answers on the server; once the page is
	 * running the group itself looks.
	 */
	follow(ground: string): string | undefined;
}

const key = Symbol('kontour-tag-group');

export function provideTagGroup(group: TagGroupContext): void {
	setContext(key, group);
}

export function useTagGroup(): TagGroupContext {
	const group = getContext<TagGroupContext | undefined>(key);
	if (!group) throw new Error('A TagGroupItem goes in a TagGroup, which cuts it to meet the parts beside it.');
	return group;
}
