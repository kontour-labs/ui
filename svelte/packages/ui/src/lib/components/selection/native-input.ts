import { tick } from 'svelte';
import type { Attachment } from 'svelte/attachments';

// What a checkbox, a switch and a radio have in common, being the browser's own
// inputs: they work before this has loaded, and so may have been changed by then.

/** How far toward its next state a mark is drawn while it is held: enough to be seen to answer, and not to have changed. */
export const pressPreview = 0.33;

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

/** Whether the server said which of a radio's group goes first, and the reader has moved it since. */
const alreadyWritten = ({ type, name }: HTMLInputElement) =>
	type === 'radio' && [...document.getElementsByName(name)].some((it) => it instanceof HTMLInputElement && it.defaultChecked);

/**
 * Hears a form's reset, which changes its inputs without an event of theirs.
 * `initial` is what an input goes back to, where the server hasn't written it.
 */
export const onFormReset =
	(changed: () => void, initial?: boolean): Attachment<HTMLElement> =>
	(element) => {
		if (initial !== undefined && element instanceof HTMLInputElement && element.defaultChecked !== initial && !alreadyWritten(element)) {
			const now = element.checked;
			element.defaultChecked = initial;
			element.checked = now;
		}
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
