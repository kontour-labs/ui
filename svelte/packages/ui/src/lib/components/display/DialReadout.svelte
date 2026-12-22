<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Words from '../../foundation/Words.svelte';
	import type { Slot } from '../../foundation/slot.ts';
	import type { TypeStyleName } from '../../theme/generated/tokens.ts';
	import { typeClass } from '../../theme/css.ts';

	/** What is written in the middle of a dial: a figure, and what it is of. */
	let { figure, label, textStyle }: { figure?: Slot; label?: Slot; textStyle: TypeStyleName } = $props();
</script>

{#snippet words(content: Slot)}
	{#if typeof content === 'string'}<SlotContent {content} />{:else}<Words>{@render content()}</Words>{/if}
{/snippet}

<span class="readout">
	{#if figure !== undefined}<span class={['line', typeClass(textStyle)]}>{@render words(figure)}</span>{/if}
	{#if label !== undefined}<span class="line caption k-type-label-small">{@render words(label)}</span>{/if}
</span>

<style>
	.readout {
		display: flex;
		flex-direction: column;
		align-items: center;
		max-width: 100%;
	}
	.line {
		max-width: 100%;
		overflow: hidden;
		text-align: center;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
	.caption {
		color: var(--_caption, var(--k-colour-content-muted));
	}
</style>
