import './carried.css';

/** How much larger a thing is while it is held. */
const grownBy = 0.03;

export interface CarriedLook {
	x: number;
	y: number;
	/** 0 lying in the page, to 1 held over it. */
	lift: number;
	/** Whether it grows as it is lifted. */
	grows: boolean;
	/** 1, down to 0.6 for one that is going into something. */
	shrink: number;
}

/**
 * Something held over everything on the screen, for as long as it is carried.
 *
 * It is put in the browser's top layer, which the library's overlays are not, and
 * stays where it is in the page. An overlay has to keep its order among the
 * others. This is over all of them, whatever is open, and moving it to the
 * overlay host's own stack would lose its focus, the type it inherits and any
 * rule of the app's such as `.lane .card`.
 *
 * The element is always a wrapper of the library's own, and never the app's,
 * which may be a popover already.
 */
export class Carried {
	readonly element: HTMLElement;
	readonly #undo: (() => void)[] = [];

	constructor(element: HTMLElement, { width, height }: { width: number; height: number }, grab: { x: number; y: number }, shape: string) {
		this.element = element;
		// What isn't on the screen isn't drawn, and neither is anything in it, even
		// up here. A list that scrolls would lose what was picked up in it.
		for (let each = element.parentElement; each; each = each.parentElement) {
			if (getComputedStyle(each).getPropertyValue('content-visibility') === 'auto') this.#set(each, 'content-visibility', 'visible');
		}
		element.classList.add('k-carried');
		// In pixels, since a share of anything would now be of the window.
		this.#set(element, 'width', `${width}px`);
		this.#set(element, 'height', `${height}px`);
		this.#set(element, 'transform-origin', `${grab.x}px ${grab.y}px`);
		this.#set(element, '--_carried-shape', shape);
		for (const name of ['translate', 'scale', 'opacity', '--_lift']) this.#set(element, name, '');
		if (typeof element.showPopover === 'function') {
			element.setAttribute('popover', 'manual');
			element.showPopover();
		}
	}

	draw({ x, y, lift, grows, shrink }: CarriedLook): void {
		const { style } = this.element;
		const up = Math.min(1, Math.max(0, lift));
		const scale = (grows ? 1 + grownBy * up : 1) * shrink;
		style.translate = `${x}px ${y}px`;
		style.scale = scale === 1 ? 'none' : String(scale);
		style.opacity = shrink < 1 ? String(Math.max(0, (shrink - 0.6) / 0.4)) : '';
		style.setProperty('--_lift', String(up));
	}

	/** Puts it back in the page. */
	release(): void {
		this.element.classList.remove('k-carried');
		this.element.removeAttribute('popover');
		for (const undo of this.#undo.splice(0)) undo();
	}

	#set(element: HTMLElement, name: string, value: string): void {
		const [was, priority] = [element.style.getPropertyValue(name), element.style.getPropertyPriority(name)];
		if (value) element.style.setProperty(name, value);
		this.#undo.push(() => (was ? element.style.setProperty(name, was, priority) : element.style.removeProperty(name)));
	}
}

const voids = 'img, input, textarea, select, video, canvas, iframe, svg, hr';

/**
 * A picture of an element, for carrying about while the element itself stays
 * where it is, faint. It goes inside the element, so that it is in the same theme
 * and has the same type, with what a copy leaves out put back: what has been
 * typed, chosen, drawn and scrolled to.
 */
export function pictureOf(element: HTMLElement): HTMLElement {
	const wrapper = document.createElement('div');
	const copy = element.cloneNode(true) as HTMLElement;
	const [from, to] = [[element, ...element.querySelectorAll<HTMLElement>('*')], [copy, ...copy.querySelectorAll<HTMLElement>('*')]];
	from.forEach((own, index) => {
		const same = to[index]!;
		// Two of one id, or of one radio's name, would be taken for each other.
		for (const name of ['id', 'name', 'popover', 'autofocus']) same.removeAttribute(name);
		if (own instanceof HTMLInputElement && same instanceof HTMLInputElement) {
			if (own.type !== 'file') same.value = own.value;
			same.checked = own.checked;
			same.indeterminate = own.indeterminate;
		} else if ((own instanceof HTMLTextAreaElement && same instanceof HTMLTextAreaElement) || (own instanceof HTMLSelectElement && same instanceof HTMLSelectElement)) {
			same.value = own.value;
		} else if (own instanceof HTMLCanvasElement && same instanceof HTMLCanvasElement && own.width && own.height) {
			same.getContext('2d')?.drawImage(own, 0, 0);
		}
	});
	const { width, height } = element.getBoundingClientRect();
	Object.assign(copy.style, { boxSizing: 'border-box', width: `${width}px`, height: `${height}px`, margin: '0', position: 'relative', inset: 'auto', translate: 'none' });
	wrapper.inert = true;
	wrapper.setAttribute('aria-hidden', 'true');
	wrapper.append(copy);
	if (element.matches(voids)) element.after(wrapper);
	else element.append(wrapper);
	from.forEach((own, index) => {
		if (own.scrollTop || own.scrollLeft) to[index]!.scrollTo({ top: own.scrollTop, left: own.scrollLeft, behavior: 'instant' });
	});
	return wrapper;
}
