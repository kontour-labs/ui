import { clamp } from '../interaction/clamp.ts';

/** The least either pane may be dragged to, in pixels. */
export const minPaneWidth = 280;

/** How far an arrow moves the seam, and Page Up. A slider's hundredth is a press nobody would see. */
const [step, page] = [0.02, 0.1];

/** Where the seam may go, as the first pane's share: as near either end as leaves the pane there its least. */
export function paneRange(total: number): [number, number] {
	if (total <= 0) return [0, 1];
	// Half at the most: where neither can have its least, neither is preferred.
	const least = Math.min(minPaneWidth / total, 0.5);
	return [least, 1 - least];
}

/**
 * Where a key puts the seam, or nothing for a key it has no use for. Left and
 * Right move it the way they point, so in right to left Left widens the first pane.
 * Up and Down are left to the panes.
 */
export function seamKeyTarget(key: string, share: number, [low, high]: [number, number], rtl: boolean): number | undefined {
	const forward = rtl ? -step : step;
	const to = { ArrowRight: share + forward, ArrowLeft: share - forward, PageUp: share + page, PageDown: share - page, Home: low, End: high }[key];
	return to === undefined ? undefined : clamp(to, low, high);
}
