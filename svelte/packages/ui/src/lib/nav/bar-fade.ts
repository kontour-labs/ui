interface EasedFade {
	/** The way it thins out: down from a top bar, up from a bottom one. */
	to?: 'top' | 'bottom';
	/** Where it is still whole, along that way. */
	solidAt?: string;
	/** Where there is none of it left. */
	clearAt?: string;
}

/**
 * A bar's ground thinning out over the page, as a CSS gradient. For a `mask-image`
 * with no colour given, or a background with one.
 *
 * Eased rather than straight, as a hero's fade is, so that there is no line where
 * it starts or ends.
 */
export function easedFade({ to = 'bottom', solidAt = '0px', clearAt = '100%' }: EasedFade = {}, colour = 'black'): string {
	const stops = [
		[0, 100],
		[0.25, 84],
		[0.5, 50],
		[0.75, 16],
		[1, 0],
	].map(([at, whole]) => `color-mix(in srgb, ${colour} ${whole}%, transparent) calc(${solidAt} + (${clearAt} - ${solidAt}) * ${at})`);
	return `linear-gradient(to ${to}, ${stops.join(', ')})`;
}
