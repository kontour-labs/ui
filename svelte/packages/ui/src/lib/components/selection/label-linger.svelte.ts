import { labelLingerTime } from './slider.ts';

/** The value over a thumb: there while the thumb is held, and for a moment after it or after a key. */
export class LabelLinger {
	lingering = $state(false);
	#timer: ReturnType<typeof setTimeout> | undefined;

	constructor(held: () => boolean) {
		$effect(() => {
			if (held()) this.#hold();
			else if (this.#held) this.poke();
		});
		$effect(() => () => clearTimeout(this.#timer));
	}

	#held = false;
	#hold() {
		clearTimeout(this.#timer);
		this.#held = true;
		this.lingering = true;
	}

	/** Shows it, for a moment. */
	poke(): void {
		clearTimeout(this.#timer);
		this.#held = false;
		this.lingering = true;
		this.#timer = setTimeout(() => (this.lingering = false), labelLingerTime);
	}

	/** Puts it away at once. */
	lapse(): void {
		clearTimeout(this.#timer);
		this.#held = false;
		this.lingering = false;
	}
}
