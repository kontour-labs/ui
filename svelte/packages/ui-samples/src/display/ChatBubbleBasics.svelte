<script lang="ts">
	import { ChatBubble, groupPosition } from '@kontour-labs/ui';

	const messages = [
		{ sender: 'sam', text: 'Is the 950 running tonight?' },
		{ sender: 'sam', text: "The app says it's delayed" },
		{ sender: 'me', text: 'Every 15 minutes until 11pm' },
	];
</script>

<div style="display: grid; gap: 2px">
	{#each messages as message, index (index)}
		<!-- Consecutive messages from one sender are a run; the last has the tail. -->
		<ChatBubble
			side={message.sender === 'me' ? 'outgoing' : 'incoming'}
			position={groupPosition(messages, index, (it) => it.sender)}
		>
			{message.text}
		</ChatBubble>
	{/each}
</div>
