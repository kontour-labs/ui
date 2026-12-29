import type { Attachment } from 'svelte/attachments';
import type { Rect } from './anchoring.ts';
import { boundsOf } from './written-in.ts';

/**
 * Says where an element is in the window, and says it again whenever that
 * changes, so that a menu can be put beside it.
 *
 * ```svelte
 * <div {@attach anchorBounds((bounds) => (field = bounds))}>…</div>
 * <AnchoredDropdownMenu bind:visible={open} anchor={field}>…</AnchoredDropdownMenu>
 * ```
 *
 * It says `undefined` once the element has gone. While it is still there and
 * isn't laid out it says nothing, so that a menu closing with its page leaves
 * from where it was. A menu written inside what it belongs to needs none of
 * this: that is `DropdownMenu`.
 *
 * @param onBounds Called with where it is each time that changes, and with `undefined` once it has gone.
 */
export function anchorBounds(onBounds: (bounds: Rect | undefined) => void): Attachment<HTMLElement> {
	return (element) => {
		let [frame, before] = [0, ''];
		const look = () => {
			const at = boundsOf(element);
			if (!at) return;
			const now = `${at.left} ${at.top} ${at.right} ${at.bottom}`;
			if (now === before) return;
			before = now;
			onBounds(at);
		};
		// Nothing tells a page that one of its elements has moved, so it is looked
		// at each frame, for as long as any of it is in the window.
		const seen = new IntersectionObserver((entries) => {
			cancelAnimationFrame(frame);
			look();
			if (!entries.at(-1)!.isIntersecting) return;
			frame = requestAnimationFrame(function again() {
				look();
				frame = requestAnimationFrame(again);
			});
		});
		look();
		seen.observe(element);
		return () => {
			cancelAnimationFrame(frame);
			seen.disconnect();
			onBounds(undefined);
		};
	};
}
