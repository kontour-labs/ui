import type { ChartModel } from './model.ts';
import { seriesKey, type ChartSeries } from './series.ts';

/**
 * Which of a chart's series are shown. Given to a `Chart` or a `SectorChart`, it
 * makes each entry in the legend a checkbox that hides its series.
 *
 * ```ts
 * const shown = new ChartSeriesVisibilityState();
 * ```
 *
 * ```svelte
 * <Chart seriesVisibility={shown} … />
 * ```
 *
 * A hidden series leaves as it would if the data changed: the axes close in on
 * what is left, a stack closes up, and a pie's other sectors grow into its share.
 * It keeps its colour, and its place in the legend.
 */
export class ChartSeriesVisibilityState {
	#hidden = $state.raw<readonly ChartSeries[]>([]);

	constructor({ initialHidden = [] }: { /** The series that are hidden to begin with. None where it is left out. */ initialHidden?: Iterable<ChartSeries> } = {}) {
		this.#hidden = [...initialHidden];
	}

	/** The series that are hidden. All the others are shown. */
	get hidden(): readonly ChartSeries[] {
		return this.#hidden;
	}

	/**
	 * @param series The series, told from the others by its key, or by its name where it has none.
	 */
	isShown(series: ChartSeries): boolean {
		return !this.#hidden.some((it) => seriesKey(it) === seriesKey(series));
	}

	/**
	 * @param series The series, told from the others by its key, or by its name where it has none.
	 */
	hide(series: ChartSeries): void {
		if (this.isShown(series)) this.#hidden = [...this.#hidden, series];
	}

	/**
	 * @param series The series, told from the others by its key, or by its name where it has none.
	 */
	show(series: ChartSeries): void {
		this.#hidden = this.#hidden.filter((it) => seriesKey(it) !== seriesKey(series));
	}

	/**
	 * Hides a series if it is shown, and shows it if not.
	 *
	 * @param series The series, told from the others by its key, or by its name where it has none.
	 */
	toggle(series: ChartSeries): void {
		if (this.isShown(series)) this.hide(series);
		else this.show(series);
	}

	showAll(): void {
		this.#hidden = [];
	}
}

/** A chart without what its legend has hidden. Every series keeps its slot, and so its colour. */
export function withoutHidden(model: ChartModel, visibility: ChartSeriesVisibilityState | undefined): ChartModel {
	if (!visibility?.hidden.length) return model;
	return { ...model, marks: model.marks.map((mark) => ({ ...mark, runs: mark.runs.filter((run) => visibility.isShown(run.series)) })) };
}
