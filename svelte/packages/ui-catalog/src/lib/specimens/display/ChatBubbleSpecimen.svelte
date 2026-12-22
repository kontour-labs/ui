<script lang="ts">
	import { ChatBubble } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<ChatBubble side="outgoing" {...rest}>Every 15 minutes until 11pm</ChatBubble>
