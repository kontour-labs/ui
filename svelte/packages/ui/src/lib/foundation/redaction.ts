import { getContext, setContext } from 'svelte';
import './placeholder.css';

export interface Redaction {
	readonly enabled: boolean;
	/** Tells every redaction round this one that something inside it is live. Answers with how to take it back. */
	live(): () => void;
}

const key = Symbol('kontour-redaction');

export const enclosingRedaction = (): Redaction | undefined => getContext(key);
export const provideRedaction = (redaction: Redaction): void => void setContext(key, redaction);

/** Whether what is here stands for something that hasn't arrived. Call it while the component is being set up. */
export function isRedacted(): () => boolean {
	const redaction = enclosingRedaction();
	return () => redaction?.enabled ?? false;
}

export interface RedactedOptions {
	/** Whatever the `Redacted` round it says, where this is left out. */
	enabled?: boolean;
}

/**
 * Attributes that draw an element of your own as a placeholder the same size,
 * inside a `Redacted`: a picture, a chart, a map. `Text` and `Icon` do it
 * themselves.
 *
 * ```svelte
 * <img class="photo" src={url} alt="" width="64" height="64" {...redacted()} />
 * ```
 *
 * It keeps its size and its `border-radius`, and nothing else of it is drawn.
 * Give it `enabled` for one thing that loads on its own, with no `Redacted`.
 */
export function redacted({ enabled }: RedactedOptions = {}): Record<string, string | boolean | undefined> {
	return { 'data-k-redacts': enabled === undefined ? '' : enabled ? 'on' : 'off', inert: enabled || undefined };
}
