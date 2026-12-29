import { colourNames, elevationNames, type ColourName, type ElevationName, type ShapeName, type TypeStyleName } from './generated/tokens.ts';

/** A length: a number of pixels, or any CSS length. */
export type Length = number | string;

/**
 * A colour: the name of one of the theme's, `'surface'` or `'accent.solid'`, or
 * any CSS colour. The theme's is nearly always right, because it is the one that
 * changes with dark mode and high contrast.
 */
export type Colour = ColourName | (string & {});

/** A corner: the name of one of the theme's shapes, a radius in pixels, or any CSS radius. */
export type Shape = ShapeName | number | (string & {});

/** A shadow: the name of one of the theme's elevations, `'none'`, or any CSS shadow. */
export type Shadow = ElevationName | 'none' | (string & {});

/** A line round something. A width left out is the theme's `borderWidth`. */
export interface BorderStroke {
	/** How thick it is. The theme's `borderWidth` where it is left out. */
	width?: Length;
	/** What it is drawn in. */
	colour: Colour;
}

const names: ReadonlySet<string> = new Set(colourNames);

/** `controlHeightXSmall` → `control-height-x-small`, as the variables are named. */
export function kebab(name: string): string {
	return name.replace(/(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])/g, '-').replaceAll('.', '-').toLowerCase();
}

export function isColourName(value: string): value is ColourName {
	return names.has(value);
}

export function colourValue(value: Colour | undefined): string | undefined {
	if (value === undefined) return undefined;
	return isColourName(value) ? `var(--k-colour-${kebab(value)})` : value;
}

export function lengthValue(value: Length | undefined): string | undefined {
	return typeof value === 'number' ? `${value}px` : value;
}

export function shadowValue(value: Shadow | undefined): string | undefined {
	if (value === undefined || value === 'none') return value;
	return (elevationNames as readonly string[]).includes(value) ? `var(--k-elevation-${kebab(value)})` : value;
}

/** Whether a string names one of the theme's shapes rather than being a CSS radius. */
const shapeName = /^[a-z]+$/i;

export function radiusValue(value: Shape | undefined): string | undefined {
	// A radius is drawn a little larger where the browser smooths the corner, so that it looks the same size.
	if (typeof value === 'number') return value ? `calc(${value}px * var(--k-corner-scale))` : '0';
	if (value === undefined) return undefined;
	return shapeName.test(value) ? `var(--k-shape-${kebab(value)})` : value;
}

/**
 * The shapes whose ends can be whole semicircles. A curve that eases into its
 * edges has nowhere to ease on an end that is all corner, so these are drawn on
 * the capsule's curve and the rest on the theme's.
 */
const capsules: ReadonlySet<string> = new Set(['pill', 'capsule', 'control', 'field']);

export function isCapsule(value: Shape): boolean {
	return typeof value === 'string' && capsules.has(value);
}

export function cornerValue(value: Shape | undefined): string | undefined {
	if (value === undefined) return undefined;
	if (typeof value === 'string' && value.includes('--k-concentric')) {
		// The container's curve, or outside one that of the shape it fell back to.
		const alone = /--k-shape-(pill|capsule|control|field)\b/.test(value) ? 'pill' : 0;
		return `var(--k-concentric-corner, ${cornerValue(alone)})`;
	}
	return isCapsule(value) ? 'var(--k-corner-shape-capsule)' : 'var(--k-corner-shape)';
}

export function typeClass(value: TypeStyleName | undefined): string | undefined {
	return value && `k-type-${kebab(value)}`;
}

/**
 * Inline styles from an object, leaving out what was not given, with the
 * caller's own `style` last so that theirs wins.
 */
export function styles(
	declarations: Record<string, string | number | undefined | null | false>,
	own?: string | null,
): string | undefined {
	let out = '';
	for (const [property, value] of Object.entries(declarations)) {
		if (value !== undefined && value !== null && value !== false) out += `${property}:${value};`;
	}
	if (own) out += own;
	return out || undefined;
}
