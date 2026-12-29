import type { FillPattern, IconSource } from '@kontour-labs/ui';
import { BarFrame, barFraction, barPath, cellBand } from './bars.ts';
import { focusOn, isOpened, rangeRect, type MarkedRange, type MarkFocus } from './focus.ts';
import { Mapper, pinStart, regionRect, type ChartFrame, type Words } from './frame.ts';
import { sampleAt } from './interpolate.ts';
import { lookOf, rampAt, toneColour, type ChartColours, type SeriesLook } from './looks.ts';
import { hits, type Obstacles, type obstaclesOf } from './obstacles.ts';
import { dashArray, decimate, heightOf, linePath, rectPath, runPath, stemPath, symbolPath, widthOf, type Point, type Rect } from './paths.ts';
import { placeAxis, shadeOf, type Layer, type ResolvedChart } from './resolve.ts';

/** The size of a point's symbol. */
export const pointSize = 7;
/** Between a heat map's cells, and a pie's sectors. */
export const markGap = 2;

/** One thing to draw as SVG, in the chart's pixels. */
export interface Drawn {
	d: string;
	fill?: string;
	/** Over its fill. */
	pattern?: FillPattern;
	/** What the pattern is drawn in, where that isn't the chart's `patternInk`. */
	ink?: string;
	stroke?: string;
	strokeWidth?: number;
	dash?: string;
	opacity?: number;
	/** The part of it inside a marked range, or outside. */
	cut?: 'inside' | 'outside';
}

/** Some words to put on a chart: at `x`, `y`, which is their start, their middle or their end each way. */
export interface Written {
	words: Words;
	x: number;
	y: number;
	/** 0 for their left edge, 0.5 for the middle, 1 for the right. */
	alignX: number;
	alignY: number;
	style: 'label' | 'title';
	/** Which of its axis's labels, or which reference's: what moves a chart in a test. */
	of: 'x' | 'y' | 'yEnd' | 'rule' | 'region' | 'cell';
	opacity?: number;
	/** On the chart's ground, over a rule or hatching. */
	backed?: boolean;
	/** The shade behind it, which it has to read on. */
	on?: string;
}

export interface DrawnPin {
	words?: Words;
	icon?: IconSource;
	colour: string;
	left: number;
	top: number;
	width: number;
	height: number;
	/** From its foot to the top of the plot. */
	stem: { at: number; height: number; width: number; dash?: string };
}

/** A frame of a chart, from the back to the front. */
export interface Scene {
	behind: Drawn[];
	/** Held to the plot. */
	marks: Drawn[];
	written: Written[];
	pins: DrawnPin[];
	/** The selection, over everything. */
	over: Drawn[];
	/** What `cut` is by. */
	inside?: Rect;
}

export interface DrawOptions {
	colours: ChartColours;
	/** Whether series are told apart by dashes, symbols and hatching as well. */
	patterns: boolean;
	highContrast: boolean;
	lineWidth: number;
	hairline: number;
	/** The theme's smallest corner. */
	corner: number;
	/** How far the marks have faded in, for one that appears under reduced motion. */
	alpha?: number;
	selected?: number;
	/** What the chart is on its way to, which says where the words go. On each frame of the way the data under them is somewhere else. */
	settled?: ResolvedChart;
	marked?: MarkedRange;
	/** The range marked, or the one that was, while what it left out comes back. */
	focused?: MarkedRange;
	focusing?: number;
	obstacles: typeof obstaclesOf;
}

const regionOpacity = 0.12;
const regionPatternOpacity = 0.35;
/** Lighter than an area. An area is a value, and a band a range. */
const bandOpacity = 0.22;
const markedOpacity = 0.16;
const selectionOpacity = 0.1;
/** Of a mark that others are read through. */
const solidOpacity = 0.85;
const overlappingOpacity = 0.3;
/** How wide a whisker's cap is, beside its box. */
const whiskerCap = 0.5;

