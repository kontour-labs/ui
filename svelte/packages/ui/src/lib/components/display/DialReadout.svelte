<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';
	import type { Slot } from '../../foundation/slot.ts';
	import type { TypeStyleName } from '../../theme/generated/tokens.ts';
	import { typeClass } from '../../theme/css.ts';

	/** What is written in the middle of a dial: a figure, and what it is of. */
	let { figure, label, textStyle }: { figure?: Slot; label?: Slot; textStyle: TypeStyleName } = $props();
</script>

<span class="readout">
	{#if figure !== undefined}<span class={['line', typeClass(textStyle)]}><SlotContent content={figure} /></span>{/if}
	{#if label !== undefined}<span class="line caption k-type-label-small"><SlotContent content={label} /></span>{/if}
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
