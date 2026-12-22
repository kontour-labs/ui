<script lang="ts">
	import { TopBar } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { hero = false, onactivate, disabled: _, style, ...rest }: SpecimenProps & { hero?: boolean } = $props();
</script>

{#if hero}
	<TopBar barStyle="hero" label="Kings Park" supporting="Fraser Avenue" expandedHeight={200} onBack={onactivate} {...rest} style="width: 260px; {style ?? ''}">
		{#snippet image()}<div style="background: linear-gradient(127.57deg, #f6d365, #fda085, #2b1f4a)"></div>{/snippet}
	</TopBar>
{:else}
	<TopBar label="Perth Underground" {...rest} style="width: 260px; {style ?? ''}" />
{/if}