/** Whether a selected place is a wash behind what stands there and not a line through it, which would cut a bar in two. */
export const selectsBands = (chart: ResolvedChart): boolean =>
	!chart.horizontal && !chart.cells && chart.layers.some(({ mark }) => mark.kind === 'bar' || mark.kind === 'box');

/** Whether a range along categories takes one by its band, and not by its place: where a mark is as wide as that. */
export const takesBands = (chart: ResolvedChart): boolean =>
	chart.layers.some(({ mark }) => mark.kind === 'bar' || mark.kind === 'box' || mark.kind === 'cell' || mark.kind === 'rectangle');

const lineOf = (x1: number, y1: number, x2: number, y2: number) => `M${x1} ${y1}L${x2} ${y2}`;

/** Everything in one frame. `frame` is where, and `chart` what: a chart on its way from one set of data to the next. */
export function drawChart(frame: ChartFrame, chart: ResolvedChart, options: DrawOptions): Scene {
	const { colours, patterns, highContrast, lineWidth, hairline, corner, alpha = 1, selected, settled = chart, marked, focusing = 0, obstacles } = options;
	const m = new Mapper(frame, chart.x, chart.y, chart.yEnd);
	const { plot, rtl } = frame;
	const behind: Drawn[] = [];
	const over: Drawn[] = [];
	const rule = hairline * 1.5;
	const across = (y: number) => lineOf(plot.left, y, plot.right, y);
	const upright = (x: number) => lineOf(x, plot.top, x, plot.bottom);

	for (const [axis, draw, at, low, high] of [
		[chart.y, across, (it: number) => m.py(it), plot.top, plot.bottom],
		[chart.x, upright, (it: number) => m.px(it), plot.left, plot.right],
	] as const) {
		if (!axis.showGridlines || axis.kind === 'category') continue;
		const lines = axis.ticks.map(at).filter((it) => it >= low - 0.5 && it <= high + 0.5);
		if (lines.length) behind.push({ d: lines.map(draw).join(''), stroke: colours.grid, strokeWidth: hairline });
	}

	// What values are measured from: zero where it is on the axis, or the edge. A
	// stream's middle isn't a zero, and a heat map stands on nothing.
	if (!chart.y.centred && !chart.cells) {
		const zero = chart.horizontal
			? upright(chart.x.low <= 0 && chart.x.high >= 0 ? m.px(0) : rtl ? plot.right : plot.left)
			: across(chart.y.kind === 'number' && chart.y.low <= 0 && chart.y.high >= 0 ? m.py(0) : plot.bottom);
		behind.push({ d: zero, stroke: colours.axis, strokeWidth: hairline });
	}

	for (const region of chart.regions) {
		const d = rectPath(regionRect(region, m.up(region.onEnd), chart), corner);
		const colour = lookOf(0, [colours.selection], false, region.style).colour;
		if (!d) continue;
		behind.push({ d, fill: colour, opacity: regionOpacity });
		// In its own colour: a series' ink is the ground's, to cut into a solid fill, and couldn't be seen on a wash.
		const { pattern, line } = region.style ?? {};
		if (pattern && pattern !== 'solid') behind.push({ d, pattern, ink: colour, opacity: regionPatternOpacity });
		// Edged where its style has a line, and with patterns on, so that it is a shape and not only a tint.
		if (line) behind.push({ d, stroke: colour, strokeWidth: rule, dash: dashArray(line, hairline * 2) });
		else if (patterns) behind.push({ d, stroke: colour, strokeWidth: hairline });
	}

	// Under the marks they are a reference for, so that a point on a target is the
	// point and not the dash through it.
	const inset = frame.gap / 2;
	const pins: DrawnPin[] = [];
	chart.rules.forEach(({ x, y, style, tone, onEnd }, index) => {
		const colour = tone ? toneColour(tone, colours) : lookOf(0, [colours.axis], false, style).colour;
		const line = { stroke: colour, strokeWidth: rule, dash: dashArray(style?.line ?? 'dashed', hairline * 2) };
		if (y !== undefined) behind.push({ d: across(m.up(onEnd).py(y)), ...line });
		if (x === undefined) return;
		const at = m.px(x);
		behind.push({ d: upright(at), ...line });
		const pin = frame.rulePins[index];
		if (!pin) return;
		const width = pin.width + inset * 2;
		const bottom = plot.top - inset - pin.row * (frame.pinHeight + inset);
		pins.push({ words: pin.words, icon: pin.icon, colour, left: pinStart(at, width, plot.left, frame.width), top: bottom - frame.pinHeight, width, height: frame.pinHeight, stem: { at, height: plot.top - bottom, width: rule, dash: line.dash } });
	});

	if (marked) behind.push(...drawRange(marked, chart, m, options));

	const place = placeAxis(chart);
	const bandRect = (at: number) => {
		const half = cellBand(place, chart.step, m.unitX) / 2;
		return { left: m.px(at) - half, right: m.px(at) + half, top: plot.top, bottom: plot.bottom };
	};
	if (selected !== undefined && selectsBands(chart)) {
		const d = rectPath(bandRect(selected), corner);
		// The labels' ink, which stands off a dark ground by as much as off a light one.
		behind.push({ d, fill: colours.label, opacity: selectionOpacity });
		if (patterns) behind.push({ d, stroke: colours.selection, strokeWidth: rule });
	}

	const focus = focusOn(options.focused ?? marked, focusing, chart, m, highContrast);
	const marks = drawMarks(chart, m, focus, { ...options, alpha });

	const found = frame.regionLabels.some(Boolean) || frame.ruleLabels.some(Boolean);
	const settledMapper = settled === chart ? m : new Mapper(frame, settled.x, settled.y, settled.yEnd);
	const data = found ? obstacles(settled, settledMapper, pointSize) : undefined;
	const written = [...writeReferences(frame, chart, m, settled, settledMapper, data, hairline), ...writeCells(frame, chart, m, options, focus, alpha), ...writeAxes(frame, m)];

	if (selected !== undefined) {
		if (chart.cells && !chart.horizontal) {
			// Round its cells. A line down the middle would cross out what is written in them.
			const d = rectPath(bandRect(selected), corner);
			over.push({ d, stroke: colours.ground, strokeWidth: rule * 3 }, { d, stroke: colours.selection, strokeWidth: rule * 2 });
		} else if (chart.horizontal) over.push({ d: across(m.py(selected)), stroke: colours.selection, strokeWidth: rule });
		else {
			if (!selectsBands(chart)) over.push({ d: upright(m.px(selected)), stroke: colours.selection, strokeWidth: rule });
			over.push(...ringsAt(chart, selected, m, options));
		}
	}
	return { behind, marks, written, pins, over, inside: focus && cutRect(focus, frame) };
}

