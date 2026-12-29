import { getContext, setContext } from 'svelte';

/**
 * What a `SelectionRow` tells a checkbox, a radio or a switch inside it. The row
 * is the control, and has the input. The one inside draws the row's state, and
 * is nothing to a screen reader or the keyboard.
 */
export interface SelectionRowContext {
	readonly selected: boolean;
	readonly disabled: boolean;
	/** The row's input, once there is one. */
	readonly input: HTMLInputElement | undefined;
	/** The row itself, where a press lands. */
	readonly element: HTMLElement | undefined;
	/** Whether the `TriStateCheckbox` in it is half ticked, which it tells the row: the row's input is what a screen reader hears. */
	mixed: boolean;
}

const key = Symbol('kontour-selection-row');

export const provideSelectionRow = (row: SelectionRowContext | undefined): void => {
	setContext(key, row);
};
export const enclosingSelectionRow = (): SelectionRowContext | undefined => getContext<SelectionRowContext | undefined>(key);
