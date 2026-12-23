<script lang="ts">
	import { ExtendedFloatingActionButton } from '@kontour-labs/ui';
	import { IconNavigation } from '@tabler/icons-svelte-runes';
	import { start } from './stand-ins.ts'; // not shown

	let scrollY = $state(0);
</script>

<svelte:window bind:scrollY />

<ExtendedFloatingActionButton
	icon={IconNavigation}
	aria-label="Start trip to Perth Station"
	expanded={scrollY <= 0}
	onclick={start}
>
	Start
</ExtendedFloatingActionButton>
