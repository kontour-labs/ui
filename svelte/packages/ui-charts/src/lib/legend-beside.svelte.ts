import { tick } from 'svelte';
import type { Attachment } from 'svelte/attachments';

/**
 * Whether a legend that is to be beside its chart fits there. Yes until it can be
 * measured, which `fits` does without anybody seeing it.
 */
export function legendBeside(wanted: () => boolean, fits: (body: HTMLElement, legend: HTMLElement) => boolean): { readonly fits: boolean; watch: Attachment<HTMLElement> } {
	let answer = $state(true);
	return {
		get fits() {
			return answer;
		},
		watch: (body) => {
			if (!wanted()) return;
			let gone = false;
			const watching = new ResizeObserver(() => {
				const legend = body.querySelector<HTMLElement>('[data-chart-legend]');
				if (legend && body.clientWidth) answer = fits(body, legend);
			});
			watching.observe(body);
			void tick().then(() => {
				const legend = body.querySelector('[data-chart-legend]');
				if (legend && !gone) watching.observe(legend);
			});
			return () => {
				gone = true;
				watching.disconnect();
			};
		},
	};
}
