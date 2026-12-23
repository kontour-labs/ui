import type { Attachment } from 'svelte/attachments';
import type { Measure, Size } from './frame.ts';

/** What the words of one size take. */
interface Face {
	font: string;
	/** Between letters, in pixels. */
	spacing: number;
	height: number;
}

/** The theme's lengths that a chart draws with, in pixels. */
export interface Lengths {
	/** A line's width: the theme's strong border. */
	line: number;
	/** A gridline's: its dividers. */
	hairline: number;
	/** Its smallest corner. */
	corner: number;
	/** Between a label and the plot. */
	gap: number;
	/** How far a chosen sector stands out. */
	pull: number;
}

/** What a chart is drawn at until its size is known, and by a server: about a phone's or a card's. */
export const assumedSize: Size = { width: 480, height: 200 };
const assumedLengths: Lengths = { line: 2, hairline: 1, corner: 10, gap: 8, pull: 4 };
const assumedFaces = { label: { size: 12, height: 14.4 }, title: { size: 14, height: 16.8 } };

/** How wide a letter is, near enough, beside how tall its type is: figures are narrower than capitals, and a space than either. */
const letter = (character: string) => (/[\s.,:'’ilI|]/.test(character) ? 0.28 : /[\u1100-\uffff]/.test(character) ? 1 : 0.58);

let canvas: CanvasRenderingContext2D | null | undefined;

/**
 * How large a chart is and what its words and lines measure, once it is on a page,
 * and a fair guess until then.
 *
 * What it measures by is a hidden element of the chart's own: it has a word in each
 * of the two sizes, and the theme's lengths as its padding and margins, so that a
 * change to any of them is heard as a change of its size.
 */
export class ChartMetrics {
	#size = $state.raw<Size>();
	#faces = $state.raw<{ label: Face; title: Face }>();
	#lengths = $state.raw<Lengths>(assumedLengths);
	#rtl = $state(false);

	/** Whether it is known. */
	get measured(): boolean {
		return this.#size !== undefined;
	}
	get size(): Size {
		return this.#size ?? assumedSize;
	}
	get lengths(): Lengths {
		return this.#lengths;
	}
	/** Which way the page is read. Left to right until it is known: a server doesn't say. */
	get rtl(): boolean {
		return this.#rtl;
	}
	/** A new function whenever what it would answer has changed. */
	get measure(): Measure {
		const faces = this.#faces;
		if (!faces) {
			return (text, style) => {
				const { size, height } = assumedFaces[style];
				return { width: [...text].reduce((sum, it) => sum + letter(it), 0) * size, height };
			};
		}
		return (text, style) => {
			const { font, spacing, height } = faces[style];
			canvas ??= document.createElement('canvas').getContext('2d');
			if (!canvas) return { width: text.length * height * 0.5, height };
			if (canvas.font !== font) canvas.font = font;
			return { width: canvas.measureText(text).width + spacing * text.length, height };
		};
	}

	/** For the element the chart is drawn in. */
	readonly plot: Attachment<HTMLElement> = (element) => {
		const watching = new ResizeObserver(() => {
			const { clientWidth: width, clientHeight: height } = element;
			// Nothing while it is in something that isn't shown: it keeps the size it had.
			if (width > 0 && height > 0 && (this.#size?.width !== width || this.#size.height !== height)) this.#size = { width, height };
		});
		watching.observe(element);
		return () => watching.disconnect();
	};

	/** For the element that is measured by, whose first two children are a word in each size. */
	readonly ruler: Attachment<HTMLElement> = (element) => {
		const read = () => {
			const style = getComputedStyle(element);
			const lengths = {
				line: parseFloat(style.paddingLeft),
				hairline: parseFloat(style.paddingRight),
				corner: parseFloat(style.paddingTop),
				gap: parseFloat(style.paddingBottom),
				pull: parseFloat(style.marginLeft),
			};
			if (Object.values(lengths).every(Number.isFinite) && !same(lengths, this.#lengths)) this.#lengths = lengths;
			this.#rtl = style.direction === 'rtl';
			const [label, title] = [...element.children].map(faceOf) as [Face, Face];
			this.#faces = { label, title };
		};
		const watching = new ResizeObserver(read);
		watching.observe(element, { box: 'border-box' });
		for (const child of element.children) watching.observe(child);
		// A face that has loaded can be as wide as the one before for these words, and not for others.
		document.fonts?.addEventListener('loadingdone', read);
		read();
		return () => {
			watching.disconnect();
			document.fonts?.removeEventListener('loadingdone', read);
		};
	};
}

const same = (a: Lengths, b: Lengths) => (Object.keys(a) as (keyof Lengths)[]).every((name) => a[name] === b[name]);

function faceOf(element: Element): Face {
	const { fontStyle, fontWeight, fontSize, fontFamily, lineHeight, letterSpacing } = getComputedStyle(element);
	return { font: `${fontStyle} ${fontWeight} ${fontSize} ${fontFamily}`, spacing: parseFloat(letterSpacing) || 0, height: parseFloat(lineHeight) || parseFloat(fontSize) * 1.2 };
}
