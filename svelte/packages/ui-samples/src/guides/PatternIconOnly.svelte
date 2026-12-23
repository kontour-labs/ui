<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
	import { remove } from './stand-ins.ts'; // not shown
</script>

<!-- An icon with no words beside it says what it does to a screen reader. -->
<IconButton icon={IconTrash} aria-label="Remove favourite" onclick={remove} />
