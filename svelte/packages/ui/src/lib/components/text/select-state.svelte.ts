/**
 * Whether a select's list is showing, for something else to open or close it.
 *
 * ```svelte
 * const list = new SelectState();
 *
 * <Select state={list} … />
 * <TextButton onclick={() => list.expand()}>Change</TextButton>
 * ```
 */
export class SelectState {
	#expanded = $state(false);

	constructor({ initialExpanded = false }: { /** Whether it starts open. */ initialExpanded?: boolean } = {}) {
		this.#expanded = initialExpanded;
	}

	get expanded(): boolean {
		return this.#expanded;
	}

	expand(): void {
		this.#expanded = true;
	}

	collapse(): void {
		this.#expanded = false;
	}
}
