/** What a `NavSearch` is looking for, and whether it is open. Shared by a bar's and a rail's, it is one search. */
export class NavSearchState {
	/** What has been typed. */
	text = $state('');
	#expanded = $state(false);

	/**
	 * @param initialText What is in the field to begin with.
	 */
	constructor(initialText = '') {
		this.text = initialText;
	}

	get expanded(): boolean {
		return this.#expanded;
	}
	expand(): void {
		this.#expanded = true;
	}
	/**
	 * `clear` empties it too, for when what was looked for has been found.
	 *
	 * @param clear Whether to throw the query away as well as closing.
	 */
	collapse(clear = false): void {
		this.#expanded = false;
		if (clear) this.text = '';
	}
}
