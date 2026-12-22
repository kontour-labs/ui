import { useMotion } from '../../theme/theme-motion.ts';
import { fillTime } from './progress.ts';

/**
 * How long the bars in a step wait for the fill to reach it, in milliseconds.
 * None for one that is there from the start. Call it while the component is
 * being set up.
 */
export function chaseDelay(filled: () => number): { readonly value: number } {
	const motion = useMotion();
	let last = filled();
	let delay = $state(0);
	$effect.pre(() => {
		const now = filled();
		if (now === last) return;
		const spring = motion.spring('default');
		delay = 'stiffness' in spring ? fillTime(spring, now - last) : 0;
		last = now;
	});
	return {
		get value() {
			return delay;
		},
	};
}
