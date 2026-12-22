import type { Attachment } from 'svelte/attachments';

/** What a strip of tabs is marked with while the arrow keys are moving a tab along it, and not the focus. */
export const carryingAttribute = 'data-k-carrying';

/**
 * Makes the tabs inside an element one stop for the Tab key, on the chosen one,
 * with the arrow keys, Home and End to go between them. Moving to a tab doesn't
 * choose it: Enter and Space do, as in Compose, because choosing one may load a
 * page.
 *
 * Before the script has run every tab is a stop of its own, since nothing would
 * hear the arrows.
 */
export const rovingTabs: Attachment<HTMLElement> = (strip) => {
	/** Where the keyboard has got to, until the focus leaves the strip. */
	let at: HTMLElement | undefined;

	const tabs = () =>
		[...strip.querySelectorAll<HTMLElement>('[role="tab"]')].filter((tab) => !tab.matches(':disabled, [aria-disabled="true"]') && !tab.closest('[inert]'));
	const update = () => {
		const all = tabs();
		const stop = (at && all.includes(at) && at) || (all.find((tab) => tab.getAttribute('aria-selected') === 'true') ?? all[0]);
		for (const tab of all) tab.tabIndex = tab === stop ? 0 : -1;
	};

	const focused = (event: FocusEvent) => {
		const tab = (event.target as Element).closest<HTMLElement>('[role="tab"]');
		if (!tab) return;
		at = tab;
		update();
	};
	const left = (event: FocusEvent) => {
		if (event.relatedTarget instanceof Node && strip.contains(event.relatedTarget)) return;
		at = undefined;
		update();
	};
	const keyed = (event: KeyboardEvent) => {
		if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey || strip.hasAttribute(carryingAttribute)) return;
		const all = tabs();
		const here = all.indexOf(event.target as HTMLElement);
		if (here < 0) return;
		const forward = getComputedStyle(strip).direction === 'rtl' ? 'ArrowLeft' : 'ArrowRight';
		const to =
			event.key === 'Home' ? 0
			: event.key === 'End' ? all.length - 1
			: event.key === 'ArrowLeft' || event.key === 'ArrowRight' ? here + (event.key === forward ? 1 : -1)
			: undefined;
		if (to === undefined) return;
		event.preventDefault();
		all[Math.min(all.length - 1, Math.max(0, to))]!.focus();
	};

	update();
	const changes = new MutationObserver(update);
	changes.observe(strip, { subtree: true, childList: true, attributes: true, attributeFilter: ['aria-selected', 'aria-disabled', 'disabled', 'inert'] });
	strip.addEventListener('focusin', focused);
	strip.addEventListener('focusout', left);
	strip.addEventListener('keydown', keyed);
	return () => {
		changes.disconnect();
		strip.removeEventListener('focusin', focused);
		strip.removeEventListener('focusout', left);
		strip.removeEventListener('keydown', keyed);
	};
};
