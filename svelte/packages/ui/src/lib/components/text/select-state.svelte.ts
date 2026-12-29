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

	constructor({ expanded = false }: { /** Whether it starts open. */ expanded?: boolean } = {}) {
		this.#expanded = expanded;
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
