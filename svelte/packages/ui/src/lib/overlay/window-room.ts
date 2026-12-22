import { edgesFromRoot, type Insets, type Rect } from './anchoring.ts';

let probe: HTMLElement | undefined;

/** As big as whatever is fixed to the window, with the system's own edges for its padding. */
function fixedToWindow(): HTMLElement {
	if (!probe?.isConnected) {
		probe = document.createElement('div');
		probe.style.cssText =
			'position:fixed;inset:0;box-sizing:border-box;visibility:hidden;pointer-events:none;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)';
		document.body.append(probe);
	}
	return probe;
}

/** What the system keeps for itself at each edge, without the keyboard: a notch, a home indicator. */
export function safeArea(): Insets {
	const { paddingTop, paddingRight, paddingBottom, paddingLeft } = getComputedStyle(fixedToWindow());
	return { left: parseFloat(paddingLeft), top: parseFloat(paddingTop), right: parseFloat(paddingRight), bottom: parseFloat(paddingBottom) };
}

interface Taken {
	top: number;
	bottom: number;
}

/**
 * What the keyboard takes off each end of what is fixed to the window, now.
 *
 * An iPhone does two things as the keyboard comes: it covers the page, and then
 * moves all of it up, what is fixed as well, to show the field. After that
 * nothing at the foot is covered any more, and as much is off the top instead.
 * `innerHeight` and `offsetTop` can't say so, since it changes one with the
 * other, so this asks where a thing that is fixed is, and where what can be seen is.
 */
function takenNow(): Taken {
	const view = window.visualViewport;
	// A page the reader has zoomed has a smaller window on it as well.
	if (!view || view.scale > 1.01) return { top: 0, bottom: 0 };
	const whole = fixedToWindow().getBoundingClientRect();
	const top = view.pageTop - window.scrollY;
	const much = (by: number) => (by > 40 ? by : 0);
	return { top: much(top - whole.top), bottom: much(whole.bottom - top - view.height) };
}

/** Longer than Safari takes to move the page, from saying that there is less of it. */
const pan = 500;
const glide = 200;

/**
 * An iPhone says that the keyboard has come as it starts to, and moves the page
 * with it. Something that also got out of the keyboard's way would go twice as
 * far, off the top, and be put back at the end. So there it waits to be moved,
 * and then goes the rest of the way, which is mostly none.
 */
class Keyboard {
	taken: Taken = { top: 0, bottom: 0 };
	readonly #heard = new Set<() => void>();
	readonly #waits = CSS.supports('-webkit-touch-callout', 'none');
	#later: ReturnType<typeof setTimeout> | undefined;
	#frame = 0;

	listen(heard: () => void): () => void {
		const view = window.visualViewport;
		if (!this.#heard.size) {
			this.taken = takenNow();
			window.addEventListener('resize', this.#resized);
			view?.addEventListener('resize', this.#resized);
			view?.addEventListener('scroll', this.#moved);
		}
		this.#heard.add(heard);
		return () => {
			this.#heard.delete(heard);
			if (this.#heard.size) return;
			window.removeEventListener('resize', this.#resized);
			view?.removeEventListener('resize', this.#resized);
			view?.removeEventListener('scroll', this.#moved);
			clearTimeout(this.#later);
			cancelAnimationFrame(this.#frame);
		};
	}

	/** For who asks without listening. */
	get current(): Taken {
		return this.#heard.size ? this.taken : takenNow();
	}

	#tell(taken: Taken) {
		this.taken = taken;
		for (const each of this.#heard) each();
	}
	#resized = () => {
		clearTimeout(this.#later);
		if (this.#waits && takenNow().bottom > this.taken.bottom) this.#later = setTimeout(this.#moved, pan);
		else this.#moved();
		// A window of another shape is one whatever the keyboard does.
		this.#tell(this.taken);
	};
	#moved = () => {
		clearTimeout(this.#later);
		cancelAnimationFrame(this.#frame);
		const [from, to] = [this.taken, takenNow()];
		const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
		if (still || Math.abs(to.top - from.top) + Math.abs(to.bottom - from.bottom) < 1) return this.#tell(to);
		const started = performance.now();
		const step = (now: number) => {
			const left = 1 - Math.min(1, Math.max(0, now - started) / glide);
			const between = (a: number, b: number) => b + (a - b) * left ** 3;
			this.#tell({ top: between(from.top, to.top), bottom: between(from.bottom, to.bottom) });
			if (left > 0) this.#frame = requestAnimationFrame(step);
		};
		step(started);
	};
}

let keyboard: Keyboard | undefined;

/** Calls `heard` whenever the window, or how much of it the keyboard leaves, is another size. */
export function onWindowRoom(heard: () => void): () => void {
	return (keyboard ??= new Keyboard()).listen(heard);
}

/** What the keyboard takes off each end of what is fixed to the window. */
export function keyboardTaken(): Taken {
	return (keyboard ??= new Keyboard()).current;
}

/** What is taken off each edge of what is fixed to the window: the safe area, and what the keyboard has done. */
export function windowInsets(): Insets {
	const safe = safeArea();
	const { top, bottom } = keyboardTaken();
	return { ...safe, top: Math.max(safe.top, top), bottom: Math.max(safe.bottom, bottom) };
}

/** How far in from each edge of the window this is. */
export function windowEdges(host: Rect): Insets {
	const whole = fixedToWindow().getBoundingClientRect();
	const at = { left: host.left - whole.left, top: host.top - whole.top, right: host.right - whole.left, bottom: host.bottom - whole.top };
	return edgesFromRoot(at, { width: whole.width, height: whole.height });
}