/** On whole pixels, so that the two parts of a line meet on the edge of one and not across it. */
const cutRect = ({ rect, boxed }: MarkFocus, { height }: ChartFrame): Rect => ({
	left: Math.floor(rect.left),
	right: Math.ceil(rect.right),
	top: boxed ? Math.floor(rect.top) : 0,
	bottom: boxed ? Math.ceil(rect.bottom) : height,
});

/** A range the reader has marked: behind the marks as a region is, and always with an edge, which is what they are dragging. */
function drawRange(marked: MarkedRange, chart: ResolvedChart, m: Mapper, { colours, hairline, corner }: DrawOptions): Drawn[] {
	const { plot } = m.frame;
	const { rect: whole } = rangeRect(marked, chart, m);
	const rect = { left: Math.max(whole.left, plot.left), top: Math.max(whole.top, plot.top), right: Math.min(whole.right, plot.right), bottom: Math.min(whole.bottom, plot.bottom) };
	const [width, height] = [widthOf(rect), heightOf(rect)];
	const edge = { stroke: colours.selection, strokeWidth: hairline * 1.5 };
	if (width > 0 && height > 0) {
		const d = rectPath(rect, corner);
		return [{ d, fill: colours.selection, opacity: markedOpacity }, { d, ...edge }];
	}
	// Off the plot, as one kept while the data changed can be.
	if (isOpened(marked) || width < 0 || height < 0) return [];
	// A box at a point is the two edges it opens from.
	if (width === 0 && height === 0) return [{ d: lineOf(rect.left, plot.top, rect.left, plot.bottom) + lineOf(plot.left, rect.top, plot.right, rect.top), ...edge }];
	return [{ d: lineOf(rect.left, rect.top, rect.right, rect.bottom), ...edge }];
}

