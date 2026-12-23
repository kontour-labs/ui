import type { Attachment } from 'svelte/attachments';

/** Chrome on Android, and what is built on it. An iPhone's says `CriOS`, and is Safari inside. */
export const chromeOnAndroid = (): boolean => typeof navigator !== 'undefined' && /Android.*Chrome\//.test(navigator.userAgent);

/** The name a page gave an element, by the ways that can be read without a browser's help. */
function nameOf(element: Element): string {
	const words = (from: Iterable<Element | null>) => [...from].map((it) => it?.textContent?.trim() ?? '').filter(Boolean).join(' ');
	const by = element.getAttribute('aria-labelledby');
	return (
		(by && words(by.split(/\s+/).map((id) => element.ownerDocument.getElementById(id)))) ||
		element.getAttribute('aria-label') ||
		(element instanceof HTMLInputElement && element.labels ? words(element.labels) : '')
	);
}

/**
 * For anything with an `aria-valuetext`. Chrome gives Android one string for an
 * element, and there the value's words take the name's place: TalkBack said "35%,
 * slider" and never of what. A description is still said, so the name goes in that
 * as well, and only there, since anything else would read it twice. Found with
 * TalkBack 17 and Chrome 149, 2026-12-23.
 */
export const spokenName: Attachment<Element> = (element) => {
	if (!chromeOnAndroid() || element.hasAttribute('aria-describedby') || element.hasAttribute('aria-description')) return;
	const say = () => {
		const name = element.hasAttribute('aria-valuetext') ? nameOf(element) : '';
		if (name) element.setAttribute('aria-description', name);
		else element.removeAttribute('aria-description');
	};
	say();
	const changes = new MutationObserver(say);
	changes.observe(element, { attributeFilter: ['aria-label', 'aria-labelledby', 'aria-valuetext'] });
	return () => {
		changes.disconnect();
		element.removeAttribute('aria-description');
	};
};

/**
 * For a slider or spin button of our own that runs down the page. Chrome on
 * Android calls a spin button read-only and gives TalkBack no way to turn it, so
 * it is a slider there, as Compose's wheel is. A swipe up reaches a slider as the
 * right arrow, or as the up arrow where it says it is vertical, which in a list is
 * the way back: so it doesn't say so, and `talkBackTurn` hears the other.
 */
export const turnedByTalkBack: Attachment<Element> = (element) => {
	if (!chromeOnAndroid()) return;
	element.setAttribute('role', 'slider');
	element.removeAttribute('aria-orientation');
};

/** Which way a key turns what has `turnedByTalkBack`, 1 for on and -1 for back, or `undefined` if it isn't TalkBack's. */
export function talkBackTurn(event: KeyboardEvent): 1 | -1 | undefined {
	if ((event.key !== 'ArrowRight' && event.key !== 'ArrowLeft') || !chromeOnAndroid()) return undefined;
	const rtl = event.currentTarget instanceof Element && getComputedStyle(event.currentTarget).direction === 'rtl';
	return (event.key === 'ArrowRight') === rtl ? -1 : 1;
}
