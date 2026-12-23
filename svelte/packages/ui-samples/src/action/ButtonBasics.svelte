<script lang="ts">
	import { Button, Icon } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
	import { plan, remove } from '../stand-ins.ts'; // not shown
</script>

<Button onclick={plan}>Plan a trip</Button>

<Button onclick={remove} variant="destructive" size="small">
	<Icon icon={IconTrash} />
	Delete
</Button>
