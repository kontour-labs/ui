<script lang="ts">
	import { TagGroup, TagGroupItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<div style="display: flex; flex-direction: column; align-items: flex-start; gap: 8px; max-width: 100%; {style ?? ''}" {...rest}>
	<TagGroup>
		<TagGroupItem containerColour="#1b5e20">T1</TagGroupItem>
		<TagGroupItem>Fremantle</TagGroupItem>
	</TagGroup>
	<TagGroup join="diagonal">
		<TagGroupItem tone="danger">950</TagGroupItem>
		<TagGroupItem tone="success">On time</TagGroupItem>
		<TagGroupItem tone="info">Platform 2</TagGroupItem>
	</TagGroup>
	<TagGroup join="diagonal" spacing={2} {disabled}>
		<TagGroupItem tone="accent">Bus</TagGroupItem>
		<TagGroupItem onclick={onactivate}>Route 960</TagGroupItem>
		<TagGroupItem tone="success">Live</TagGroupItem>
	</TagGroup>
</div>
