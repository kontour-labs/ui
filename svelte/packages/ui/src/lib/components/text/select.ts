import type { Snippet } from 'svelte';
import type { HTMLButtonAttributes } from 'svelte/elements';
import type { IconSource } from '../../icons/icon-data.ts';
import type { SelectState } from './select-state.svelte.ts';
import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

/**
 * What every field with a choice in it takes, whatever it opens. `class` and
 * `style` go on the whole field, and everything else that isn't named here on the
 * control in it.
 */
export interface ChoiceFieldProps<T> extends Omit<HTMLButtonAttributes, 'children' | 'value' | 'type' | 'disabled' | 'name'> {
	/** What there is to choose from, in order. */
	options: readonly T[];
	/** It doesn't open, and a form leaves it out. */
	disabled?: boolean;
	/** What is being chosen, over the field. A string, because it is also the field's name. */
	label?: string;
	/** What an option is called. The option itself, as text, where it is left out. */
	optionLabel?: (option: T) => string;
	/** Help, under the field. */
	supporting?: string;
	/** What is wrong, in place of `supporting`. Giving one is what makes the field an error. */
	errorMessage?: string;
	/** A glyph before the value. */
	leadingIcon?: IconSource;
	/** How the field is drawn: with an edge, a ground or neither. */
	variant?: TextFieldVariant;
	/** The field's colours. Any left out is the variant's. */
	colours?: Partial<TextFieldColours>;
	/** The field's measurements. Any left out is the theme's. */
	metrics?: Partial<TextFieldMetrics>;
	/** Opens and closes it from elsewhere. */
	state?: SelectState;
	/** Its name in a form, whose value is `optionValue`'s. */
	name?: string;
	/** What a form sends for an option. `optionLabel`'s, where it is left out. */
	optionValue?: (option: T) => string;
}

/** What the three selects take alike besides. */
export interface SelectFieldProps<T> extends ChoiceFieldProps<T> {
	/** What it says with nothing chosen. "Select…", where it is left out. */
	placeholder?: string;
	/** A glyph before an option's words. */
	optionIcon?: (option: T) => IconSource | undefined;
	/** What turns over as the list opens. */
	chevron?: IconSource;
	/** Draws an option in the list, in place of its words. It is still found, and read out, by `optionLabel`. */
	optionContent?: Snippet<[T]>;
	/** A form can't be sent until something is chosen. */
	required?: boolean;
}

/** What a select with a row for anything else takes. */
export interface SelectOtherProps {
	/**
	 * What was written in the box that "Other" opens. `null` while "Other" is there
	 * to choose and isn't chosen, and left out where there is no such row. Bind it,
	 * or give it and listen to `onOtherTextChange`.
	 */
	otherText?: string | null;
	/** Hears each change to it, and `null` when an option is chosen instead. */
	onOtherTextChange?: (text: string | null) => void;
	/** What the row is called. "Other", where it is left out. */
	otherLabel?: string;
	/** What its box says while it is empty. "Please specify", where it is left out. */
	otherPlaceholder?: string;
}

/** One of the options, as the browser's own control has it. */
export interface NativeOption {
	label: string;
	value: string;
	disabled: boolean;
	chosen: boolean;
}

/**
 * Which options were chosen before the page's JavaScript arrived, or `undefined`
 * if they were left alone. The control is then the browser's own select.
 */
export function optionsEarly(id: string): number[] | undefined {
	if (typeof document === 'undefined') return undefined;
	const select = document.getElementById(id);
	if (!(select instanceof HTMLSelectElement)) return undefined;
	const options = [...select.options];
	return options.some((each) => each.selected !== each.defaultSelected) ? chosenOf(select) : undefined;
}

/** Where the chosen options are in the list, without the one that says there is none. */
export const chosenOf = (select: HTMLSelectElement): number[] =>
	[...select.selectedOptions].map((each) => Number(each.dataset['at'] ?? -1)).filter((at) => at >= 0);
