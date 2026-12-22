<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { IconSource } from '../../icons/icon-data.ts';

	export interface AccordionProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** What opens. */
		children: Snippet;
		/** Whether it is open. `bind:expanded` keeps yours in step. */
		expanded?: boolean;
		/** Hears each change the reader makes, by a press or by finding a word that is inside it. */
		onExpandedChange?: (expanded: boolean) => void;
		/** What is always there to press. */
		label: Slot;
		/** A second line, under the label. */
		supporting?: Slot;
		/** What comes first: usually an `<Icon>`. */
		leading?: Slot;
		disabled?: boolean;
		/** What turns over as it opens, or `null` for nothing. */
		chevron?: IconSource | null;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';

	const theme = useTheme();
	const feedback = useFeedback();

	let {
		children,
		expanded = $bindable(false),
		onExpandedChange,
		label,
		supporting,
		leading,
		disabled = false,
		chevron = theme.icons.chevronDown,
		class: className,
		style,
		onclick,
		...rest
	}: AccordionProps = $props();

	const click: typeof onclick = (event) => {
		if (disabled) {
			event.preventDefault();
			return;
		}
		feedback.tap();
		onclick?.(event);
	};

	/** The browser opens it, for a press and for a word found on the page, and says so afterwards. */
	const toggled = (event: Event & { currentTarget: HTMLDetailsElement }) => {
		const { open } = event.currentTarget;
		if (open === expanded) return;
		expanded = open;
		onExpandedChange?.(open);
	};
</script>

<!--
@component
A heading that opens what is under it.

```svelte
<Accordion label="Accessibility" supporting="Lifts, ramps and hearing loops">
	<Text>Step-free access at all platforms.</Text>
</Accordion>
```

It is the browser's own `<details>`, so it opens before JavaScript has loaded,
and a word inside it is found by the browser's search while it is shut.
-->
<details class={['accordion', className]} {style} open={expanded} data-disabled={disabled ? '' : undefined} ontoggle={toggled}>
	<summary
		{...rest}
		class="header k-press k-focus-ring"
		aria-disabled={disabled || undefined}
		tabindex={disabled ? -1 : undefined}
		onclick={click}
		{@attach press}
	>
		{#if leading}<span class="leading"><SlotContent content={leading} /></span>{/if}
		<span class="words">
			<span class="label k-type-title-small"><SlotContent content={label} /></span>
			{#if supporting}<span class="supporting k-type-body-small"><SlotContent content={supporting} /></span>{/if}
		</span>
		{#if chevron}<Icon icon={chevron} class="k-accordion-chevron" />{/if}
	</summary>
	<div class="fold">
		<div class="body">{@render children()}</div>
	</div>
</details>

<style>
	.accordion {
		width: 100%;
	}
	.header {
		/* A wide thing that shrinks reads as the page moving. */
		--_press-scale: 1;
		--_muted: var(--k-colour-content-muted);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		min-height: var(--k-sizing-min-touch-target);
		padding: var(--k-spacing-sm);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		color: var(--k-colour-content);
		list-style: none;
	}
	.header::-webkit-details-marker {
		display: none;
	}
	.accordion[data-disabled] > .header {
		--_muted: var(--k-colour-content-disabled);
		color: var(--k-colour-content-disabled);
		/* The browser would open it before the page's JavaScript is there to refuse. */
		pointer-events: none;
	}
	.leading {
		display: flex;
		flex: none;
		color: var(--_muted);
	}
	.words {
		display: flex;
		flex: 1;
		flex-direction: column;
		min-width: 0;
		overflow-wrap: break-word;
	}
	.label,
	.supporting {
		text-box: var(--k-text-box, trim-both text);
	}
	.supporting {
		color: var(--_muted);
	}
	.header > :global(.k-accordion-chevron) {
		color: var(--_muted);
		transition: rotate var(--k-motion-spring-bouncy);
	}
	.accordion[open] > .header > :global(.k-accordion-chevron) {
		rotate: 180deg;
	}

	/*
	 * What the browser keeps the content in is a grid whose one row opens. Shut,
	 * it isn't drawn, and that is put off until it has closed. A browser that
	 * can't be told how to draw it opens at once.
	 */
	.accordion::details-content {
		display: grid;
		grid-template-rows: 0fr;
		opacity: 0;
		transition:
			grid-template-rows calc(var(--k-motion-duration-default) * var(--k-motion-amount)) var(--k-motion-easing-standard) var(--_wait),
			opacity var(--k-motion-tween-fast),
			content-visibility var(--k-motion-tween-default) allow-discrete;
		/* Under reduced motion it fades in place, and its room goes once it has. */
		--_wait: calc(var(--k-motion-duration-fast) * (1 - var(--k-motion-amount)));
	}
	.accordion[open]::details-content {
		--_wait: 0ms;
		grid-template-rows: 1fr;
		opacity: 1;
	}
	.fold {
		min-height: 0;
		overflow: hidden;
	}
	.accordion[open] > .fold {
		/* Room for a focus ring once it is open. */
		overflow: clip;
		overflow-clip-margin: calc(var(--k-sizing-focus-ring-width) + var(--k-sizing-focus-ring-offset));
	}
	.body {
		padding: 0 var(--k-spacing-sm) var(--k-spacing-sm);
	}
</style>
