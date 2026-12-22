<script lang="ts">
	import { NavRail, NavSection } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';
	import Destinations from './Destinations.svelte';

	let { disabled, onactivate, expanded = false, style, ...rest }: SpecimenProps & { expanded?: boolean } = $props();
</script>

<NavRail {...rest} {expanded} expandedWidth={240} revealSelected={false} style="{style}; height: 208px">
	{#if expanded}
		<NavSection title="Saved"><Destinations {disabled} {onactivate} /></NavSection>
	{:else}
		<Destinations {disabled} {onactivate} />
	{/if}
</NavRail>
