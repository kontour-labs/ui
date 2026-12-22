/**
 * How much of a full scrim each dimmed overlay draws, from how far in each is,
 * bottom to top, and the scrim colour's own `alpha`.
 *
 * Each has to dim what is under it, a dialog over a sheet the sheet as well as
 * the page, and two at full strength would come to near-black. So each draws the
 * share that brings what is under it to what one scrim does. A sheet under a
 * dialog that is arriving keeps the page as dark as it was on every frame.
 */
export function scrimShares(fractions: readonly number[], alpha: number): number[] {
	const shares = fractions.map(() => 0);
	if (alpha <= 0) return shares;
	let above = 0;
	for (let index = fractions.length - 1; index >= 0; index--) {
		const dark = Math.max(alpha * clamp(fractions[index]!), above);
		// Two layers of a colour come to 1 - (1 - share)(1 - above), solved for the share.
		shares[index] = above >= 1 ? 0 : clamp((dark - above) / (1 - above) / alpha);
		above = dark;
	}
	return shares;
}

/**
 * How much each overlay that blurs what is behind it blurs by, so that what is
 * under several is as soft as the softest makes it. Blurs add up as squares.
 */
export function blurShares(fractions: readonly number[]): number[] {
	const shares = fractions.map(() => 0);
	let above = 0;
	for (let index = fractions.length - 1; index >= 0; index--) {
		const soft = Math.max(clamp(fractions[index]!), above);
		shares[index] = Math.sqrt(soft * soft - above * above);
		above = soft;
	}
	return shares;
}

/** The standard deviation CSS wants for a blur of `radius` in Compose, whose radius is not one. */
export const blurDeviation = (radius: number, fraction: number): number => (fraction <= 0 ? 0 : radius * fraction * 0.57735 + 0.5 * Math.min(1, fraction * 4));

/** How far a page that recedes shrinks, to be `inset` pixels in from every edge of the window. */
export function backdropFit(width: number, height: number, inset: number): { x: number; y: number } {
	if (width <= 0 || height <= 0) return { x: 1, y: 1 };
	return { x: clamp(1 - (2 * inset) / width), y: clamp(1 - (2 * inset) / height) };
}

/**
 * How far ahead of its scrim a panel fades in. On a pale page a pale panel is
 * told from it only by the dimming, so what is seen of it is the product of the
 * two, and with both straight the scrim looks as if it came first.
 */
const panelFade = 0.6;

/** How a panel looks part of the way in: grown from `fromScale`, except where movement is reduced. */
export function overlayAppearance(progress: number, fromScale: number, reduceMotion: boolean): { scale: number; opacity: number } {
	const arrived = clamp(progress);
	const from = reduceMotion ? 1 : fromScale;
	return { scale: from + (1 - from) * arrived, opacity: arrived ** panelFade };
}

const clamp = (value: number) => Math.min(1, Math.max(0, value));
