import { cornerValue, isCapsule, lengthValue, radiusValue, type Length, type Shape } from './css.ts';
import { shapeAliases, type ShapeName } from './generated/tokens.ts';

export interface ConcentricOptions {
	/** How far in it sits from the container's own padding, for something that isn't against the edge of the content. */
	extra?: Length;
	/** The shape where no container is round it. */
	orElse?: Shape;
}

const corners = ['top-start', 'top-end', 'bottom-end', 'bottom-start'];

/** In the order of `border-radius`, which goes round from the top left. */
const kept: Record<string, readonly number[]> = { top: [1, 1, 0, 0], leading: [1, 0, 0, 1] };

/**
 * The corner that runs parallel to the container's: its radius, less the
 * padding between the two. Two corners with the same radius, one inside the
 * other, are not parallel, and the gap between them pinches.
 *
 * A shape, for a component's `shape` or an element's `border-radius`:
 *
 * ```svelte
 * <ProvideConcentric shape="large" padding={12}>
 * 	<Surface shape={concentric()}>…</Surface>
 * 	<img src={map} alt="" style:border-radius={concentric({ orElse: 0 })} />
 * </ProvideConcentric>
 * ```
 *
 * It never goes below a square corner. The container is whichever is nearest,
 * and CSS finds it, so this is right before any JavaScript has run.
 */
export function concentric({ extra = 0, orElse = 'control' }: ConcentricOptions = {}): string {
	const less = lengthValue(extra)!;
	// Given back what is about to be taken off it: outside a container there is nothing to be further in from.
	const alone = `calc(${zero(radiusValue(orElse)!)} + ${less})`;
	return corners.map((corner) => `max(0px, var(--k-concentric-${corner}, ${alone}) - ${less})`).join(' ');
}

/** What a container says about its own corners, for `concentric()` inside it: a style for whatever holds the content. */
export function concentricContainer(shape: Shape, padding: Length): Record<string, string | undefined> {
	const alias = shapeAliases[shape as ShapeName];
	const which = alias?.corners && kept[alias.corners];
	const radius = zero(radiusValue(which ? alias.from : shape)!);
	// A smoothed corner is drawn larger than it says, so what comes off it is larger too.
	const less = isCapsule(shape) ? lengthValue(padding) : `${lengthValue(padding)} * var(--k-corner-scale)`;
	const inset = `calc(${radius} - ${less})`;
	return {
		...Object.fromEntries(corners.map((corner, at) => [`--k-concentric-${corner}`, which && !which[at] ? '0px' : inset])),
		'--k-concentric-corner': cornerValue(shape),
	};
}

/** `calc()` won't add a length to a bare zero. */
const zero = (length: string) => (length === '0' ? '0px' : length);

/** Whether a padding is the same all round, and not `8px 16px`. */
export const isEven = (padding: Length) => typeof padding === 'number' || padding.includes('(') || !/\s/.test(padding.trim());