/** A ring round each line's value at the selected place, and only where the line is. */
function ringsAt(chart: ResolvedChart, selected: number, m: Mapper, { colours, patterns }: DrawOptions): Drawn[] {
	return chart.layers.flatMap((layer) => {
		const { mark, across, up, values, slot, series } = layer;
		if (mark.kind !== 'line' && mark.kind !== 'area') return [];
		if (!across.length || selected < Math.min(...across) || selected > Math.max(...across)) return [];
		if (mark.kind === 'area' && mark.stacking !== 'none' && mark.stacking !== 'grouped') {
			// With nothing in it there, its ring would be on the edge of the one under it.
			const at = across.indexOf(selected);
			if (at >= 0 && !values[at]) return [];
		}
		const value = sampleAt(across, up, selected);
		if (Number.isNaN(value)) return [];
		const centre = { x: m.px(selected), y: m.up(mark.onEnd).py(value) };
		const { colour } = lookOf(slot, colours.series, patterns, mark.style, series.style);
		return [
			{ d: symbolPath('circle', centre, pointSize * 1.8), fill: colours.ground },
			{ d: symbolPath('circle', centre, pointSize * 1.2), fill: colour },
		];
	});
}

type MarkOptions = DrawOptions & { alpha: number };

function drawMarks(chart: ResolvedChart, whole: Mapper, focus: MarkFocus | undefined, options: MarkOptions): Drawn[] {
	const { colours, patterns, alpha, lineWidth, hairline, corner } = options;
	const bars = new BarFrame(chart, whole, corner);
	const drawn: Drawn[] = [];

	/** Each mark for itself, or with a range marked, those outside it faded and then those inside whole. */
	const byFocus = (layer: Layer, held: (index: number, focus: MarkFocus) => boolean, draw: (indices: number[], opacity: number) => void) => {
		const all = [...layer.across.keys()];
		const opacity = alpha * layer.opacity;
		if (!focus) return draw(all, opacity);
		draw(all.filter((i) => !held(i, focus)), opacity * focus.faded);
		draw(all.filter((i) => held(i, focus)), opacity);
	};
	/** A line or an area is cut where the range is. */
	const split = (layer: Layer, draw: (opacity: number, cut?: 'inside' | 'outside') => void) => {
		const opacity = alpha * layer.opacity;
		if (!focus) return draw(opacity);
		draw(opacity * focus.faded, 'outside');
		draw(opacity, 'inside');
	};
	const add = (d: string, rest: Omit<Drawn, 'd'>) => d && drawn.push({ d, ...rest });
	const fill = (d: string, look: SeriesLook, opacity: number, strength = 1, cut?: Drawn['cut']) => {
		add(d, { fill: look.colour, opacity: opacity * strength, cut });
		if (look.pattern !== 'solid') add(d, { pattern: look.pattern, opacity, cut });
	};
	const symbols = (layer: Layer, symbol: SeriesLook['symbol'], colour: string, m: Mapper) => {
		const at = (i: number) => ({ x: m.px(layer.across[i]!), y: m.py(layer.up[i]!) });
		const there = (i: number) => !Number.isNaN(layer.up[i]! + layer.across[i]!);
		byFocus(
			layer,
			(i, range) => holdsPoint(range, at(i)),
			(indices, opacity) => {
				const points = indices.filter(there).map(at);
				// A ring of the ground round each, so that two that overlap are still two.
				add(points.map((it) => symbolPath(symbol, it, pointSize + hairline * 3)).join(''), { fill: colours.ground, opacity });
				add(points.map((it) => symbolPath(symbol, it, pointSize)).join(''), { fill: colour, opacity });
			},
		);
	};

	for (const layer of chart.layers) {
		if (alpha * layer.opacity <= 0) continue;
		const { mark, across, up, base } = layer;
		const m = whole.up(mark.onEnd);
		const look = lookOf(layer.slot, colours.series, patterns, mark.style, layer.series.style);
		const stroke = { stroke: look.colour, strokeWidth: lineWidth, dash: dashArray(look.line, lineWidth) };
		const direction = m.frame.rtl ? -1 : 1;

		switch (mark.kind) {
			case 'line': {
				const points = up.map((value, i) => (Number.isNaN(value) ? undefined : { x: m.px(across[i]!), y: m.py(value) }));
				const d = linePath(decimate(points, widthOf(m.frame.plot)), mark.interpolation);
				split(layer, (opacity, cut) => add(d, { ...stroke, opacity, cut }));
				if (mark.showPoints || (patterns && chart.model.series.length > 1)) symbols(layer, look.symbol, look.colour, m);
				break;
			}
			case 'area':
			case 'band': {
				const { filled, edge } = areaPaths(layer, m);
				const strength = mark.kind === 'band' ? bandOpacity : mark.stacking === 'none' || mark.stacking === 'grouped' ? overlappingOpacity : solidOpacity;
				split(layer, (opacity, cut) => {
					fill(filled, look, opacity, strength, cut);
					// A band has no edge: the line drawn through it is the value.
					if (mark.kind === 'area') add(edge, { ...stroke, opacity, cut });
				});
				break;
			}
			case 'bar': {
				const { lying, band } = bars;
				const [places, tops] = lying ? [up, across] : [across, up];
				const thickness = bars.thickness(layer);
				const offset = band * barFraction * layer.groupOffset;
				const at = bars.at(layer);
				const open = mark.floating ? undefined : bars.openEnds(layer);
				const valueAt = (i: number) => (mark.floating ? (base![i]! + tops[i]!) / 2 : tops[i]!);
				const path = (i: number): string => {
					const [foot, top] = [at(base?.[i] ?? 0), at(tops[i]!)];
					if (Number.isNaN(top) || foot === top) return '';
					const centre = lying ? m.py(places[i]!) + offset : m.px(places[i]!) + offset * direction;
					const start = centre - thickness / 2;
					if (mark.floating) {
						const [a, b] = [Math.min(foot, top), Math.max(foot, top)];
						return rectPath(lying ? { left: a, right: b, top: start, bottom: start + thickness } : { left: start, right: start + thickness, top: a, bottom: b }, corner);
					}
					const way = lying ? (top >= foot ? 'right' : 'left') : top <= foot ? 'up' : 'down';
					const end = bars.endOver(layer, i, open![i]!);
					const far = end ? at(end.value) : top;
					const [from, to] = [Math.abs(far - top), Math.abs(far - foot)];
					// The end of a stack rounds the parts under it too, and one on its own is no rounder than it is long.
					const round = corner * (end?.open ?? open![i]!);
					return barPath(way, { start, thickness, end: far, from, to, corner: Math.min(round, to) });
				};
				byFocus(
					layer,
					(i, range) => range.reachesAcross(m.px(places[i]!) - band / 2, m.px(places[i]!) + band / 2) && range.holdsUp(m.py(valueAt(i))),
					(indices, opacity) => fill(indices.map(path).join(''), look, opacity),
				);
				break;
			}
			case 'point':
				symbols(layer, mark.symbol ?? look.symbol, look.colour, m);
				break;
			case 'rectangle': {
				const rect = (i: number): Rect => {
					const [x0, x1, y0, y1] = [m.px(across[i]!), m.px(layer.acrossEnd![i]!), m.py(up[i]!), m.py(layer.upEnd![i]!)];
					return { left: Math.min(x0, x1), right: Math.max(x0, x1), top: Math.min(y0, y1), bottom: Math.max(y0, y1) };
				};
				byFocus(
					layer,
					(i, range) => range.reachesAcross(rect(i).left, rect(i).right) && range.reachesUp(rect(i).top, rect(i).bottom),
					(indices, opacity) => fill(indices.map((i) => rectPath(rect(i), corner)).join(''), look, opacity, solidOpacity),
				);
				break;
			}
			case 'stem': {
				const ends = (i: number) => [m.py(base![i]!), m.py(up[i]!)] as const;
				byFocus(
					layer,
					(i, range) => range.holds(m.px(across[i]!), (ends(i)[0] + ends(i)[1]) / 2),
					(indices, opacity) =>
						add(indices.map((i) => (Number.isNaN(ends(i)[0] + ends(i)[1]) ? '' : stemPath(m.px(across[i]!), ...ends(i), lineWidth))).join(''), { fill: look.colour, opacity }),
				);
				break;
			}
			case 'box': {
				const band = cellBand(placeAxis(chart), chart.step, m.unitX);
				const thickness = band * barFraction * layer.groupWidth;
				const { box, values } = layer;
				if (!box || !base) break;
				const middle = (i: number) => m.px(across[i]!) + band * barFraction * layer.groupOffset * direction;
				byFocus(
					layer,
					(i, range) => range.reachesAcross(m.px(across[i]!) - band / 2, m.px(across[i]!) + band / 2) && range.holdsUp(m.py(values[i]!)),
					(every, opacity) => {
						const indices = every.filter((i) => !Number.isNaN(up[i]! + base[i]!));
						const side = (i: number) => ({ left: middle(i) - thickness / 2, right: middle(i) + thickness / 2 });
						const cap = (thickness * whiskerCap) / 2;
						add(indices.map((i) => stemPath(middle(i), m.py(up[i]!), m.py(box.high[i]!), lineWidth, cap) + stemPath(middle(i), m.py(base[i]!), m.py(box.low[i]!), lineWidth, cap)).join(''), {
							fill: look.colour,
							opacity,
						});
						fill(indices.map((i) => rectPath({ ...side(i), top: m.py(up[i]!), bottom: m.py(base[i]!) }, corner)).join(''), look, opacity, solidOpacity);
						// In the ground's colour, which reads on a hatched box too.
						add(indices.map((i) => rectPath({ ...side(i), top: m.py(values[i]!) - lineWidth / 2, bottom: m.py(values[i]!) + lineWidth / 2 })).join(''), { fill: colours.ground, opacity });
						const outliers = indices.flatMap((i) => (box.outliers[i] ?? []).map((value) => ({ x: middle(i), y: m.py(value) })));
						add(outliers.map((it) => symbolPath(look.symbol, it, pointSize + hairline * 3)).join(''), { fill: colours.ground, opacity });
						add(outliers.map((it) => symbolPath(look.symbol, it, pointSize)).join(''), { fill: look.colour, opacity });
					},
				);
				break;
			}
			case 'cell':
				for (const { rect, shade, opacity } of cellsOf(chart, layer, m, colours, focus, alpha)) {
					const d = rectPath(rect, corner);
					add(d, { fill: shade, opacity });
					if (patterns) add(d, { stroke: colours.axis, strokeWidth: hairline, opacity });
				}
		}
	}
	return drawn;
}

