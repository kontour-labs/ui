import { getContext, setContext } from 'svelte';
import type { Shape } from '../../theme/css.ts';
import type { ButtonSize, ButtonVariant } from './button.ts';
import './joined.css';

/** What a group decides for every button in it, so that it can't end up ragged. */
export interface ButtonGroupContext {
	readonly disabled: boolean;
	readonly size: ButtonSize;
	readonly variant: ButtonVariant;
	readonly shape: Shape;
}

const key = Symbol('kontour-button-group');

export function provideButtonGroup(group: ButtonGroupContext): void {
	setContext(key, group);
}

export function useButtonGroup(): ButtonGroupContext {
	const group = getContext<ButtonGroupContext | undefined>(key);
	if (!group) throw new Error('A ButtonGroupItem goes in a ButtonGroup or a VerticalButtonGroup, which gives it its size and its corners.');
	return group;
}
