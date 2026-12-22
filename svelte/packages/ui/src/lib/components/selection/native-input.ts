import { tick } from 'svelte';
import type { Attachment } from 'svelte/attachments';

// What a checkbox, a switch and a radio have in common, being the browser's own
// inputs: they work before this has loaded, and so may have been changed by then.

/**
 * What the reader chose before the page's JavaScript arrived, or `undefined` if
 * they left it alone. Ask before the input is given its `checked`, which would
 * undo it.
 */
export function checkedEarly(id: string): boolean | undefined {
	if (typeof document === 'undefined') return undefined;
	const input = document.getElementById(id);
	return input instanceof HTMLInputElement && input.checked !== input.defaultChecked ? input.checked : undefined;
}

const radiosIn = (group: Element | null) => (group ? [...group.querySelectorAll<HTMLInputElement>('input[type="radio"]')] : []);

/** The same for a group of radios: which was chosen, by where it comes. */
export function choiceEarly(groupId: string): number | undefined {
	if (typeof document === 'undefined') return undefined;
	const at = radiosIn(document.getElementById(groupId)).findIndex((input) => input.checked && !input.defaultChecked);
	return at < 0 ? undefined : at;
}

/**
 * Puts a group back to `chosen` once the caller has had its say. A press has
 * already changed the browser's radios, and a caller may have turned it down.
 */
export async function settleChoice(group: Element | null, chosen: () => number): Promise<void> {
	await tick();
	const at = chosen();
	radiosIn(group).forEach((input, index) => {
		if (input.checked !== (index === at)) input.checked = index === at;
	});
}

/**
 * Hears a form's reset, which changes its inputs without an event of theirs.
 * What an input goes back to is its `defaultChecked`. Svelte takes the server's
 * `checked` off an input that hasn't been given one, and a reset then clears it.
 */
export const onFormReset =
	(changed: () => void): Attachment<HTMLElement> =>
	(element) => {
		const heard = (event: Event) => {
			if ((event.target as HTMLElement).contains(element)) queueMicrotask(changed);
		};
		document.addEventListener('reset', heard);
		return () => document.removeEventListener('reset', heard);
	};

/** Changes an input as a press would have, for a gesture that is not a press. */
export function changeInput(input: HTMLInputElement, checked: boolean): void {
	if (input.checked === checked) return;
	input.checked = checked;
	input.dispatchEvent(new Event('input', { bubbles: true }));
	input.dispatchEvent(new Event('change', { bubbles: true }));
}
