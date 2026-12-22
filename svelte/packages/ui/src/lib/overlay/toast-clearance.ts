import type { Attachment } from 'svelte/attachments';
import { enclosingOverlayHost, innerHost } from './overlay-host-state.svelte.ts';

/**
 * Says that this is a bar along the foot of the window, which toasts at the
 * bottom stand clear of. Call it while the component is being set up.
 *
 * ```svelte
 * <script>
 * 	const clearance = toastClearance();
 * </script>
 * <footer {@attach clearance}>…</footer>
 * ```
 *
 * `NavBar` and `Scaffold`'s bottom bar do it already. This is for a foot pinned
 * some other way.
 */
export function toastClearance(): Attachment<HTMLElement> {
	const host = enclosingOverlayHost();
	return (element) => {
		if (!host) return;
		const { bars } = innerHost(host);
		bars.add(element);
		return () => void bars.delete(element);
	};
}