const holdsPoint = (range: MarkFocus, { x, y }: Point) => range.holds(x, y);

/** An area's shape, closed for each unbroken run of values, and its top edge. */
function areaPaths({ across, up, base, mark }: Layer, m: Mapper): { filled: string; edge: string } {
	let [filled, edge] = ['', ''];
	for (let start = 0; start < up.length; start++) {
		if (Number.isNaN(up[start]!)) continue;
		let end = start;
		while (end + 1 < up.length && !Number.isNaN(up[end + 1]!)) end++;
		const indices = Array.from({ length: end - start + 1 }, (_, i) => start + i);
		const tops = indices.map((i) => ({ x: m.px(across[i]!), y: m.py(up[i]!) }));
		const feet = indices.reverse().map((i) => ({ x: m.px(across[i]!), y: m.py(base?.[i] ?? 0) }));
		const top = runPath(tops, mark.interpolation);
		filled += `${top}${runPath(feet, backwards[mark.interpolation] ?? mark.interpolation, 'L')}Z`;
		edge += top;
		start = end;
	}
	return { filled, edge };
}

/** The way back along the foot steps where the way there did. */
const backwards: Partial<Record<Layer['mark']['interpolation'], Layer['mark']['interpolation']>> = { stepStart: 'stepEnd', stepEnd: 'stepStart' };

