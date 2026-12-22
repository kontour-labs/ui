import type { MouseEventHandler } from 'svelte/elements';

/** One step of a `Breadcrumbs` trail. */
export interface Crumb {
	label: string;
	/** Where it goes, which makes it a link. */
	href?: string;
	onclick?: MouseEventHandler<HTMLElement>;
}
