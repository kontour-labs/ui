import type { IconSource } from '@kontour-labs/ui';
import type { Region } from './model.ts';
import { px, type Point, type Rect } from './paths.ts';
import { spanOf, upAxis, type ResolvedAxis, type ResolvedChart } from './resolve.ts';

export interface Size {
	width: number;
	height: number;
}

/** How large some words are, on one line. */
export type Measure = (text: string, style: 'label' | 'title') => Size;

/** Some words, and the room they take, which may be less than they would like. */
export interface Words extends Size {
	text: string;
	/** Whether that is less, and they end in an ellipsis. */
	cut?: boolean;
}

/** A tick's label, and the value it labels. */
export interface AxisLabel extends Words {
	value: number;
}

/**
 * The label of a rule up the plot, in a pin above it. Row 0 is against the plot,
 * and a pin that would touch another in its row goes up one.
 */
export interface RulePin {
	/** Nothing for one with an icon, which is a square as tall as a line of words. */
	words?: Words;
	icon?: IconSource;
	width: number;
	row: number;
}

/** How far in from each edge of the chart its plot is. */
export interface Insets {
	left: number;
	top: number;
	right: number;
	bottom: number;
}

/** Where the plot goes once its labels are measured, and which labels there is room for. */
export interface ChartFrame extends Size {
	plot: Rect;
	rtl: boolean;
	gap: number;
	xAtBottom: boolean;
	yAtStart: boolean;
	xLabels: AxisLabel[];
	yLabels: AxisLabel[];
	/** Down the edge across from the start axis's. */
	yEndLabels: AxisLabel[];
	xTitle?: Words;
	yTitle?: Words;
	yEndTitle?: Words;
	/** One for each rule, region or cell, and nothing for one that has none or has no room. */
	ruleLabels: (Words | undefined)[];
	rulePins: (RulePin | undefined)[];
	regionLabels: (Words | undefined)[];
	cellLabels: (Words | undefined)[];
	pinHeight: number;
	/** The rows of pins above the plot. */
	pinBand: number;
}

export const insetsOf = ({ plot, width, height }: ChartFrame): Insets => ({ left: plot.left, top: plot.top, right: width - plot.right, bottom: height - plot.bottom });

/** With its plot somewhere else. Every label is placed from the plot, so they come with it. */
export function withInsets(frame: ChartFrame, { left, top, right, bottom }: Insets): ChartFrame {
	const plot = { left, top, right: Math.max(left + 1, frame.width - right), bottom: Math.max(top + 1, frame.height - bottom) };
	return { ...frame, plot };
}

/**
 * The plot's edges part of the way through a move, so that it narrows as a wider
 * label arrives and doesn't jump. Held to the ends of the move, as the data is: a
 * spring goes past where it is sent.
 */
export function blendInsets(from: Insets | undefined, to: Insets, fraction: number): Insets {
	if (!from || fraction >= 1) return to;
	const by = Math.max(0, fraction);
	const mix = (side: keyof Insets) => from[side] + (to[side] - from[side]) * by;
	return { left: mix('left'), top: mix('top'), right: mix('right'), bottom: mix('bottom') };
}

/** The chart's units as places on the plot, and back. */
export class Mapper {
	readonly frame: Pick<ChartFrame, 'plot' | 'rtl'>;
	readonly x: ResolvedAxis;
	readonly y: ResolvedAxis;
	readonly #end: Mapper | undefined;

	constructor(frame: Pick<ChartFrame, 'plot' | 'rtl'>, x: ResolvedAxis, y: ResolvedAxis, yEnd?: ResolvedAxis) {
		this.frame = frame;
		this.x = x;
		this.y = y;
		this.#end = yEnd && new Mapper(frame, x, yEnd);
	}