interface DrawnCell {
	index: number;
	rect: Rect;
	shade: string;
	opacity: number;
}

function cellsOf(chart: ResolvedChart, layer: Layer, m: Mapper, colours: ChartColours, focus: MarkFocus | undefined, alpha: number): DrawnCell[] {
	const width = cellBand(chart.x, chart.step, m.unitX) - markGap;
	const height = cellBand(chart.y, smallestStep(layer.up), m.unitY) - markGap;
	if (!chart.cells || width <= 0 || height <= 0) return [];
	return layer.values.flatMap((value, index) => {
		if (Number.isNaN(value)) return [];
		const [x, y] = [m.px(layer.across[index]!), m.py(layer.up[index]!)];
		const rect = { left: x - width / 2, right: x + width / 2, top: y - height / 2, bottom: y + height / 2 };
		const half = markGap / 2;
		const reached = !focus || (focus.reachesAcross(rect.left - half, rect.right + half) && focus.reachesUp(rect.top - half, rect.bottom + half));
		return [{ index, rect, shade: rampAt(colours.ramp, shadeOf(chart.cells!, value)), opacity: alpha * layer.opacity * (reached ? 1 : focus.faded) }];
	});
}

function smallestStep(places: readonly number[]): number {
	const sorted = [...new Set(places.filter((it) => !Number.isNaN(it)))].sort((a, b) => a - b);
	const step = Math.min(...sorted.slice(1).map((it, i) => it - sorted[i]!));
	return Number.isFinite(step) && step > 0 ? step : 1;
}

