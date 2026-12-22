import { expect, it } from 'vitest';
import { colourPieces, colourStops, type ColourStop, type ScaleColours } from './scale-colours.ts';

const green = '#0a0';
const amber = '#fa0';
const red = '#d00';
const accent = 'var(--k-colour-primary)';

const tachometer = (smoothing = 0): ScaleColours => ({
	bands: [
		{ from: 8000, colour: red },
		{ from: 0, colour: green },
		{ from: 6000, colour: amber },
	],
	smoothing,
});

function expectStops(actual: ColourStop[], expected: ColourStop[]) {
	expect(actual.map((it) => it[1])).toEqual(expected.map((it) => it[1]));
	actual.forEach(([at], i) => expect(at).toBeCloseTo(expected[i]![0], 6));
}

it('puts a band where its values are on the dial’s own scale, whatever order they come in', () => {
	expectStops(colourStops(tachometer(), [0, 10_000]), [[0, green], [0.6, green], [0.6, amber], [0.8, amber], [0.8, red], [1, red]]);
	expectStops(colourStops(tachometer(), [5000, 10_000]), [[0, green], [0.2, green], [0.2, amber], [0.6, amber], [0.6, red], [1, red]]);
});

it('leaves what no band covers in the theme’s colour', () => {
	expectStops(colourStops({ bands: [{ from: 8000, colour: red }] }, [0, 10_000]), [[0, accent], [0.8, accent], [0.8, red], [1, red]]);
	expectStops(colourStops({ bands: [{ from: 20, until: 24, colour: green }] }, [10, 30]), [[0, accent], [0.5, accent], [0.5, green], [0.7, green], [0.7, accent], [1, accent]]);
	expectStops(colourStops({ bands: [] }, [0, 1]), [[0, accent], [1, accent]]);
});

it('cuts a band short at the next, and holds one past an end at it', () => {
	const overlapping = { bands: [{ from: 0, until: 80, colour: green }, { from: 50, colour: red }] };
	expectStops(colourStops(overlapping, [0, 100]), [[0, green], [0.5, green], [0.5, red], [1, red]]);
	const past = { bands: [{ from: -50, colour: amber }, { from: 150, colour: red }] };
	expectStops(colourStops(past, [0, 100]), [[0, amber], [1, amber]]);
});

it('blends an edge as far as half way into the narrower side', () => {
	expectStops(colourStops(tachometer(1), [0, 10_000]), [[0, green], [0.5, green], [0.7, amber], [0.7, amber], [0.9, red], [1, red]]);
	expectStops(colourStops(tachometer(0.5), [0, 10_000]), [[0, green], [0.55, green], [0.65, amber], [0.75, amber], [0.85, red], [1, red]]);
});

it('spreads a gradient evenly, and one colour is one colour', () => {
	expectStops(colourStops([green, amber, red], [0, 1]), [[0, green], [0.5, amber], [1, red]]);
	expectStops(colourStops(green, [0, 10]), [[0, green]]);
	expect(() => colourStops([], [0, 1])).toThrow(/gradient/);
});

it('is painted in pieces that meet, as far as it is filled', () => {
	const bands = colourPieces(colourStops(tachometer(), [0, 10_000]), 0.7, 0.01);
	expect(bands.map((it) => it.colour)).toEqual([green, amber]);
	expect(bands[1]).toMatchObject({ from: 0.6, to: 0.7 });
	expect(colourPieces([[0, green]], 0.4, 0.01)).toEqual([{ from: 0, to: 0.4, colour: green }]);

	const blend = colourPieces(colourStops([green, red], [0, 1]), 0.5, 0.1);
	expect(blend).toHaveLength(5);
	blend.slice(1).forEach((piece, i) => expect(piece.from).toBeCloseTo(blend[i]!.to, 6));
	expect(blend[0]!.colour).toBe(`color-mix(in srgb, ${red} 5%, ${green})`);
	expect(blend.at(-1)!.to).toBe(0.5);
});
