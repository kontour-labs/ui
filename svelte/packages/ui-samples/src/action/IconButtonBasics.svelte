<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconX } from '@tabler/icons-svelte-runes';
	import { dismiss } from './stand-ins.ts'; // not shown
</script>

<IconButton icon={IconX} aria-label="Close" onclick={dismiss} />
