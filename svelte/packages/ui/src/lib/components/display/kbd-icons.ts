import type { IconData } from '../../icons/icon-data.ts';

const icon = (...paths: string[]): IconData => ({ paths: paths.map((d) => ({ d })) });

/**
 * The keys that have a glyph drawn on the same grid as every other icon, for a
 * `Kbd`. Use these before the characters in `KbdGlyphs`: a font draws ⌘ and ⇧ at
 * heights of its own, so that two caps side by side don't line up.
 *
 * Tabler's own paths, so that the library needs no icon package to draw them.
 */
export const KbdIcons = {
	Command: icon('M7 9a2 2 0 1 1 2 -2v10a2 2 0 1 1 -2 -2h10a2 2 0 1 1 -2 2v-10a2 2 0 1 1 2 2h-10'),
	Shift: icon('M9 20v-8h-3.586a1 1 0 0 1 -.707 -1.707l6.586 -6.586a1 1 0 0 1 1.414 0l6.586 6.586a1 1 0 0 1 -.707 1.707h-3.586v8a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1'),
	Return: icon('M18 6v6a3 3 0 0 1 -3 3h-10l4 -4m0 8l-4 -4'),
	/** The one that deletes backwards. */
	Backspace: icon('M20 6a1 1 0 0 1 1 1v10a1 1 0 0 1 -1 1h-11l-5 -5a1.5 1.5 0 0 1 0 -2l5 -5l11 0', 'M12 10l4 4m0 -4l-4 4'),
	Tab: icon('M14 12l-10 0', 'M14 12l-4 4', 'M14 12l-4 -4', 'M20 4l0 16'),
	CapsLock: icon('M9 12h-3.586a1 1 0 0 1 -.707 -1.707l6.586 -6.586a1 1 0 0 1 1.414 0l6.586 6.586a1 1 0 0 1 -.707 1.707h-3.586v6h-6v-6', 'M9 21h6'),
	PageUp: icon('M7 11l5 -5l5 5', 'M7 17l5 -5l5 5'),
	PageDown: icon('M7 7l5 5l5 -5', 'M7 13l5 5l5 -5'),
	/** The space bar, where a blank cap would read as a mistake. */
	Space: icon('M4 10v3a1 1 0 0 0 1 1h14a1 1 0 0 0 1 -1v-3'),
};

/** The characters that stand for keys, for a string, or for the keys `KbdIcons` has no glyph for. */
export const KbdGlyphs = {
	Command: '\u2318',
	/** Option on a Mac, and Alt elsewhere. */
	Option: '\u2325',
	Shift: '\u21E7',
	Control: '\u2303',
	Return: '\u23CE',
	/** The one that deletes backwards. */
	Backspace: '\u232B',
	/** The one that deletes forwards. */
	Delete: '\u2326',
	Escape: '\u238B',
	Tab: '\u21E5',
	CapsLock: '\u21EA',
	ArrowUp: '\u2191',
	ArrowDown: '\u2193',
	ArrowLeft: '\u2190',
	ArrowRight: '\u2192',
	PageUp: '\u21DE',
	PageDown: '\u21DF',
	/** The space bar. */
	Space: '\u2423',
} as const;
