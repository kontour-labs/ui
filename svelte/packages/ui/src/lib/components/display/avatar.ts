import { getContext, setContext } from 'svelte';
import type { ColourName } from '../../theme/generated/tokens.ts';
import type { LocaleFormats } from '../../locale/locale-formats.ts';

/** 20px in a line of text, 24px in a stack or a compact row, 40px in a list, 56px on a card and 80px on a profile. */
export type AvatarSize = 'xSmall' | 'small' | 'medium' | 'large' | 'xLarge';

/** Where on the rim a decoration sits. */
export type AvatarCorner = 'topStart' | 'topEnd' | 'bottomStart' | 'bottomEnd';

const diameters: Record<AvatarSize, number> = { xSmall: 20, small: 24, medium: 40, large: 56, xLarge: 80 };

/** Across, as a CSS length. */
export const diameterValue = (size: AvatarSize | number | (string & {})): string =>
	typeof size === 'number' ? `${size}px` : size in diameters ? `${diameters[size as AvatarSize]}px` : size;

const grounds = ['accent.solid', 'success.solid', 'warning.solid', 'danger.solid', 'info.solid', 'primary'] as const satisfies readonly ColourName[];

/** Whose colour it is, which is the same everywhere they are seen and on every device. */
export function avatarGround(name: string): (typeof grounds)[number] {
	let sum = 0;
	for (let at = 0; at < name.length; at++) sum += name.charCodeAt(at);
	return grounds[sum % grounds.length]!;
}

/** The first letter of the first two words. */
export function initials(name: string, formats: LocaleFormats, unknown: string): string {
	return (
		name
			.split(/[ \t\u3000]+/)
			.filter((word) => word.trim())
			.slice(0, 2)
			.map((word) => formats.uppercase(formats.firstGrapheme(word)))
			.join('') || unknown
	);
}

/** What an avatar tells what is on its rim. */
export interface AvatarContext {
	/** Across, as a CSS length. */
	readonly diameter: string;
}

const key = Symbol('kontour-avatar');

export function provideAvatar(avatar: AvatarContext): void {
	setContext(key, avatar);
}

export function useAvatar(): AvatarContext {
	const avatar = getContext<AvatarContext | undefined>(key);
	if (!avatar) throw new Error('This goes in an Avatar’s `decorations`, on whose rim it sits.');
	return avatar;
}
