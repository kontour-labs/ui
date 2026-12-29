import { goto } from '$app/navigation';
import { navigating, page } from '$app/state';

/** What `page.state` holds of ours: the overlays that are open, the last on top. */
interface OverlayState {
	kontourOverlays?: string[];
}

const open = () => (page.state as OverlayState).kontourOverlays ?? [];

/**
 * An overlay that is a step in the history, so that a phone's back button, or a
 * swipe back, closes it and not the page under it.
 *
 * ```svelte
 * <Button onclick={() => (filters.visible = true)}>Filters</Button>
 * <ModalBottomSheet bind:visible={filters.visible} paneTitle="Filters">…</ModalBottomSheet>
 * ```
 *
 * where `filters` is `const filters = new OverlayHistory('filters');`, made as the
 * component is set up. The name is its own among the page's overlays.
 *
 * For what a reader thinks of as somewhere they went: a sheet, a full dialog. Not
 * for a menu, a tooltip or a question, which are gone in a moment and would leave
 * steps behind.
 */
export class OverlayHistory {
	readonly name: string;
	/** Sent away, and the browser hasn't gone back yet. */
	#leaving = $state(false);
	/** Asked for again before it had. */
	#wanted = false;

	/**
	 * @param name What it is called in the history, which no other overlay of the page may be.
	 */
	constructor(name: string) {
		this.name = name;
		$effect(() => {
			if (open().includes(name)) return;
			this.#leaving = false;
			if (this.#wanted) void this.show();
		});
	}

	get visible(): boolean {
		return !this.#leaving && open().includes(this.name);
	}
	set visible(visible: boolean) {
		if (visible) void this.show();
		else this.hide();
	}

	/** Opens it, a step further on. */
	async show(): Promise<void> {
		if (this.visible) return;
		this.#wanted = this.#leaving;
		if (this.#leaving) return;
		await goto(page.url.href, { shallow: true, state: { ...page.state, kontourOverlays: [...open(), this.name] } as App.PageState });
	}

	/** Closes it, which is a step back. */
	hide(): void {
		this.#wanted = false;
		if (!this.visible) return;
		this.#leaving = true;
		// What closes it often leads somewhere too, and the page there has none of
		// this one's overlays. Going back as well would take the reader away from it.
		// SvelteKit draws a frame before it follows a link, or gives up on one in
		// 100ms, so there is nothing to see yet as a link is pressed.
		const pressed = window.event;
		const link = pressed?.type === 'click' && pressed.target instanceof Element && pressed.target.closest('a[href]');
		setTimeout(
			() => {
				if (navigating.to) navigating.complete?.catch(() => this.#stepBack());
				else this.#stepBack();
			},
			link ? 150 : 0,
		);
	}

	#stepBack(): void {
		if (!this.#leaving || !open().includes(this.name)) return;
		if (open().at(-1) === this.name) return history.back();
		// Something else has been opened since. Its step stays, without this one in it.
		const others = open().filter((name) => name !== this.name);
		void goto(page.url.href, { shallow: true, replace: true, state: { ...page.state, kontourOverlays: others } as App.PageState });
	}
}
