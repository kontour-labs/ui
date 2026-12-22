<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Tone } from '../../theme/tone.ts';

	export interface BannerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title'> {
		/** The message. */
		children: Snippet;
		/** What it is about, in a few words over the message. */
		title?: Slot;
		/** What comes first: usually an `<Icon>`. */
		leading?: Slot;
		/** What can be done about it. It is beside the words, and under them where that would squeeze them. */
		action?: Slot;
		/** What it means. `danger` interrupts a screen reader, and the rest wait their turn. */
		tone?: Tone;
		/** Puts a button at the end to send it away. Take the banner out of the page when it is called. */
		onDismissRequest?: () => void;
		/** The glyph on that button, or `null` for no button. */
		dismissIcon?: IconSource | null;
		/** What a screen reader calls it. */
		dismissLabel?: string;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Words from '../../foundation/Words.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';

	const theme = useTheme();

	let {
		children,
		title,
		leading,
		action,
		tone = 'info',
		onDismissRequest,
		dismissIcon = theme.icons.close,
		dismissLabel = theme.strings.dismiss,
		role = tone === 'danger' ? 'alert' : 'status',
		class: className,
		...rest
	}: BannerProps = $props();
</script>

<!--
@component
Something the reader should know about the whole page, in its flow rather than
over it.

```svelte
<Banner tone="warning" title="Delays on the Armadale line" onDismissRequest={() => (shown = false)}>
	{#snippet leading()}<Icon icon={IconAlertTriangle} />{/snippet}
	Services are running up to 12 minutes late.
</Banner>
```

A screen reader announces it when it arrives. For one that comes and goes,
`AnimatedBanner` is surer to be heard: what announces it is there beforehand.
-->
<div {...rest} {role} class={['banner', className]} data-k-tone={tone}>
	{#if leading}<span class="leading"><SlotContent content={leading} /></span>{/if}
	<div class="body">
		<div class="words">
			{#if title}<div class="title k-type-title-small"><SlotContent content={title} /></div>{/if}
			<div class="message k-type-body-small"><Words>{@render children()}</Words></div>
		</div>
		{#if action}<div class="action"><SlotContent content={action} /></div>{/if}
	</div>
	{#if onDismissRequest && dismissIcon}
		<Button
			variant="ghost"
			size="xSmall"
			shape="pill"
			metrics={{ horizontalPadding: 'calc((var(--k-sizing-control-height-x-small) - var(--k-sizing-icon-small)) / 2)' }}
			style="flex: none"
			aria-label={dismissLabel}
			onclick={() => onDismissRequest()}
		>
			<Icon icon={dismissIcon} />
		</Button>
	{/if}
</div>

<style>
	.banner {
		--k-icon-size: var(--k-sizing-icon-medium);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		width: 100%;
		/* The border is inside the padding, as it is in Compose. */
		padding: calc(var(--k-spacing-sm) - var(--k-sizing-border-width));
		border: var(--k-sizing-border-width) solid var(--k-tone-border);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-tone-container);
		color: var(--k-tone-on-container);
		--k-ground: var(--k-tone-container);
	}
	.leading {
		display: flex;
		flex: none;
	}
	/*
	 * The words ask for three fifths of the room and take what is left over. An
	 * action that won't leave them that much goes to a line of its own.
	 */
	.body {
		display: flex;
		flex: 1;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--k-spacing-xs) var(--k-spacing-sm);
		min-width: 0;
	}
	.words {
		display: flex;
		flex: 1 1 60%;
		flex-direction: column;
		gap: 2px;
		min-width: 0;
		overflow-wrap: break-word;
	}
	.title,
	.message {
		text-box: var(--k-text-box, trim-both text);
	}
	.action {
		flex: none;
		max-width: 100%;
	}
</style>
