import { getContext, setContext } from 'svelte';
import { MediaQuery } from 'svelte/reactivity';
import { hasRoomBeside, hasRoomForTwoPanes, phoneSize, sameClass, WindowSizeClass } from './window-size-class.ts';

/** The size around a component. `current` changes only when the class does. */
export interface WindowSize {
	/** The class its width and its height are in now. */
	readonly current: WindowSizeClass;
	/**
	 * Whether `current` has been measured. It hasn't on the server, nor while the
	 * browser takes over the server's page, and it says a phone then. Whatever
	 * would jump when the truth arrives draws both ways and lets CSS choose.
	 */
	readonly known: boolean;
	/** Whether it is a region's, so that a media query about the window would be wrong. */
	readonly isRegion: boolean;
}

class MeasuredSize implements WindowSize {
	current = $state.raw(phoneSize);
	known = $state(false);
	readonly isRegion: boolean;

	constructor(isRegion: boolean) {
		this.isRegion = isRegion;
	}

	measure(width: number, height: number): void {
		const now = WindowSizeClass.of(width, height);
		if (!this.known || !sameClass(now, this.current)) this.current = now;
		this.known = true;
	}
}

const key = Symbol('kontour-window-size');
const theWindow = new MeasuredSize(false);
let watching = false;

/**
 * Begins to follow the window, once for the page. Not before something that asks
 * is running: the browser's first drawing has to be the server's over again.
 */
function watchWindow(): void {
	if (watching) return;
	watching = true;
	const measure = () => theWindow.measure(window.innerWidth, window.innerHeight);
	measure();
	window.addEventListener('resize', measure, { passive: true });
}

/**
 * The size class of the window, or of the `WindowSizeClassProvider` a component
 * is in. Call it as the component is set up, and read `current` where it is used:
 *
 * ```ts
 * const size = useWindowSizeClass();
 * const columns = $derived(size.current.width === 'compact' ? 1 : 2);
 * ```
 *
 * **On the server it is always a phone.** Where CSS can decide instead, let it: a
 * media or container query is right in the first paint.
 */
export function useWindowSizeClass(): WindowSize {
	const region = getContext<WindowSize | undefined>(key);
	if (region) return region;
	$effect.pre(watchWindow);
	return theWindow;
}

/** Makes a region's size what is asked for inside it. Its element is measured with `measure`. */
export function provideRegionSize(): MeasuredSize {
	const region = new MeasuredSize(true);
	setContext(key, region);
	return region;
}

const precise = new MediaQuery('(hover: hover) and (pointer: fine)', false);

/** What a layout needs to choose its shape. */
export interface WindowAdaptiveInfo {
	/** How large it is, in the classes that a layout is chosen by. */
	readonly size: WindowSizeClass;
	/** Room beside the content for a rail. */
	readonly hasRoomBeside: boolean;
	/** Room for two panes of content at once. */
	readonly hasRoomForTwoPanes: boolean;
	/** Whether what points is precise and can hover, for a resize handle or a dense row. */
	readonly isPrecise: boolean;
}

/** The same, with whether there is a mouse: a wide touchscreen in someone's hands isn't a desktop. */
export function useWindowAdaptiveInfo(): WindowAdaptiveInfo {
	const size = useWindowSizeClass();
	return {
		get size() {
			return size.current;
		},
		get hasRoomBeside() {
			return hasRoomBeside(size.current.width);
		},
		get hasRoomForTwoPanes() {
			return hasRoomForTwoPanes(size.current.width);
		},
		get isPrecise() {
			return size.known && precise.current;
		},
	};
}
