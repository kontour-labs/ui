<script lang="ts">
	import { FloatingActionButton } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';
	import { add } from './stand-ins.ts'; // not shown
</script>

<FloatingActionButton icon={IconPlus} aria-label="Add favourite" onclick={add} />
