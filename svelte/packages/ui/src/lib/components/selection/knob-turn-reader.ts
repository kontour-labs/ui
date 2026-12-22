import { clamp } from '../../interaction/clamp.ts';
import type { Point } from '../display/dial.ts';

/** Nearer the middle than this share of the radius, an angle is mostly noise. */
const reachShare = 0.3;
/** What it goes round before it is a turn: this share of the radius, and this many degrees. */
const decideArc = 0.25;
const decideSweep = 12;
/** How much of its own arc its path has to bend by. A straight line past the middle sweeps an angle too, and doesn't bend. */
const decideCurve = 0.5;
/** A drag that starts to go round is a turn after all, once it has done so for longer. */
const promoteArc = Math.PI / 3;
const promoteSweep = 45;
const promoteCurve = 0.6;
/** How much of a drag has to be along the notch's own way for it to be pulling the notch. */
const pullShare = 0.5;
const atEnd = 0.001;
const trimAfter = 64;

const up: Point = { x: 0, y: -1 };
const right: Point = { x: 1, y: 0 };

const less = (a: Point, b: Point): Point => ({ x: a.x - b.x, y: a.y - b.y });
const dot = (a: Point, b: Point) => a.x * b.x + a.y * b.y;
const lengthOf = (a: Point) => Math.hypot(a.x, a.y);

/** From one direction to another, in degrees clockwise, the short way round. */
export function turnBetween(from: Point, to: Point): number {
	const by = ((Math.atan2(to.y, to.x) - Math.atan2(from.y, from.x)) * 180) / Math.PI;
	return by > 180 ? by - 360 : by < -180 ? by + 360 : by;
}

export interface TurnStart {
	at: Point;
	centre: Point;
	radius: number;
	/** The angle its scale starts at, and how far round it goes. */
	start: number;
	sweep: number;
	/** Where the knob is, from 0 to 1. */
	fraction: number;
	/** How far a straight drag goes to take it from one end to the other. */
	travel: number;
	/** The least a finger goes before it is said which of the two it is doing. */
	decideAfter: number;
}

interface Sample {
	at: Point;
	/** How far the finger had gone by here, and how far round. */
	travelled: number;
	swept: number;
	inReach: boolean;
}

/**
 * What a finger on a knob means, which is one of two things: a straight drag, up
 * or right for more, or going round it. Neither is asked for. The first few
 * pixels are read as a drag where the two agree and not at all where they don't,
 * and what was held back is paid once it is plain which it is. So it never goes
 * the wrong way first.
 */
export class KnobTurnReader {
	#mode: 'undecided' | 'drag' | 'turn' = 'undecided';
	#from!: TurnStart;
	#reach = 0;
	#decideAfter = 0;
	#pointer: Point = { x: 0, y: 0 };
	/** What has been answered so far, and what turning would have answered. */
	#given = 0;
	#turned = 0;
	#axis = up;
	#sense = 1;
	#path: Sample[] = [];

	start(from: TurnStart): void {
		this.#mode = 'undecided';
		this.#from = { ...from, fraction: clamp(from.fraction) };
		this.#reach = from.radius * reachShare;
		this.#decideAfter = Math.max(from.decideAfter, from.radius * decideArc);
		this.#pointer = from.at;
		this.#given = 0;
		this.#turned = 0;
		this.#path = [{ at: from.at, travelled: 0, swept: 0, inReach: lengthOf(less(from.at, from.centre)) >= this.#reach }];
	}

