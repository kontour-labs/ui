import type { Colour } from '../theme/css.ts';

/** The colours of a `DocumentTabs` strip. */
export interface DocumentTabsColours {
	/** The strip the tabs stand on. */
	container: Colour;
	/** The chosen tab's ground, which should be its page's: the two are read as one piece. */
	selectedContainer: Colour;
	/** The names of the tabs that aren't chosen. */
	content: Colour;
	/** The name of the one that is. */
	selectedContent: Colour;
	/** The hairline between two tabs. */
	separator: Colour;
}
