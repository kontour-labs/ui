/**
 * Which destination a finger at `at` is over, from their middles along the row:
 * the nearest, except that the one it is over now keeps it until another is
 * nearer by `give`. A finger at rest halfway between two wobbles by a pixel or
 * two, and each wobble was a destination reached.
 */
export function pickTarget(middles: readonly number[], at: number, current: number, give: number): number {
	const distance = (index: number) => Math.abs(middles[index]! - at);
	let nearest = -1;
	for (let index = 0; index < middles.length; index++) if (nearest < 0 || distance(index) < distance(nearest)) nearest = index;
	return current >= 0 && current < middles.length && distance(current) - distance(nearest) < give ? current : nearest;
}
