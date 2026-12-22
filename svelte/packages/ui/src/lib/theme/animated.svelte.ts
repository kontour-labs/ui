import { untrack } from 'svelte';
import type { Spring } from './generated/tokens.ts';
import type { Tween } from './motion.ts';
import { SpringValue } from './spring-value.ts';

/**
 * A number that springs to whatever `target` answers, and can be drawn from:
 * Compose's `animateFloatAsState`. For what is worked out from several moving
 * things at once, which CSS's transitions can't do.
 *
 * `by` is asked each time the target changes. `null` puts it there at once.
 * Call it while a component is being set up.
 */
export function animated(target: () => number, by: () => Spring | Tween | null, threshold = 0.0005): { readonly value: number } {
	const initial = untrack(target);
	let value = $state(initial);
	const spring = new SpringValue(initial, { threshold, onframe: () => (value = spring.value) });
	$effect(() => {
		const to = target();
		if (to === spring.target) return;
		const how = untrack(by);
		if (how) spring.animateTo(to, how);
		else spring.snapTo(to);
	});
	$effect(() => () => spring.stop());
	return {
		get value() {
			return value;
		},
	};
}
