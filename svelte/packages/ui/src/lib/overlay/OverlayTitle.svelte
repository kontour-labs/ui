<!-- An overlay's title: a heading, with an icon beside its words where it has one. -->
<script lang="ts">
	import type { Slot } from '../foundation/slot.ts';
	import SlotContent from '../foundation/SlotContent.svelte';
	import { typeClass } from '../theme/css.ts';
	import type { TypeStyleName } from '../theme/generated/tokens.ts';

	let { id, content, textStyle }: { id: string; content: Slot; textStyle: TypeStyleName } = $props();
</script>

<div {id} class={['title', typeClass(textStyle)]} role="heading" aria-level="2"><SlotContent {content} /></div>

<style>
	.title {
		text-box: var(--k-text-box, trim-both text);
		overflow-wrap: break-word;
	}
	.title:has(> :global(.icon)) {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
</style>
