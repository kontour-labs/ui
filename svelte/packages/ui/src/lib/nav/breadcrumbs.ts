import type { MouseEventHandler } from 'svelte/elements';

/** One step of a `Breadcrumbs` trail. */
export interface Crumb {
	/** What the step is called. */
	label: string;
	/** Where it goes, which makes it a link. */
	href?: string;
	/** What a press does, as well as following `href` or in place of it. The last step is where the reader is, and can't be pressed. */
	onclick?: MouseEventHandler<HTMLElement>;
}
