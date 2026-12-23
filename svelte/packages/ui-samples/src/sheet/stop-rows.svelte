<script lang="ts">
	import { ListItem } from '@kontour-labs/ui';
	import { stops } from './stand-ins.ts';
</script>

{#each stops as stop (stop)}<ListItem label={stop} />{/each}
