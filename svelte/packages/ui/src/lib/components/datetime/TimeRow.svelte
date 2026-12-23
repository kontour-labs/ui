<!--
"Time" and the chosen time in a pill, under a `DateTimePicker`'s calendar where its
wheels don't fit beside it. The pill opens them.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import Text from '../../foundation/Text.svelte';
	import { enclosingOverlayHost } from '../../overlay/overlay-host-state.svelte.ts';
	import Popover from '../../overlay/Popover.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';

	interface Props {
		/** The time, as it is written. */
		shown: string;
		disabled: boolean;
		wheels: Snippet;
	}
	let { shown, disabled, wheels }: Props = $props();

	const theme = useTheme();
	// With nowhere to open the wheels, it still says the time.
	const canOpen = enclosingOverlayHost() !== undefined;
	let open = $state(false);
</script>

<div class="row">
	<!-- The pill says it, and a screen reader would hear it twice. -->
	<Text textStyle="bodyMedium" colour={disabled ? 'contentDisabled' : 'content'} maxLines={1} overflow="ellipsis" class="name" aria-hidden="true">
		{theme.strings.time}
	</Text>
	<span class="anchor">
		<!-- The accent while they are open, since it is what they turn. At high contrast that is too near its ground to say so alone. -->
		<Button
			variant="tertiary"
			size="small"
			{disabled}
			metrics={{ textStyle: 'bodyMedium' }}
			colours={open
				? { container: 'accent.container', content: 'accent.onContainer', border: theme.contrast === 'high' ? 'accent.onContainer' : undefined }
				: undefined}
			style="font-variant-numeric: tabular-nums"
			aria-label="{theme.strings.time}, {shown}"
			aria-haspopup={canOpen ? 'dialog' : undefined}
			aria-expanded={canOpen ? open : undefined}
			onclick={() => (open = canOpen && !open)}
		>
			{shown}
		</Button>
		{#if canOpen}
			<!-- A drag on a wheel is the wheel's, and not the reader leaving. -->
			<Popover bind:visible={open} alignment="end" dismissOnScroll={false} aria-label={theme.strings.time}>
				{@render wheels()}
			</Popover>
		{/if}
	</span>
</div>

<style>
	/* In as far as the arrows over it and the days are, and not to the calendar's own edge. */
	.row {
		display: flex;
		align-items: baseline;
		align-content: flex-start;
		flex-wrap: wrap;
		box-sizing: border-box;
		min-height: var(--k-sizing-control-height-medium);
		padding-inline: var(--k-spacing-sm);
	}
	.row > :global(.name) {
		flex: 1;
		min-width: 0;
	}
	.anchor {
		display: inline-flex;
	}
</style>
