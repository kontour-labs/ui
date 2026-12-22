/** How long a pointer rests on something before its tooltip comes, or every control crossed on the way elsewhere would open one. */
export const hoverDelay = 500;
/** How long one that a finger opened stays. */
export const touchDuration = 4000;

/** How far round a bubble counts as on it: its arrow, or the gap to what it is about, which a pointer crosses to get there. */
const reach = 9;

/** Whether a pointer is over a bubble, which its events go through. */
export function isOver(bubble: HTMLElement, { clientX: x, clientY: y }: { clientX: number; clientY: number }): boolean {
	const { left, top, right, bottom } = bubble.getBoundingClientRect();
	return x >= left - reach && x <= right + reach && y >= top - reach && y <= bottom + reach;
}

const spoken = (text: string | null | undefined) => (text ?? '').replace(/\s+/g, ' ').trim();

/** What a control is called, near enough to tell whether a tooltip only says it again. */
function nameOf(control: HTMLElement): string {
	const by = control.getAttribute('aria-labelledby')?.split(/\s+/).map((id) => document.getElementById(id)?.textContent);
	return spoken(by?.join(' ') || control.getAttribute('aria-label') || control.textContent);
}

/**
 * Has a screen reader read a bubble after the control it is about, until it is
 * let go. One that only repeats the control's name would be heard twice, and isn't.
 */
export function describe(control: HTMLElement | undefined, bubble: HTMLElement): (() => void) | undefined {
	if (!control || spoken(bubble.textContent) === nameOf(control)) return;
	const { id } = bubble;
	const others = () => (control.getAttribute('aria-describedby') ?? '').split(/\s+/).filter((each) => each && each !== id);
	control.setAttribute('aria-describedby', [...others(), id].join(' '));
	return () => {
		const left = others();
		if (left.length) control.setAttribute('aria-describedby', left.join(' '));
		else control.removeAttribute('aria-describedby');
	};
}
