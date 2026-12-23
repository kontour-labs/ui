<script lang="ts">
	import { Text, TextIconButton } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
	import { explain } from './stand-ins.ts'; // not shown
</script>

<div style="display: flex; align-items: center">
	<Text textStyle="titleSmall">Perth Underground</Text>
	<TextIconButton icon={IconInfoCircle} aria-label="About this stop" onclick={explain} />
</div>