	/** How much of the scale the knob goes by, for the finger being here now. */
	move(to: Point): number {
		const { centre, sweep, travel } = this.#from;
		const from = this.#pointer;
		const last = this.#path.at(-1)!;
		this.#pointer = to;
		const a = less(from, centre);
		const b = less(to, centre);
		const inReach = lengthOf(a) >= this.#reach && lengthOf(b) >= this.#reach;
		const degrees = inReach ? turnBetween(a, b) : 0;
		const travelled = last.travelled + lengthOf(less(to, from));
		this.#path.push({ at: to, travelled, swept: last.swept + degrees, inReach });

		if (this.#mode === 'turn') return degrees / sweep;
		if (this.#mode === 'drag') {
			const start = this.#windowStart();
			if (this.#goingRound(start, promoteSweep, promoteCurve)) this.#mode = 'turn';
			if (start >= trimAfter) this.#path.splice(0, start);
			return (this.#sense * dot(less(to, from), this.#axis)) / travel;
		}
		this.#turned += degrees / sweep;
		const dragged = this.#draggedSoFar();
		const agree = !dragged || !this.#turned || Math.sign(dragged) === Math.sign(this.#turned);
		const out = agree ? this.#settle(dragged) : 0;
		if (travelled < this.#decideAfter) return out;
		if (this.#goingRound(0, decideSweep, decideCurve)) {
			this.#mode = 'turn';
			return out + this.#settle(this.#turned);
		}
		this.#decideDrag();
		return out + this.#settle(this.#draggedSoFar());
	}

	/** How much of the scale a second it was let go at, or `undefined` for too slow to be a throw. The speeds are in pixels a second. */
	release(velocity: Point, slowest: number): number | undefined {
		const { centre, sweep, travel } = this.#from;
		if (this.#mode === 'turn') {
			const arm = less(this.#pointer, centre);
			const distance = lengthOf(arm);
			if (distance < this.#reach) return undefined;
			const across = arm.x * velocity.y - arm.y * velocity.x;
			if (Math.abs(across) / distance < slowest) return undefined;
			return ((across / distance ** 2) * 180) / Math.PI / sweep;
		}
		if (this.#mode === 'undecided') this.#decideDrag();
		const speed = dot(velocity, this.#axis);
		return Math.abs(speed) < slowest ? undefined : (this.#sense * speed) / travel;
	}

	#settle(total: number): number {
		const owed = total - this.#given;
		this.#given = total;
		return owed;
	}

	#draggedSoFar(): number {
		const net = less(this.#pointer, this.#path[0]!.at);
		if (lengthOf(net) < 1) return 0;
		const [axis, sense] = this.#dragOf(net);
		return (sense * dot(net, axis)) / this.#from.travel;
	}

	#decideDrag(): void {
		this.#mode = 'drag';
		const net = less(this.#pointer, this.#path[0]!.at);
		[this.#axis, this.#sense] = this.#dragOf(lengthOf(net) < 1 ? up : net);
	}

	/**
	 * Which way it is going, and whether that is more or less. Up and right are
	 * more, unless the notch is at the end of the scale and is being pulled back
	 * from it: up, from the bottom right.
	 */
	#dragOf(net: Point): [axis: Point, sense: number] {
		const { fraction, start, sweep } = this.#from;
		const axis = Math.abs(net.y) >= Math.abs(net.x) ? up : right;
		const forward = Math.sign(dot(net, axis)) || 1;
		const notch = ((start + sweep * fraction) * Math.PI) / 180;
		const pulling = dot(net, { x: -Math.sin(notch), y: Math.cos(notch) }) / lengthOf(net);
		const stuck = (pulling > 0 && fraction >= 1 - atEnd) || (pulling < 0 && fraction <= atEnd);
		const way = Math.abs(pulling) < pullShare || stuck ? forward : Math.sign(pulling);
		return [axis, way * forward];
	}

	/** Whether the path since a sample bends as far as going round would bend it. */
	#goingRound(from: number, leastSweep: number, leastCurve: number): boolean {
		const path = this.#path;
		const last = path.length - 1;
		if (last - from < 2 || path.slice(from).some((it) => !it.inReach)) return false;
		const swept = path[last]!.swept - path[from]!.swept;
		if (Math.abs(swept) < leastSweep) return false;
		const halfway = (path[from]!.travelled + path[last]!.travelled) / 2;
		let middle = from + 1;
		while (middle < last - 1 && path[middle]!.travelled < halfway) middle++;
		const first = less(path[middle]!.at, path[from]!.at);
		const second = less(path[last]!.at, path[middle]!.at);
		if (lengthOf(first) < 1 || lengthOf(second) < 1) return false;
		const heading = turnBetween(first, second);
		return heading * swept > 0 && heading / (swept / 2) >= leastCurve;
	}

	/** Where the last sixth of a turn began: a drag is judged by what it has done lately. */
	#windowStart(): number {
		const path = this.#path;
		const window = Math.max(lengthOf(less(this.#pointer, this.#from.centre)) * promoteArc, this.#reach);
		const end = path.at(-1)!.travelled;
		let start = path.length - 1;
		while (start > 0 && end - path[start - 1]!.travelled <= window) start--;
		return start;
	}
}
