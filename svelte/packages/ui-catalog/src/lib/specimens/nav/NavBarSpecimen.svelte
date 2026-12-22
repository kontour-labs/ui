<script lang="ts">
	import { NavBar, type NavBarProps } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';
	import Destinations from './Destinations.svelte';

	let { disabled, onactivate, ...rest }: SpecimenProps & Partial<NavBarProps> = $props();
</script>

<NavBar {...rest}><Destinations {disabled} {onactivate} /></NavBar>
