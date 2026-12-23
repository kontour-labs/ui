<!-- One coach mark by itself, for the `coachmark` attachment. -->
<script lang="ts">
	import Button from '../components/action/Button.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import Anchored from './Anchored.svelte';
	import type { TipOptions } from './coachmark-attachments.svelte.ts';
	import CoachmarkBubble from './CoachmarkBubble.svelte';
	import { onward, toneSolid } from './coachmark-look.ts';
	import Overlay from './Overlay.svelte';
	import { boundsOf } from './written-in.ts';

	interface Props {
		anchor: HTMLElement;
		visible: boolean;
		options: TipOptions;
		dismissLabel: string;
		onDismiss: () => void;
	}
	let { anchor, visible, options, dismissLabel, onDismiss }: Props = $props();

	const theme = useTheme();
	const said = $derived(theme.strings.sentences([options.title, options.message]));
	// Nobody asked for it and the focus stays where it is, so it says itself: to a
	// region that was there before the words were.
	let announced = $state('');
	$effect(() => {
		if (!visible) return void (announced = '');
		const words = said;
		const soon = setTimeout(() => (announced = words), 100);
		return () => clearTimeout(soon);
	});
</script>

<span class="said" role="status">{announced}</span>
<Overlay {visible} layer="tooltip" scrim="transparent" trapFocus={false} {dismissLabel} {onDismiss}>
	<Anchored
		anchor={() => boundsOf(anchor)}
		side={options.side}
		alignment={options.alignment}
		gap={4}
		fromScale={0.85}
		fitWhole
		arrow={toneSolid(options.tone).container}
		arrowEdged={false}
	>
		<CoachmarkBubble {said} title={options.title} message={options.message} icon={options.icon} tone={options.tone}>
			<span class="space"></span>
			<Button size="small" colours={onward} onclick={onDismiss}>{dismissLabel}</Button>
		</CoachmarkBubble>
	</Anchored>
</Overlay>

<style>
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
	.space {
		flex: 1;
	}
</style>
