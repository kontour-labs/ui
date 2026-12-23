/**
 * What every specimen is given. `rest` goes on the component, which is how the
 * contract proves that a caller's class and attributes arrive.
 */
export interface SpecimenProps {
	disabled?: boolean;
	/** Call it when the control has done what it is for: a press, or a change. */
	onactivate?: () => void;
	class?: string;
	style?: string;
}

export type SpecimenRole =
	| 'button'
	| 'checkbox'
	| 'combobox'
	| 'gridcell'
	| 'group'
	| 'img'
	| 'link'
	| 'menuitem'
	| 'meter'
	| 'option'
	| 'progressbar'
	| 'radio'
	| 'radiogroup'
	| 'searchbox'
	| 'slider'
	| 'spinbutton'
	| 'status'
	| 'switch'
	| 'tab'
	| 'textbox'
	| 'toolbar';

/**
 * One component as the contract suite and the screenshots see it: the same ones,
 * by the same names and with the same words, as Compose's `ComponentRegistry`,
 * so that a picture of one can be laid beside a picture of the other.
 *
 * Data alone, with the components named rather than imported, because the tests
 * read this and Playwright can't read a `.svelte` file.
 */
export interface Specimen {
	name: string;
	slug: string;
	/** Which of the components in `specimens/` draws it. */
	draw: string;
	props?: Record<string, unknown>;
	/** What it announces itself as, or `null` where it isn't a control. */
	role: SpecimenRole | null;
	/** The name a screen reader reads. */
	accessibleName?: string;
	reportsDisabled?: boolean;
	/** A button that is there and refuses a press, as one that is loading does. */
	refuses?: boolean;
	/** Whether the control has a finger's room of its own. */
	minimumTarget?: boolean;
}
