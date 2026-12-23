import type { Tone } from '../theme/tone.ts';

/** What a mark is filled with, and what is written on it. */
export interface SolidTone {
	container: string;
	content: string;
}

/** By the theme's own names and not the tone's stylesheet, for the ball, which is between two of them. */
export const toneSolid = (tone: Tone): SolidTone =>
	tone === 'neutral'
		? { container: 'var(--k-colour-surface-inverse)', content: 'var(--k-colour-on-surface-inverse)' }
		: { container: `var(--k-colour-${tone}-solid)`, content: `var(--k-colour-${tone}-on-solid)` };

const mixed = (from: string, to: string, at: number) => `color-mix(in oklab, ${from} ${Math.round((1 - at) * 1000) / 10}%, ${to})`;

export const toneBetween = (from: SolidTone, to: SolidTone, at: number): SolidTone =>
	at >= 1 || from.container === to.container
		? to
		: { container: mixed(from.container, to.container, Math.max(0, at)), content: mixed(from.content, to.content, Math.max(0, at)) };

/** The way on, filled in the bubble's ink: as a ghost on so strong a ground it read as words and not as a button. */
export const onward = { container: 'var(--k-tone-on-solid)', content: 'var(--k-tone-solid)', border: 'transparent' };
