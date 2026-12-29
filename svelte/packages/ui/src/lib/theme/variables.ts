import { kebab, styles } from './css.ts';
import {
	colourAliases,
	cssBlur,
	darkShadowBoost,
	shapeAliases,
	type ColourName,
	type ColourScheme,
	type ComponentDefaults,
	type Corner,
	type CubicBezier,
	type Elevation,
	type Motion,
	type Shapes,
	type Sizing,
	type Spacing,
	type Spring,
	type TypeStyle,
	type TypeStyleName,
} from './generated/tokens.ts';
import { springTransition } from './motion.ts';

/** Some of a scheme's colours, and some of any tone's. */
export type SomeColours = {
	[Name in keyof ColourScheme]?: ColourScheme[Name] extends string ? string : Partial<ColourScheme[Name]>;
};

/**
 * Colours of an app's own, over the theme's.
 *
 * Given on their own they are used in light and in dark, which suits a brand's
 * accent and little else. Given as `light` and `dark` each has its own, and CSS
 * chooses, so that the page is right before any JavaScript has run. A colour
 * given for only one of the two is used for both.
 */
export type ThemeColours = SomeColours | { light: SomeColours; dark: SomeColours };

/** The parts of the theme an app can change. Whatever is left out stays as it is. */
export interface ThemeTokens {
	/** Colours over the theme's own, one for light and dark alike or one of each. */
	colours?: ThemeColours;
	/** Any part of any type style: a font, a size, a weight. */
	typography?: Partial<Record<TypeStyleName, Partial<TypeStyle>>>;
	/** Corner radii by name, which everything drawn with that shape follows. */
	shapes?: Partial<Shapes>;
	/** Steps of the spacing scale, in pixels. */
	spacing?: Partial<Spacing>;
	/** The theme's shadows, by name. */
	elevation?: Partial<Elevation>;
	/** Durations, easings and springs. */
	motion?: Partial<Motion>;
	/** Measurements that components share: the least touch target, the icon sizes, the width of a border. */
	sizing?: Partial<Sizing>;
	/** Single components' own measurements, such as how wide an open rail is. */
	componentDefaults?: Partial<ComponentDefaults>;
}

/** What the reader has asked for, where a variable depends on it. */
export interface ReaderSettings {
	highContrast: boolean;
	reduceMotion: boolean;
}

type Variables = Record<string, string | number | undefined>;

/** `{ accent: { solid } }` → `accent.solid`. */
function flat(colours: SomeColours): Map<ColourName, string> {
	const out = new Map<ColourName, string>();
	for (const [name, value] of Object.entries(colours)) {
		if (typeof value === 'string') out.set(name as ColourName, value);
		else for (const [part, colour] of Object.entries(value ?? {})) out.set(`${name}.${part}` as ColourName, colour);
	}
	return out;
}

const colourVariable = (name: string) => `--k-colour-${kebab(name)}`;

function colourVariables(colours: ThemeColours, highContrast: boolean, into: Variables): void {
	const pair = isPair(colours) ? colours : undefined;
	const light = flat(pair ? pair.light : (colours as SomeColours));
	const dark = pair ? flat(pair.dark) : light;
	const given = new Set([...light.keys(), ...dark.keys()]);

	for (const name of given) {
		const inLight = light.get(name) ?? dark.get(name);
		const inDark = dark.get(name) ?? light.get(name);
		into[colourVariable(name)] = inLight === inDark ? inLight : `light-dark(${inLight}, ${inDark})`;
	}
	// What follows a colour that was given, and wasn't given itself.
	for (const [name, source] of Object.entries(colourAliases[highContrast ? 'high' : 'standard'])) {
		if (given.has(source) && !given.has(name as ColourName)) into[colourVariable(name)] = `var(${colourVariable(source)})`;
	}
	if (given.has('contentDisabled')) into['--k-disabled-ink'] = `var(${colourVariable('contentDisabled')})`;
}

/** Shapes that are drawn on the capsule's curve, whose radius is not adjusted for a smoothed corner. */
const capsules = new Set(['pill', 'capsule', 'field', 'control']);

/** The shapes that are also there for a plain round corner, `--k-shape-medium-round`, as the ends of a group are. */
const rounds = new Set(['extraSmall', 'small', 'medium', 'large', 'extraLarge', 'container', 'panel']);

function shapeVariables(shapes: Partial<Shapes>, into: Variables): void {
	const radius = (name: string, value: number) =>
		value === Infinity ? 'calc(infinity * 1px)' : capsules.has(name) ? `${value}px` : `calc(${value}px * var(--k-corner-scale))`;
	for (const [name, value] of Object.entries(shapes) as [keyof Shapes, Corner | string][]) {
		if (name === 'lineCap') {
			into['--k-line-cap'] = value as string;
			continue;
		}
		const corners = Array.isArray(value) ? (value as readonly number[]) : [value as number];
		into[`--k-shape-${kebab(name)}`] = corners.map((corner) => radius(name, corner)).join(' ');
		if (rounds.has(name) && corners.length === 1) into[`--k-shape-${kebab(name)}-round`] = `${corners[0]}px`;
	}
	for (const [name, { from, corners }] of Object.entries(shapeAliases) as [keyof Shapes, { from: keyof Shapes; corners?: string }][]) {
		if (shapes[from] === undefined || shapes[name] !== undefined) continue;
		const source = `var(--k-shape-${kebab(from)})`;
		into[`--k-shape-${kebab(name)}`] =
			corners === 'top' ? `${source} ${source} 0 0` : corners === 'leading' ? `${source} 0 0 ${source}` : source;
		if (rounds.has(name)) into[`--k-shape-${kebab(name)}-round`] = `var(--k-shape-${kebab(from)}-round)`;
	}
}

