import type { IconSource } from '../icons/icon-data.ts';
import type { SystemIcons } from '../icons/system-icons.ts';
import './tone.css';

/**
 * What something is saying about itself, from routine to urgent: the same six
 * words for everything that carries a meaning in its colour, a `Banner`, a `Tag`
 * or a toast. What a tone looks like is the component's business, and what it
 * means is the same everywhere.
 *
 * `neutral` has no particular meaning. `info` is worth knowing. `accent` is a
 * note in the brand's colour, for emphasis rather than status. `success` went as
 * it should. `warning` needs attention before it becomes a problem. `danger` went
 * wrong, or is about to be destroyed.
 */
export type Tone = 'neutral' | 'info' | 'accent' | 'success' | 'warning' | 'danger';

/**
 * The mark for a tone, from `useTheme().icons`: its own glyph, and `info` for
 * the two that are only notes.
 *
 * @param icons The theme's icons, to take the mark from.
 * @param tone The tone to mark.
 */
export function toneIcon(icons: SystemIcons, tone: Tone): IconSource {
	// An accent note differs from an informational one in emphasis and not in
	// kind, so it has the same mark rather than one that means nothing new.
	return tone === 'success' || tone === 'warning' || tone === 'danger' ? icons[tone] : icons.info;
}
