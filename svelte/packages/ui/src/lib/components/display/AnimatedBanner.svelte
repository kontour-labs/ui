<script lang="ts" module>
	import type { BannerProps } from './Banner.svelte';

	export interface AnimatedBannerProps extends BannerProps {
		/** Whether it is there. */
		visible: boolean;
	}
</script>

<script lang="ts">
	import type { TransitionConfig } from 'svelte/transition';
	import { ease } from '../../theme/motion.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import Banner from './Banner.svelte';

	let { visible, tone = 'info', role = tone === 'danger' ? 'alert' : 'status', class: className, style, ...rest }: AnimatedBannerProps = $props();

	const motion = useMotion();

	/**
	 * Opens and shuts it: the room takes the usual time, and the fade is over
	 * sooner, both ways. One turned back half way goes on from where it had got to.
	 */
	function opens(node: HTMLElement) {
		let drawn = (at: number): [room: number, ink: number] => [at, at];
		return ({ direction }: { direction?: 'in' | 'out' | 'both' } = {}): TransitionConfig => {
			const fade = motion.tween('fast');
			if (motion.reduceMotion) return { duration: fade.duration, css: (at) => `opacity:${ease(fade.easing, at)}` };
			const room = motion.tween('default');
			const height = node.offsetHeight;
			const target = direction === 'out' ? 0 : 1;
			const before = drawn;
			let start: number | undefined;
			drawn = (at) => {
				start ??= at;
				const [height, ink] = before(start);
				const travelled = Math.abs(at - start);
				const whole = Math.abs(target - start) || 1;
				return [
					height + (target - height) * ease(room.easing, travelled / whole),
					ink + (target - ink) * ease(fade.easing, (travelled * room.duration) / Math.min(fade.duration, whole * room.duration)),
				];
			};
			const now = drawn;
			return {
				duration: room.duration,
				css: (at) => {
					const [open, ink] = now(at);
					return `overflow:clip;height:${open * height}px;opacity:${ink}`;
				},
			};
		};
	}
</script>

<!--
@component
A `Banner` that opens and closes its own room, so that what is under it slides
rather than jumps.

```svelte
<AnimatedBanner visible={offline} tone="warning">You are offline. Times may be out of date.</AnimatedBanner>
```
-->
<!-- Always there, and empty until there is something to say: a screen reader listens to what it has already met. -->
<div {role} class={['animated', className]} {style} data-shown={visible ? '' : undefined}>
	{#if visible}
		<div transition:opens><Banner {...rest} {tone} role="none" /></div>
	{/if}
</div>

<style>
	.animated {
		width: 100%;
	}
	/* Out of the flow while it is empty, or a gap between it and its neighbours would show. */
	.animated:empty {
		position: absolute;
		width: 0;
		overflow: hidden;
		clip-path: inset(50%);
	}
</style>