function typeVariables(typography: NonNullable<ThemeTokens['typography']>, into: Variables): void {
	for (const [name, style] of Object.entries(typography)) {
		const variable = `--k-type-${kebab(name)}`;
		if (style.size !== undefined) into[`${variable}-size`] = `${style.size / 16}rem`;
		if (style.lineHeight !== undefined) into[`${variable}-line-height`] = style.lineHeight;
		if (style.weight !== undefined) into[`${variable}-weight`] = style.weight;
		if (style.tracking !== undefined) into[`${variable}-tracking`] = `${style.tracking}em`;
		if (style.family !== undefined) {
			into[`${variable}-family`] = style.family === 'text' || style.family === 'mono' ? `var(--k-font-${style.family})` : style.family;
		}
		if (style.features !== undefined) into[`${variable}-features`] = `"${style.features}"`;
	}
}

function elevationVariables(elevation: Partial<Elevation>, into: Variables): void {
	for (const [name, layers] of Object.entries(elevation)) {
		into[`--k-elevation-${kebab(name)}`] =
			layers
				.map(({ x = 0, y, blur, spread = 0, alpha, colour = 'black' }) => {
					const at = (strength: number) =>
						`color-mix(in srgb, ${colour} ${Number((Math.min(1, strength) * 100).toFixed(2))}%, transparent)`;
					return `${x}px ${y}px ${cssBlur(blur)}px ${spread}px light-dark(${at(alpha)}, ${at(alpha * darkShadowBoost)})`;
				})
				.join(', ') || 'none';
	}
}

const durations = new Set(['instant', 'fast', 'default', 'slow', 'deliberate']);

function motionVariables(motion: Partial<Motion>, reduced: boolean, into: Variables): void {
	for (const [name, value] of Object.entries(motion) as [string, number | CubicBezier | Spring][]) {
		if (durations.has(name)) into[`--k-motion-duration-${name}`] = `${value as number}ms`;
		else if (Array.isArray(value)) into[`--k-motion-easing-${name}`] = `cubic-bezier(${value.join(', ')})`;
		// Reduced motion has no springs to change: each is the fast tween.
		else if (!reduced) into[`--k-motion-${kebab(name)}`] = springTransition(value as Spring);
	}
	const tween = (name: string, duration: string, easing: string) => {
		into[`--k-motion-tween-${name}`] = `var(--k-motion-duration-${reduced ? 'fast' : duration}) var(--k-motion-easing-${easing})`;
	};
	tween('default', 'default', 'standard');
	tween('fast', 'fast', 'standard');
	tween('exit', 'fast', 'exit');
	tween('slow', 'slow', 'standard');
}

const isPair = (colours: ThemeColours): colours is { light: SomeColours; dark: SomeColours } => 'light' in colours && 'dark' in colours;

function mergeSome(under: SomeColours, over: SomeColours): SomeColours {
	const out: Record<string, unknown> = { ...under };
	for (const [name, value] of Object.entries(over)) {
		out[name] = typeof value === 'object' ? { ...(out[name] as object | undefined), ...value } : value;
	}
	return out as SomeColours;
}

function mergeColours(under: ThemeColours, over: ThemeColours): ThemeColours {
	if (!isPair(under) && !isPair(over)) return mergeSome(under, over);
	const of = (colours: ThemeColours, scheme: 'light' | 'dark') => (isPair(colours) ? colours[scheme] : colours);
	return { light: mergeSome(of(under, 'light'), of(over, 'light')), dark: mergeSome(of(under, 'dark'), of(over, 'dark')) };
}

/** What one theme changed with what a theme inside it changes, the inner one winning. */
export function mergeTokens(under: ThemeTokens, over: ThemeTokens): ThemeTokens {
	const typography = { ...under.typography };
	for (const [name, style] of Object.entries(over.typography ?? {}) as [TypeStyleName, Partial<TypeStyle>][]) {
		typography[name] = { ...typography[name], ...style };
	}
	return {
		colours: under.colours && over.colours ? mergeColours(under.colours, over.colours) : (over.colours ?? under.colours),
		typography,
		shapes: { ...under.shapes, ...over.shapes },
		spacing: { ...under.spacing, ...over.spacing },
		elevation: { ...under.elevation, ...over.elevation },
		// Left out when there is none, because giving it at all writes the tweens out again.
		motion: under.motion || over.motion ? { ...under.motion, ...over.motion } : undefined,
		sizing: { ...under.sizing, ...over.sizing },
		componentDefaults: { ...under.componentDefaults, ...over.componentDefaults },
	};
}

/** The theme's variables for what an app has changed, as an inline style. */
export function tokenVariables(tokens: ThemeTokens, reader: ReaderSettings): string | undefined {
	const out: Variables = {};
	if (tokens.colours) colourVariables(tokens.colours, reader.highContrast, out);
	if (tokens.shapes) shapeVariables(tokens.shapes, out);
	if (tokens.typography) typeVariables(tokens.typography, out);
	if (tokens.elevation) elevationVariables(tokens.elevation, out);
	if (tokens.motion) motionVariables(tokens.motion, reader.reduceMotion, out);
	for (const [name, value] of Object.entries(tokens.spacing ?? {})) out[`--k-spacing-${kebab(name)}`] = `${value}px`;
	for (const [name, value] of Object.entries(tokens.sizing ?? {})) out[`--k-sizing-${kebab(name)}`] = `${value}px`;
	for (const [name, value] of Object.entries(tokens.componentDefaults ?? {})) {
		if (name === 'uppercaseLabels') out['--k-label-case'] = value ? 'uppercase' : 'none';
		else out[`--k-${kebab(name)}`] = /Scale|Threshold/.test(name) ? (value as number) : `${value}px`;
	}
	return styles(out);
}
