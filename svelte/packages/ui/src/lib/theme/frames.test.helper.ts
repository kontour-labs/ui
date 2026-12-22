import { vi } from 'vitest';

/** A clock that only moves when it is told to, 8ms a frame as a 120Hz phone draws. */
export function testFrames() {
	let now = 0;
	let next = 1;
	let waiting = new Map<number, FrameRequestCallback>();
	vi.stubGlobal('performance', { now: () => now });
	vi.stubGlobal('requestAnimationFrame', (run: FrameRequestCallback) => {
		waiting.set(next, run);
		return next++;
	});
	vi.stubGlobal('cancelAnimationFrame', (id: number) => waiting.delete(id));
	return {
		/** Draws frames until nothing asks for another, or `count` of them. */
		run(count = 2000, drawn: () => void = () => {}) {
			for (let frame = 0; frame < count && waiting.size; frame++) {
				now += 8;
				const due = waiting;
				waiting = new Map();
				for (const run of due.values()) run(now);
				drawn();
			}
			return waiting.size === 0;
		},
	};
}
