/** What a `NavSearch` is looking for, and whether it is open. Shared by a bar's and a rail's, it is one search. */
export class NavSearchState {
	/** What has been typed. */
	text = $state('');
	#expanded = $state(false);

	constructor(initialText = '') {
		this.text = initialText;
	}

	get expanded(): boolean {
		return this.#expanded;
	}
	expand(): void {
		this.#expanded = true;
	}
	/** `clear` empties it too, for when what was looked for has been found. */
	collapse(clear = false): void {
		this.#expanded = false;
		if (clear) this.text = '';
	}
}
