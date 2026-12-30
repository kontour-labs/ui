import { describe, expect, it } from 'vitest';
import fixture from '../../../../../../design/fixtures/sheet-wheel.json' with { type: 'json' };
import { WheelTurns } from './sheet-wheel.ts';

interface Case {
	name: string;
	at: number;
	turns: number[][];
	ends: number;
	scrolled: number | boolean;
	moves?: number;
	content?: number;
	owned?: boolean;
}

/** A sheet with a list in it, as far as a wheel is concerned. */
function play(each: Case) {
	const { moves, content, owned } = { ...fixture.defaults, ...each };
	const turns = new WheelTurns();
	let [now, at, scrolled, lands] = [0, each.at, content, -Infinity];
	for (const [gap, by, times = 1] of each.turns) {
		for (let i = 0; i < times; i++) {
			now += gap!;
			const to = at + Math.sign(by!);
			let turn = turns.turn(now, by!, now < lands, to >= 0 && to <= 2, now < lands && at === 2 && by! > 0);
			if (turn === 'ask') {
				if (owned || (by! < 0 && scrolled > 0)) {
					turns.leave();
					turn = 'content';
				} else turn = turns.claim() ? 'step' : 'hold';
			}
			if (turn === 'content') scrolled = Math.max(0, scrolled + by!);
			if (turn === 'step') [at, lands] = [to, now + moves];
		}
	}
	return { ends: at, scrolled };
}

describe('a wheel over a sheet', () => {
	it.each(fixture.cases as Case[])('$name', (each) => {
		const { ends, scrolled } = play(each);
		expect(ends).toBe(each.ends);
		expect(each.scrolled === true ? scrolled > 0 : scrolled).toBe(each.scrolled);
	});
});
