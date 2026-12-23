import { SpringValue } from '../theme/spring-value.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';
import type { Point, Rect } from './anchoring.ts';
import type { SolidTone } from './coachmark-look.ts';
import { toneBetween, toneSolid } from './coachmark-look.ts';
import { innerTour, type CoachmarkTour, type TourStep } from './coachmark-tour.svelte.ts';
import { ballAt, centreOf, eased, pointBetween, rectBetween, tipOf } from './spotlight.ts';

/** How long a step has to turn up, once the page it is on has. */
const grace = 1500;

const frame = () => new Promise<number>(requestAnimationFrame);

/** The ball between two marks, and how much of one it is: 0 the whole mark, 1 a ball. */
export interface Ball {
	rect: Rect;
	tone: SolidTone;
	ballness: number;
}

/**
 * Where a tour's spotlight is between two steps: the one it is leaving, the one it is
 * coming to, and how far each has got. What a walk had got to when the reader went on
 * is where the next sets off from, so that Next pressed twice turns the mark round.
 */
export class TourWalk {
	/** The step it is on, or coming to. */
	showing = $state.raw<TourStep>();
	leaving = $state.raw<TourStep>();
	/** How far `leaving` has gone, `showing` has come, and the ball has got between them. */
	out = $state(1);
	arrival = $state(1);
	zip = $state(1);

	readonly #out = new SpringValue(1, { onframe: () => (this.out = this.#out.value) });
	readonly #arrival = new SpringValue(1, { onframe: () => (this.arrival = this.#arrival.value) });
	readonly #zip = new SpringValue(1, { onframe: () => (this.zip = this.#zip.value) });
	readonly #tour: CoachmarkTour;
	readonly #motion: ThemeMotion;

	#from: { at: Point; tone: SolidTone } | undefined;
	/** Where the ball was last drawn. */
	#ball: { at: Point; tone: SolidTone } | undefined;
	/** A ball turned round on its way waits where it was, and not at the step it never came to. */
	#parked: { at: Point; tone: SolidTone } | undefined;
	#started = false;
	#latest = 0;

	constructor(tour: CoachmarkTour, motion: ThemeMotion) {
		this.#tour = tour;
		this.#motion = motion;
	}

