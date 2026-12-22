<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Side', ['incoming', 'outgoing'], 'outgoing'), choice('Position', ['only', 'first', 'middle', 'last']), flag('Tail', true)];
</script>

<script lang="ts">
	import { ChatBubble, type BubbleSide, type GroupPosition } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const showTail = $derived(values['Tail'] === true);
</script>

<div style="display: grid; gap: 2px; width: 100%">
	<ChatBubble side="incoming" position="first" {showTail}>Is the 950 running tonight?</ChatBubble>
	<ChatBubble side="incoming" position="last" {showTail} meta="9:41">The app says it’s delayed</ChatBubble>
	<div style="height: var(--k-spacing-sm)"></div>
	<ChatBubble side={values['Side'] as BubbleSide} position={values['Position'] as GroupPosition} {showTail} meta="9:42 · Read">
		Every 15 minutes until 11pm, then every 30 overnight.
	</ChatBubble>
</div>