	/** Up the end axis, for what is on it. */
	up(onEnd: boolean | undefined): Mapper {
		return (onEnd && this.#end) || this;
	}

	/** Pixels to one of the axis's units. */
	get unitX(): number {
		return (this.frame.plot.right - this.frame.plot.left) / spanOf(this.x);
	}
	get unitY(): number {
		return (this.frame.plot.bottom - this.frame.plot.top) / spanOf(this.y);
	}

	px(value: number): number {
		const { plot, rtl } = this.frame;
		const along = (value - this.x.low) * this.unitX;
		return rtl ? plot.right - along : plot.left + along;
	}

	/** Categories go down, in the order they are read, and anything else goes up. */
	py(value: number): number {
		const { plot } = this.frame;
		const along = (value - this.y.low) * this.unitY;
		return this.y.kind === 'category' ? plot.top + along : plot.bottom - along;
	}

	xAt({ x }: Point): number {
		const { plot, rtl } = this.frame;
		return this.x.low + (rtl ? plot.right - x : x - plot.left) / this.unitX;
	}

	yAt({ y }: Point): number {
		const { plot } = this.frame;
		return this.y.low + (this.y.kind === 'category' ? y - plot.top : plot.bottom - y) / this.unitY;
	}
}

export interface FrameOptions extends Size {
	measure: Measure;
	/** Between a label and the plot, and between two labels. */
	gap: number;
	rtl: boolean;
	/** Whether a heat map's values are written in its cells. */
	writeCells?: boolean;
}

/**
 * Measures the labels and places the plot. From the chart it will settle on, and
 * not each frame on the way there, or the plot would breathe in and out as an
 * animation went through labels of different widths.
 */
export function layOutFrame(chart: ResolvedChart, { width, height, measure, gap, rtl, writeCells = false }: FrameOptions): ChartFrame {
	const { x, y, yEnd } = chart;
	const xAtBottom = x.position !== 'start';
	const yAtStart = y.position !== 'end';
	const words = (text: string, style: 'label' | 'title', room = Infinity): Words => {
		const size = measure(text, style);
		const cut = size.width > Math.max(1, room);
		return { text, width: cut ? Math.max(1, room) : size.width, height: size.height, cut };
	};
	const labelsOf = (axis: ResolvedAxis | undefined, room: number): AxisLabel[] =>
		axis?.showLabels ? axis.ticks.map((value, index) => ({ value, ...words(axis.tickLabels[index]!, 'label', room) })) : [];
	const widest = (labels: readonly Size[]) => (labels.length ? Math.max(...labels.map((it) => it.width)) + gap : 0);
	const tallest = (labels: readonly Size[]) => Math.max(0, ...labels.map((it) => it.height));

	// As wide as its widest label, up to two fifths of the chart, for the long names
	// of lying bars. With an axis down each edge, three tenths each.
	const upRoom = width * (yEnd ? 0.3 : 0.4);
	const yMeasured = labelsOf(y, upRoom);
	const yEndMeasured = labelsOf(yEnd, upRoom);
	const gutter = widest(yMeasured);
	const endPad = yEndMeasured.length ? widest(yEndMeasured) : gap;
	// Two titles over the plot share its width.
	const titleRoom = yEnd?.title ? width / 2 - gap : width;
	const yTitle = y.title ? words(y.title, 'title', titleRoom) : undefined;
	const yEndTitle = yEnd?.title ? words(yEnd.title, 'title', titleRoom) : undefined;
	const xTitle = x.title ? words(x.title, 'title', width) : undefined;

	const leading = yAtStart ? gutter : endPad;
	const trailing = yAtStart ? endPad : gutter;
	const [left, right] = rtl ? [trailing, Math.max(trailing + 1, width - leading)] : [leading, Math.max(leading + 1, width - trailing)];
	const plotWidth = right - left;

	// A category's label has its own band and no more.
	const band = x.kind === 'category' ? plotWidth / spanOf(x) : Infinity;
	const xMeasured = labelsOf(x, band);
	const xGutter = xMeasured.length ? tallest(xMeasured) + gap : 0;
	const xTitleBand = xTitle ? xTitle.height + gap / 2 : 0;
	// A full gap clear of the top tick's label, which stands half above the plot.
	const titleTop = Math.max(0, ...[yTitle, yEndTitle].map((title) => (title ? title.height + gap : 0)));
	const labelHeight = tallest([...yMeasured, ...yEndMeasured]);

	// The pins are laid out across before the plot's top is known, which only the way up needs.
	const pinPad = gap / 2;
	const across = new Mapper({ plot: { left, top: 0, right, bottom: 1 }, rtl }, x, y);
	const pinned = chart.rules.map(({ x: at, y: level, label, icon }): Omit<RulePin, 'row'> | undefined => {
		if (at === undefined || level !== undefined) return undefined;
		if (icon) return { icon, width: measure('0', 'label').height };
		const said = label?.trim() ? words(label, 'label', plotWidth / 3) : undefined;
		return said && { words: said, width: said.width };
	});
	const pinHeight = Math.max(0, ...pinned.map((pin) => (pin ? (pin.words?.height ?? pin.width) + pinPad : 0)));
	const rows = stackPins(
		pinned.map((pin, index) => {
			if (!pin) return undefined;
			const whole = pin.width + pinPad * 2;
			const start = pinStart(across.px(chart.rules[index]!.x!), whole, left, width);
			return [start, start + whole];
		}),
		pinPad,
	);
	const rowCount = Math.max(-1, ...rows) + 1;
	const pinBand = rowCount ? rowCount * (pinHeight + pinPad) + pinPad : 0;

	const top = titleTop + (xAtBottom ? Math.max(labelHeight / 2, pinBand) : labelHeight / 2 + xGutter + xTitleBand + pinBand);
	const bottom = height - (xAtBottom ? xGutter + xTitleBand : labelHeight / 2);
	const plot = { left, top, right, bottom: Math.max(top + 1, bottom) };
	const mapper = new Mapper({ plot, rtl }, x, y, yEnd);

	const thin = (labels: AxisLabel[], axis: ResolvedAxis | undefined, room: number, apart: number, extent: (label: AxisLabel) => [number, number]) =>
		thinned(labels, apart, extent, axis?.labelAfter && ((label, before) => ({ value: label.value, ...words(axis.labelAfter!(label.value, before?.value), 'label', room) })));
	const upright = (on: Mapper) => (label: AxisLabel): [number, number] => [on.py(label.value) - label.height / 2, on.py(label.value) + label.height / 2];

	const cells = writeCells && chart.cells ? chart.layers.find((layer) => layer.mark.kind === 'cell') : undefined;
	return {
		width,
		height,
		plot,
		rtl,
		gap,
		xAtBottom,
		yAtStart,
		xLabels: thin(xMeasured, x, band, gap, (label) => [mapper.px(label.value) - label.width / 2, mapper.px(label.value) + label.width / 2]),
		yLabels: thin(yMeasured, y, upRoom, gap / 2, upright(mapper)),
		yEndLabels: thin(yEndMeasured, yEnd, upRoom, gap / 2, upright(mapper.up(true))),
		xTitle,
		yTitle,
		yEndTitle,
		ruleLabels: chart.rules.map((rule) => (rule.y !== undefined && rule.label?.trim() ? words(rule.label, 'label', plotWidth / 2) : undefined)),
		rulePins: pinned.map((pin, index) => pin && { ...pin, row: rows[index]! }),
		regionLabels: chart.regions.map((region) => {
			const rect = regionRect(region, mapper.up(region.onEnd), chart);
			const room = rect.right - rect.left - pinPad * 2;
			return region.label?.trim() && Math.floor(room) >= Math.ceil(labelHeight) ? words(region.label, 'label', room) : undefined;
		}),
		cellLabels: cells ? cells.values.map((value) => (Number.isNaN(value) ? undefined : words(chart.cells!.write(value), 'label'))) : [],
		pinHeight,
		pinBand,
	};
}

/**
 * The row each pin goes in, given where each starts and ends, and -1 for a rule
 * with none. From the start of the plot, each goes in the lowest row where it is
 * clear of the last one.
 */
export function stackPins(spans: readonly (readonly [start: number, end: number] | undefined)[], pad: number): number[] {
	const rows = spans.map(() => -1);
	const ends: number[] = [];
	const inOrder = spans.flatMap((span, index) => (span ? [{ start: span[0], end: span[1], index }] : [])).sort((a, b) => a.start - b.start);
	for (const { start, end, index } of inOrder) {
		const clear = ends.findIndex((last) => start >= last + pad);
		const row = clear < 0 ? ends.length : clear;
		ends[row] = end;
		rows[index] = row;
	}
	return rows;
}

/** Where a pin begins, to be over its rule and still on the chart. */
export const pinStart = (centre: number, pinWidth: number, plotLeft: number, width: number): number =>
	Math.min(Math.max(0, width - pinWidth), Math.max(Math.min(plotLeft, width - pinWidth), centre - pinWidth / 2));

/** Where a region is on the plot: out to the plot's edges where it has no end, and the whole of a category's band. */
export function regionRect(region: Region, m: Mapper, chart: ResolvedChart): Rect {
	const { plot, rtl } = m.frame;
	const side = (from: number, to: number, low: number, high: number) => [from, to].map((it) => Math.min(high, Math.max(low, it))).sort((a, b) => a - b) as [number, number];
	const halfX = chart.x.kind === 'category' ? 0.5 : 0;
	const [start, end] = rtl ? [plot.right, plot.left] : [plot.left, plot.right];
	const [left, right] = side(region.xStart === undefined ? start : m.px(region.xStart - halfX), region.xEnd === undefined ? end : m.px(region.xEnd + halfX), plot.left, plot.right);
	const down = upAxis(chart, region.onEnd).kind === 'category';
	const halfY = down ? 0.5 : 0;
	const [foot, head] = down ? [plot.top, plot.bottom] : [plot.bottom, plot.top];
	const [top, bottom] = side(region.yStart === undefined ? foot : m.py(region.yStart - halfY), region.yEnd === undefined ? head : m.py(region.yEnd + halfY), plot.top, plot.bottom);
	return { left, top, right, bottom };
}

/**
 * The labels there is room for: all of them, or every second, or every third, so
 * that what is left is evenly spaced. At 200% text a chart has fewer labels, and
 * never ones on their side. Each that is kept is written again against the one kept
 * before it, or the one that said the year might be the one left out.
 */
export function thinned(
	labels: AxisLabel[],
	gap: number,
	extent: (label: AxisLabel) => readonly [number, number],
	relabelled?: (label: AxisLabel, before: AxisLabel | undefined) => AxisLabel,
): AxisLabel[] {
	for (let every = 1; every <= labels.length; every++) {
		const chosen = labels.filter((_, index) => index % every === 0);
		const kept = every === 1 || !relabelled ? chosen : chosen.map((label, index) => relabelled(label, chosen[index - 1]));
		const spans = kept.map(extent).sort((a, b) => a[0] - b[0]);
		if (spans.every((span, index) => index === 0 || span[0] - spans[index - 1]![1] >= gap)) return kept;
	}
	return labels.slice(0, 1);
}

/**
 * A place in the frame as CSS. The gutters are in pixels and the plot is what is
 * left, so that a chart drawn before its size is known, by a server, is right at
 * any size: each tick is at its own place and each label beside it.
 */
export function placed(at: number, start: number, end: number, whole: number): string {
	if (at <= start) return `${px(at)}px`;
	if (at >= end) return `calc(100% - ${px(whole - at)}px)`;
	const along = (at - start) / (end - start);
	return `calc(${px(start * (1 - along) - (whole - end) * along)}px + ${percent(along)})`;
}

const percent = (part: number) => `${+(part * 100).toFixed(4)}%`;

export const placedX = ({ plot, width }: ChartFrame, x: number): string => placed(x, plot.left, plot.right, width);
export const placedY = ({ plot, height }: ChartFrame, y: number): string => placed(y, plot.top, plot.bottom, height);
/** A length along the plot, as a share of it. */
export const share = (length: number, start: number, end: number, whole: number): string => {
	const part = length / (end - start);
	return `calc(${percent(part)} - ${px((start + whole - end) * part)}px)`;
};
