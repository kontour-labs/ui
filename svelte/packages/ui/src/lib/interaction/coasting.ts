/** How many events it is judged on. An eighth of a second of them. */
const events = 8;

/**
 * Whether a trackpad's fingers have been lifted, by how its scroll dies away. A
 * browser doesn't say, and sends the coasting on as more of the same. That loses a
 * little of its speed each frame, where fingers keep theirs up or stop.
 *
 * It is a guess: fingers slowing down look the same for a moment. So whatever is
 * done on the strength of it has to be undone by a scroll the other way, which
 * coasting never does.
 */
export class Coasting {
	#sizes: number[] = [];

	/** Forgets what it has seen, for another gesture. */
	reset(): void {
		this.#sizes = [];
	}

	/** Hears of a scroll by this much, and answers whether it is coasting. */
	hear(by: number): boolean {
		if (this.#sizes.length && Math.sign(by) !== Math.sign(this.#sizes[0]!)) this.reset();
		this.#sizes = [...this.#sizes, by].slice(-events);
		if (this.#sizes.length < events) return false;
		// Halves and not neighbours, since a busy page is given two frames' worth at once.
		const sum = (part: number[]) => Math.abs(part.reduce((total, each) => total + each, 0));
		const kept = sum(this.#sizes.slice(events / 2)) / sum(this.#sizes.slice(0, events / 2));
		return kept > 0.5 && kept < 0.95;
	}
}
