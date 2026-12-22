/**
 * How far in a rounded corner of `radius` has come at `fromEdge` in from the
 * edge it is on: the most a line of words there may be drawn out to.
 */
export function cornerInset(radius: number, fromEdge: number): number {
	if (radius <= 0 || fromEdge >= radius) return 0;
	const down = radius - Math.max(0, fromEdge);
	return radius - Math.sqrt(Math.max(0, radius * radius - down * down));
}

interface Point {
	x: number;
	y: number;
}
interface Size {
	width: number;
	height: number;
}

const within = (value: number, low: number, high: number) => Math.min(Math.max(value, low), Math.max(low, high));

/**
 * Where a badge goes so that all of it is inside the marker, `margin` clear of
 * its edge: at `anchor`, or as near to it as the marker's sides and its round
 * corners allow. `container` is the marker, from its own corner.
 */
export function badgeCentreInside(anchor: Point, badge: Size, container: Size, radius: number, margin: number): Point {
	const [halfWidth, halfHeight] = [badge.width / 2, badge.height / 2];
	const [right, bottom] = [container.width - margin, container.height - margin];
	let x = within(anchor.x, margin + halfWidth, right - halfWidth);
	let y = within(anchor.y, margin + halfHeight, bottom - halfHeight);
	const r = Math.min(Math.max(0, radius - margin), Math.min(right - margin, bottom - margin) / 2);
	if (r <= 0) return { x, y };
	for (const [across, down] of [[1, -1], [-1, -1], [1, 1], [-1, 1]] as const) {
		const dx = x + across * halfWidth - (across > 0 ? right - r : margin + r);
		const dy = y + down * halfHeight - (down > 0 ? bottom - r : margin + r);
		if (dx * across <= 0 || dy * down <= 0) continue;
		const distance = Math.hypot(dx, dy);
		if (distance <= r) continue;
		x -= (dx / distance) * (distance - r);
		y -= (dy / distance) * (distance - r);
	}
	return { x, y };
}