/** Each cell's value, in the ones it fits. */
function writeCells(frame: ChartFrame, chart: ResolvedChart, m: Mapper, { colours, patterns }: DrawOptions, focus: MarkFocus | undefined, alpha: number): Written[] {
	const layer = patterns && chart.layers.find(({ mark }) => mark.kind === 'cell');
	if (!layer) return [];
	return cellsOf(chart, layer, m, colours, focus, alpha).flatMap(({ index, rect, shade, opacity }) => {
		const words = frame.cellLabels[index];
		if (!words || words.width > widthOf(rect) || words.height > heightOf(rect)) return [];
		return [{ words, x: (rect.left + rect.right) / 2, y: (rect.top + rect.bottom) / 2, alignX: 0.5, alignY: 0.5, style: 'label', of: 'cell', on: shade, opacity }];
	});
}

/**
 * The labels of regions and of rules across the plot, over the marks and each where
 * it is clear of them: in the first of its region's corners with no data in it, or
 * at the first end of its rule, above or below, that has none.
 */
function writeReferences(frame: ChartFrame, chart: ResolvedChart, m: Mapper, settled: ResolvedChart, goal: Mapper, data: Obstacles | undefined, hairline: number): Written[] {
	const { plot, rtl } = frame;
	const inset = frame.gap / 2;
	const clear = ({ x, y }: Point, { width, height }: Words) => !data || !hits(data, { left: x, top: y, right: x + width, bottom: y + height });
	const written: Written[] = [];

	chart.regions.forEach((region, index) => {
		const words = frame.regionLabels[index];
		if (!words) return;
		const spots = (rect: Rect): Point[] => {
			const sides = [rect.left + inset, rect.right - inset - words.width];
			const [start, end] = rtl ? sides.reverse() : sides;
			const [top, foot] = [rect.top + inset / 2, rect.bottom - inset / 2 - words.height];
			return [{ x: start!, y: top }, { x: end!, y: top }, { x: start!, y: foot }, { x: end!, y: foot }];
		};
		const target = settled.regions[index] ?? region;
		const choice = Math.max(0, spots(regionRect(target, goal.up(target.onEnd), settled)).findIndex((it) => clear(it, words)));
		written.push({ words, ...spots(regionRect(region, m.up(region.onEnd), chart))[choice]!, alignX: 0, alignY: 0, style: 'label', of: 'region', backed: (region.style?.pattern ?? 'solid') !== 'solid' });
	});

	chart.rules.forEach((rule, index) => {
		const words = frame.ruleLabels[index];
		if (!words || rule.y === undefined) return;
		const lift = hairline * 2;
		const sides = [plot.right - words.width - inset, plot.left + inset];
		const [end, start] = rtl ? sides.reverse() : sides;
		const spots = (y: number): Point[] => [end!, start!].flatMap((x) => [{ x, y: y - words.height - lift }, { x, y: y + lift }]);
		const inPlot = ({ y }: Point) => y >= plot.top - words.height / 2 && y + words.height <= plot.bottom + words.height / 2;
		const y = m.up(rule.onEnd).py(rule.y);
		const target = settled.rules[index] ?? rule;
		const places = spots(target.y === undefined ? y : goal.up(target.onEnd).py(target.y));
		const best = places.findIndex((it) => inPlot(it) && clear(it, words));
		const choice = best >= 0 ? best : Math.max(0, places.findIndex(inPlot));
		// Held by whichever edge it is against, in case the words are not quite the width they were thought to be.
		const alignX = (choice < 2) === rtl ? 0 : 1;
		const at = spots(y)[choice]!;
		written.push({ words, x: at.x + alignX * words.width, y: at.y, alignX, alignY: 0, style: 'label', of: 'rule', backed: true });
	});
	return written;
}

