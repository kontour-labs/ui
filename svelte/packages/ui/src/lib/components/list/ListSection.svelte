<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { Length } from '../../theme/css.ts';
	import type { SectionHeaderProps } from './SectionHeader.svelte';

	export interface ListSectionProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title'> {
		/** What the group is. */
		title?: Slot;
		/** A line under the title. */
		supporting?: Slot;
		/** At the end of the title's row: a small button. */
		action?: Snippet;
		/** Which level of heading its title is, from 1 to 6. 2 where it is left out. */
		headingLevel?: SectionHeaderProps['headingLevel'];
		/** A line under the rows: what the setting does, where `supporting` says what the group is. */
		footer?: Slot;
		/** The gap between what is in it, and under its heading. A hairline, where it is left out, which is for rows: give fields and paragraphs more. */
		spacing?: Length;
		/**
		 * How far in the title and the footer start. Left out, each is in line with what
		 * is beside it: with the words of a row, and at the edge with anything else.
		 */
		textInset?: Length;
		/** Its rows, usually an `{#each}` with a key, or anything else. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { provideGroup } from '../../foundation/group-context.ts';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { movesRows } from './moves-rows.ts';
	import SectionHeader from './SectionHeader.svelte';

	let { title, supporting, action, headingLevel, footer, spacing, textInset, children, class: className, style, ...rest }: ListSectionProps = $props();

	provideGroup();
	const motion = useMotion();

	const row = '.k-group-row, [data-k-row]';
	/**
	 * Whether what is first and last in it is a row, where the stylesheet can't tell: a
	 * row in a swipe is one, and a row in a card with padding isn't.
	 */
	const measured: Attachment<HTMLElement> = (body) => {
		const read = () => {
			for (const [end, child] of [['starts', body.firstElementChild], ['ends', body.lastElementChild]] as const) {
				const inside = child && !child.matches(row) ? [...child.querySelectorAll(row)] : [];
				const within = end === 'starts' ? inside[0] : inside.at(-1);
				const edge = end === 'starts' ? 'top' : 'bottom';
				const flush = within && Math.abs(within.getBoundingClientRect()[edge] - child!.getBoundingClientRect()[edge]) < 1;
				if (!within || flush) delete body.dataset[end];
				else body.dataset[end] = 'other';
			}
		};
		read();
		const watching = new MutationObserver(read);
		watching.observe(body, { childList: true });
		return () => watching.disconnect();
	};
</script>

<!--
@component
A titled group of rows, or of anything else.

```svelte
<ListSection title="Nearby" footer="Within a ten-minute walk.">
	{#each stops as stop (stop.id)}
		<ListItem label={stop.name} onclick={() => open(stop)} />
	{/each}
</ListSection>
```

Its rows work out their own corners. When one is added, taken away or moved the
others slide to their new places, which a key on the `{#each}` is what lets them do.
-->
<div {...rest} class={['section', className]} data-k-section style={styles({ '--_spacing': lengthValue(spacing), '--_text-inset': lengthValue(textInset) }, style)}>
	{#if title || action}
		<SectionHeader {title} {supporting} {action} {headingLevel} />
	{/if}
	<div class="body k-group" {@attach measured} {@attach movesRows(motion)}>{@render children()}</div>
	{#if footer}
		<div class="footer k-type-body-small"><SlotContent content={footer} /></div>
	{/if}
</div>

<style>
	.section {
		/* Rows that have gone are drawn under the others as they go. */
		position: relative;
		isolation: isolate;
		display: flex;
		flex-direction: column;
		gap: var(--_gap);
		width: 100%;
		--_gap: var(--_spacing, var(--k-list-item-spacing));
		--_head: 0px;
		--_foot: 0px;
	}
	.section:has(> .body > :global(:first-child:is(.k-group-row, [data-k-row]))),
	.section:has(> .body:not([data-starts]) > :global(:first-child :is(.k-group-row, [data-k-row]))) {
		--_head: var(--k-spacing-md);
	}
	.section:has(> .body > :global(:last-child:is(.k-group-row, [data-k-row]))),
	.section:has(> .body:not([data-ends]) > :global(:last-child :is(.k-group-row, [data-k-row]))) {
		--_foot: var(--k-spacing-md);
	}
	.section > :global(:not(.k-group)) {
		--k-section-inset: var(--_text-inset, var(--_head));
	}
	.body {
		display: flex;
		/* All that the heading and the footer leave, in a section of a set height. */
		flex: 1 1 auto;
		flex-direction: column;
		gap: var(--_gap);
		min-height: 0;
	}
	/* A group in it has a gap of its own. */
	.body > :global(*) {
		--_spacing: initial;
		--_text-inset: initial;
	}
	/* Nothing in it, it leaves no gap. */
	.body:not(:has(> *)) {
		display: none;
	}
	.footer {
		padding-block: var(--k-spacing-xxs) 0;
		padding-inline: var(--_text-inset, var(--_foot)) var(--k-spacing-md);
		color: var(--k-colour-content-muted);
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
</style>
