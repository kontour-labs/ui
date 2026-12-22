import { untrack } from 'svelte';
import { labelSize, type LabelSize } from './gauge.ts';

/**
 * How big each of a scale's tick labels is: a guess until the page is running,
 * and after that as they are, in whatever face and at whatever size the reader
 * has. Give each one `attach(index)`. Call it while the component is being set up.
 */
export function labelSizes(labels: () => readonly string[]): { readonly sizes: LabelSize[]; attach: (index: number) => (element: Element) => () => void } {
	let real = $state.raw<Record<number, LabelSize>>({});
	const all = new Map<Element, number>();
	let watching: ResizeObserver | undefined;

	/** Less than a pixel is only how two ways of measuring round. */
	const put = (index: number, { width, height }: LabelSize) => {
		const was = real[index];
		if (!width || (was && Math.abs(was.width - width) < 1 && Math.abs(was.height - height) < 1)) return;
		real = { ...real, [index]: { width, height } };
	};

	return {
		get sizes() {
			return labels().map((words, index) => real[index] ?? labelSize(words));
		},
		attach: (index) => (element) => {
			// A frame later, because the room for a label can be what the page measures next.
			watching ??= new ResizeObserver((entries) =>
				requestAnimationFrame(() => {
					for (const { target, contentRect } of entries) if (all.has(target)) put(all.get(target)!, contentRect);
				}),
			);
			all.set(element, index);
			watching.observe(element);
			// Once at the start, so that nothing moves after the first picture.
			untrack(() => put(index, element instanceof SVGGraphicsElement ? element.getBBox() : { width: (element as HTMLElement).offsetWidth, height: (element as HTMLElement).offsetHeight }));
			return () => {
				watching?.unobserve(element);
				all.delete(element);
			};
		},
	};
}