function writeAxes(frame: ChartFrame, m: Mapper): Written[] {
	const { plot, width, height, rtl, gap, xAtBottom, yAtStart } = frame;
	const written: Written[] = [];
	const half = gap / 2;
	for (const words of frame.xLabels) {
		const centre = m.px(words.value);
		if (centre < plot.left - 1 || centre > plot.right + 1) continue;
		// Over its tick, or against the chart's edge where that is too near.
		const alignX = words.width >= width || centre < words.width / 2 ? 0 : centre > width - words.width / 2 ? 1 : 0.5;
		const y = xAtBottom ? plot.bottom + half : plot.top - frame.pinBand - half;
		written.push({ words, x: alignX === 0.5 ? centre : alignX * width, y, alignX, alignY: xAtBottom ? 0 : 1, style: 'label', of: 'x' });
	}
	for (const [labels, on, atStart, of] of [
		[frame.yLabels, m, yAtStart, 'y'],
		[frame.yEndLabels, m.up(true), !yAtStart, 'yEnd'],
	] as const) {
		const onLeft = atStart !== rtl;
		for (const words of labels) {
			const centre = on.py(words.value);
			if (centre < plot.top - 1 || centre > plot.bottom + 1) continue;
			const alignY = centre < words.height / 2 ? 0 : centre > height - words.height / 2 ? 1 : 0.5;
			written.push({ words, x: onLeft ? plot.left - half : plot.right + half, y: alignY === 0.5 ? centre : alignY * height, alignX: onLeft ? 1 : 0, alignY, style: 'label', of });
		}
		const title = of === 'y' ? frame.yTitle : frame.yEndTitle;
		if (title) written.push({ words: title, x: onLeft ? 0 : width, y: 0, alignX: onLeft ? 0 : 1, alignY: 0, style: 'title', of });
	}
	if (frame.xTitle) {
		const { width: room } = frame.xTitle;
		const centre = (plot.left + plot.right) / 2;
		const alignX = centre < room / 2 ? 0 : centre > width - room / 2 ? 1 : 0.5;
		written.push({ words: frame.xTitle, x: alignX === 0.5 ? centre : alignX * width, y: height, alignX, alignY: 1, style: 'title', of: 'x' });
	}
	return written;
}
