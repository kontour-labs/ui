import type { IconSource } from './icon-data.ts';
import * as glyphs from './glyphs.ts';

/**
 * Every glyph the library draws on its own behalf: a select's chevron, a toast's
 * close, a sorted column's arrow. Tabler's, unless the app gives `KontourTheme`
 * others: `<KontourTheme icons={{ close: MyCross }}>` replaces that one and
 * leaves the rest.
 */
export type SystemIcons = { [Name in keyof typeof glyphs]: IconSource };

export const systemIcons: SystemIcons = glyphs;