	stop(): void {
		this.#latest++;
		for (const each of [this.#out, this.#arrival, this.#zip]) each.stop();
	}

	/** Takes the spotlight to a step, from wherever it is. */
	async to(id: string, morphs: boolean): Promise<void> {
		this.stop();
		const walk = this.#latest;
		/** Whether the tour has gone somewhere else since. */
		const over = () => walk !== this.#latest;
		const motion = this.#motion;
		const tour = innerTour(this.#tour);

		const now = this.showing;
		if (now?.words.id === id && tour.has(now)) {
			this.#zip.snapTo(1);
			await this.#arrival.animateTo(1, motion.tween('default'));
			return;
		}
		if (now) {
			// What had come goes from as far as it got.
			if (this.zip < 1) this.#parked = this.#ball;
			this.leaving = now;
			this.showing = undefined;
			this.#out.snapTo(1 - Math.min(1, this.arrival));
		}
		// A morph's mark is a ball before it sets off. One that fades waits for the other to cross with.
		if (morphs && this.leaving && this.out < 1) {
			await this.#out.animateTo(1, motion.tween('exit'));
			if (over()) return;
		}

		const step = await this.#find(id, over);
		if (over()) return;
		if (!step) {
			if (!morphs && this.leaving) {
				await this.#out.animateTo(1, motion.tween('exit'));
				if (over()) return;
				this.leaving = undefined;
			}
			tour.passOver(id);
			return;
		}

		const from = this.leaving;
		const first = !this.#started && !from && !this.#parked;
		this.#started = true;
		if (morphs && from && !first) {
			// Before the next step is there, or the ball is drawn at it for a frame, and then comes back to set off.
			this.#from = this.#parked ?? (from.bubble ? { at: tipOf(from.bubble, from.hole), tone: toneSolid(from.words.tone) } : this.#ball);
			this.#parked = undefined;
			this.#zip.snapTo(0);
		}
		this.#arrival.snapTo(first ? 1 : 0);
		this.showing = step;
		if (first) return;

		if (!morphs) {
			// By one movement, so that at every frame as much has come of one as has gone of the other.
			const by = motion.tween('default');
			if (from?.ready) void this.#out.animateTo(1, by);
			else this.#out.snapTo(1);
			await this.#arrival.animateTo(1, by);
			if (over()) return;
			this.leaving = undefined;
			this.#zip.snapTo(1);
			return;
		}
		if (from) {
			// Placed before it can be gone to.
			await frame();
			await frame();
			if (over()) return;
			this.leaving = undefined;
			await this.#zip.animateTo(1, motion.spring('snappy'));
			if (over()) return;
		} else {
			this.#zip.snapTo(1);
		}
		await this.#arrival.animateTo(1, motion.spring('snappy'));
	}

	/** Where the ball is now, if there is one. */
	ball(): Ball | undefined {
		const { showing, leaving } = this;
		let ball: Ball | undefined;
		if (leaving && !showing) {
			if (this.#parked) ball = { rect: ballAt(this.#parked.at), tone: this.#parked.tone, ballness: 1 };
			else if (leaving.bubble) {
				const gone = eased(this.out);
				ball = { rect: rectBetween(leaving.bubble, ballAt(tipOf(leaving.bubble, leaving.hole)), gone), tone: toneSolid(leaving.words.tone), ballness: gone };
			}
		} else if (showing && this.zip < 1 && this.#from) {
			const { at, tone } = this.#from;
			// Not placed yet, it waits where it set off from.
			const to = showing.bubble ? tipOf(showing.bubble, showing.hole) : at;
			ball = { rect: ballAt(pointBetween(at, to, this.zip)), tone: toneBetween(tone, toneSolid(showing.words.tone), this.zip), ballness: 1 };
		} else if (showing?.bubble && this.arrival < 1) {
			const come = eased(this.arrival);
			ball = { rect: rectBetween(ballAt(tipOf(showing.bubble, showing.hole)), showing.bubble, come), tone: toneSolid(showing.words.tone), ballness: 1 - come };
		}
		if (ball) this.#ball = { at: centreOf(ball.rect), tone: ball.tone };
		return ball;
	}

	/** The step, once it is there and in view, or nothing if it hasn't come in time. */
	async #find(id: string, over: () => boolean): Promise<TourStep | undefined> {
		const tour = innerTour(this.#tour);
		let since: number | undefined;
		while (true) {
			const step = tour.find(id);
			if (step) {
				await this.#show(step, over);
				if (over() || step.ready) return step;
			}
			const now = await frame();
			if (over()) return undefined;
			// A page can take longer to come than anyone would wait for a control that isn't on it.
			if (tour.travelling) since = undefined;
			else if (now - (since ??= now) > grace) return undefined;
		}
	}

	/** Scrolls to a step that isn't all in view, and waits for it to come to rest. */
	async #show(step: TourStep, over: () => boolean): Promise<void> {
		if (!step.place || (await inView(step.element))) return;
		if (over()) return;
		step.element.scrollIntoView({ block: 'center', inline: 'nearest', behavior: this.#motion.reduceMotion ? 'instant' : 'smooth' });
		let [before, still] = ['', 0];
		for (const until = performance.now() + grace; still < 6 && performance.now() < until; ) {
			await frame();
			if (over()) return;
			const at = step.bounds();
			const now = at ? `${at.left} ${at.top}` : '';
			still = now === before ? still + 1 : 0;
			before = now;
		}
	}
}

/** Whether all of it can be seen, past everything it scrolls in, or as much of it as the window has room for. */
function inView(element: Element): Promise<boolean> {
	return new Promise((resolve) => {
		const looking = new IntersectionObserver((entries) => {
			looking.disconnect();
			const { intersectionRatio, intersectionRect, rootBounds } = entries.at(-1)!;
			resolve(intersectionRatio > 0.99 || (rootBounds !== null && intersectionRect.height >= rootBounds.height - 1));
		});
		looking.observe(element);
	});
}
